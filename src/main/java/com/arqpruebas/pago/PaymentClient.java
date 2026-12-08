package com.arqpruebas.pago;

import java.math.BigDecimal;
import java.net.http.HttpClient;
import java.time.Duration;

import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/**
 * Cliente del checkout (consumidor) para el API de pagos (proveedor).
 * Traduce cada respuesta HTTP del contrato a un resultado o a una excepción del dominio:
 * <ul>
 *   <li>200: pago aprobado</li>
 *   <li>402: pago rechazado por el emisor (por ejemplo, fondos insuficientes)</li>
 *   <li>422: solicitud inválida, se lanza {@link PagoInvalidoException}</li>
 *   <li>cualquier otro estado: {@link ProveedorPagosException}</li>
 * </ul>
 */
public class PaymentClient {

    static final String RUTA_AUTORIZAR = "/payments/authorize";

    private final RestClient restClient;

    public PaymentClient(String urlBase) {
        HttpClient httpClient = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(Duration.ofSeconds(5))
                .build();
        this.restClient = RestClient.builder()
                .baseUrl(urlBase)
                .requestFactory(new JdkClientHttpRequestFactory(httpClient))
                .build();
    }

    public ResultadoAutorizacion autorizar(SolicitudPago solicitud) {
        return restClient.post()
                .uri(RUTA_AUTORIZAR)
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .body(solicitud)
                .exchange((peticion, respuesta) -> {
                    int estado = respuesta.getStatusCode().value();
                    switch (estado) {
                        case 200 -> {
                            RespuestaAprobada cuerpo = respuesta.bodyTo(RespuestaAprobada.class);
                            return ResultadoAutorizacion.aprobada(cuerpo.authorizationId(), cuerpo.approvedAmount());
                        }
                        case 402 -> {
                            RespuestaRechazada cuerpo = respuesta.bodyTo(RespuestaRechazada.class);
                            return ResultadoAutorizacion.rechazada(cuerpo.reason());
                        }
                        case 422 -> {
                            RespuestaError cuerpo = respuesta.bodyTo(RespuestaError.class);
                            throw new PagoInvalidoException(cuerpo.code(), cuerpo.message());
                        }
                        default -> throw new ProveedorPagosException(estado);
                    }
                });
    }

    /** Cuerpo de la respuesta 200 del proveedor. */
    public record RespuestaAprobada(String authorizationId, String status, BigDecimal approvedAmount) {
    }

    /** Cuerpo de la respuesta 402 del proveedor. */
    public record RespuestaRechazada(String status, String reason) {
    }

    /** Cuerpo de la respuesta 422 del proveedor. */
    public record RespuestaError(String code, String message) {
    }
}
