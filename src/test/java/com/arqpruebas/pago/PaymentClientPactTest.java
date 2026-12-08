package com.arqpruebas.pago;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import au.com.dius.pact.consumer.MockServer;
import au.com.dius.pact.consumer.dsl.PactDslJsonBody;
import au.com.dius.pact.consumer.dsl.PactDslWithProvider;
import au.com.dius.pact.consumer.junit5.PactConsumerTestExt;
import au.com.dius.pact.consumer.junit5.PactTestFor;
import au.com.dius.pact.core.model.PactSpecVersion;
import au.com.dius.pact.core.model.RequestResponsePact;
import au.com.dius.pact.core.model.annotations.Pact;

/**
 * Contrato dirigido por el consumidor (checkout-service) para POST /payments/authorize del
 * proveedor (payments-api). Cada método @Pact define una interacción esperada; al terminar,
 * Pact escribe el contrato en target/pacts/checkout-service-payments-api.json para que el
 * proveedor lo verifique antes de publicar.
 */
@ExtendWith(PactConsumerTestExt.class)
@PactTestFor(providerName = "payments-api", pactVersion = PactSpecVersion.V3)
@DisplayName("Contrato Pact: checkout-service -> payments-api (POST /payments/authorize)")
class PaymentClientPactTest {

    private static final String CONSUMIDOR = "checkout-service";
    private static final Map<String, String> JSON = Map.of("Content-Type", "application/json");

    // ---------- Interacción 1: éxito (200) ----------

    @Pact(consumer = CONSUMIDOR)
    RequestResponsePact pagoAprobado(PactDslWithProvider builder) {
        return builder
                .given("la tarjeta tok_fondos_ok tiene fondos suficientes")
                .uponReceiving("una solicitud de autorización con fondos suficientes")
                    .path("/payments/authorize")
                    .method("POST")
                    .headers(JSON)
                    .body(solicitud("ORD-1001", "150.75", "tok_fondos_ok"))
                .willRespondWith()
                    .status(200)
                    .headers(JSON)
                    .body(new PactDslJsonBody()
                            .stringType("authorizationId", "AUTH-7F3K9Q")
                            .stringValue("status", "APPROVED")
                            .decimalType("approvedAmount", new BigDecimal("150.75")))
                .toPact();
    }

    @Test
    @PactTestFor(pactMethod = "pagoAprobado")
    @DisplayName("200: el pago aprobado devuelve el código de autorización y el monto")
    void pago_con_fondos_se_aprueba(MockServer proveedorSimulado) {
        // Preparar
        PaymentClient cliente = new PaymentClient(proveedorSimulado.getUrl());
        SolicitudPago solicitud = new SolicitudPago("ORD-1001", new BigDecimal("150.75"), "USD", "tok_fondos_ok");

        // Ejecutar
        ResultadoAutorizacion resultado = cliente.autorizar(solicitud);

        // Verificar
        assertAll(
                () -> assertEquals(EstadoAutorizacion.APROBADA, resultado.estado()),
                () -> assertNotNull(resultado.autorizacionId()),
                () -> assertEquals(0, new BigDecimal("150.75").compareTo(resultado.montoAprobado())),
                () -> assertNull(resultado.motivoRechazo()));
    }

    // ---------- Interacción 2: error de negocio (402) ----------

    @Pact(consumer = CONSUMIDOR)
    RequestResponsePact pagoRechazadoPorFondos(PactDslWithProvider builder) {
        return builder
                .given("la tarjeta tok_sin_fondos no tiene fondos suficientes")
                .uponReceiving("una solicitud de autorización sin fondos suficientes")
                    .path("/payments/authorize")
                    .method("POST")
                    .headers(JSON)
                    .body(solicitud("ORD-1002", "980.00", "tok_sin_fondos"))
                .willRespondWith()
                    .status(402)
                    .headers(JSON)
                    .body(new PactDslJsonBody()
                            .stringValue("status", "DECLINED")
                            .stringValue("reason", "INSUFFICIENT_FUNDS"))
                .toPact();
    }

    @Test
    @PactTestFor(pactMethod = "pagoRechazadoPorFondos")
    @DisplayName("402: el pago sin fondos se rechaza con el motivo INSUFFICIENT_FUNDS")
    void pago_sin_fondos_se_rechaza_con_motivo(MockServer proveedorSimulado) {
        // Preparar
        PaymentClient cliente = new PaymentClient(proveedorSimulado.getUrl());
        SolicitudPago solicitud = new SolicitudPago("ORD-1002", new BigDecimal("980.00"), "USD", "tok_sin_fondos");

        // Ejecutar
        ResultadoAutorizacion resultado = cliente.autorizar(solicitud);

        // Verificar
        assertAll(
                () -> assertEquals(EstadoAutorizacion.RECHAZADA, resultado.estado()),
                () -> assertEquals("INSUFFICIENT_FUNDS", resultado.motivoRechazo()),
                () -> assertNull(resultado.autorizacionId()));
    }

    // ---------- Interacción 3: error de validación (422) ----------

    @Pact(consumer = CONSUMIDOR)
    RequestResponsePact tarjetaInvalida(PactDslWithProvider builder) {
        return builder
                .given("el token tok_vencido corresponde a una tarjeta vencida")
                .uponReceiving("una solicitud de autorización con tarjeta vencida")
                    .path("/payments/authorize")
                    .method("POST")
                    .headers(JSON)
                    .body(solicitud("ORD-1003", "45.10", "tok_vencido"))
                .willRespondWith()
                    .status(422)
                    .headers(JSON)
                    .body(new PactDslJsonBody()
                            .stringValue("code", "INVALID_CARD")
                            .stringType("message", "La tarjeta está vencida"))
                .toPact();
    }

    @Test
    @PactTestFor(pactMethod = "tarjetaInvalida")
    @DisplayName("422: una tarjeta inválida produce PagoInvalidoException con el código INVALID_CARD")
    void tarjeta_vencida_lanza_pago_invalido(MockServer proveedorSimulado) {
        // Preparar
        PaymentClient cliente = new PaymentClient(proveedorSimulado.getUrl());
        SolicitudPago solicitud = new SolicitudPago("ORD-1003", new BigDecimal("45.10"), "USD", "tok_vencido");

        // Ejecutar
        PagoInvalidoException error = assertThrows(PagoInvalidoException.class,
                () -> cliente.autorizar(solicitud));

        // Verificar
        assertEquals("INVALID_CARD", error.getCodigo());
    }

    /** Cuerpo de la solicitud: tipos flexibles donde el valor puede variar, valor fijo en la moneda. */
    private static PactDslJsonBody solicitud(String pedido, String monto, String token) {
        return new PactDslJsonBody()
                .stringType("orderId", pedido)
                .decimalType("amount", new BigDecimal(monto))
                .stringValue("currency", "USD")
                .stringType("cardToken", token);
    }
}
