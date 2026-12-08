package com.arqpruebas.pago;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.equalToJson;
import static com.github.tomakehurst.wiremock.client.WireMock.matchingJsonPath;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.serviceUnavailable;
import static com.github.tomakehurst.wiremock.client.WireMock.stubFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.github.tomakehurst.wiremock.client.WireMock.verify;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.github.tomakehurst.wiremock.junit5.WireMockRuntimeInfo;
import com.github.tomakehurst.wiremock.junit5.WireMockTest;

/**
 * WireMock simula el API de pagos externo en un puerto local. Así el consumidor se prueba
 * contra respuestas HTTP reales (aprobación, rechazo y caída del proveedor) sin depender
 * de la red ni del sandbox del proveedor.
 */
@WireMockTest
@DisplayName("PaymentClient contra el API de pagos simulado con WireMock")
class PaymentClientWireMockTest {

    private static final String RUTA = "/payments/authorize";

    private PaymentClient cliente;

    @BeforeEach
    void crearCliente(WireMockRuntimeInfo wireMock) {
        cliente = new PaymentClient(wireMock.getHttpBaseUrl());
    }

    @Test
    @DisplayName("Dos respuestas simuladas: la tarjeta con fondos se aprueba y la tarjeta sin fondos se rechaza")
    void dos_respuestas_simuladas_aprueban_una_y_rechazan_otra() {
        // Preparar: respuesta 1 (200 aprobado) y respuesta 2 (402 rechazado), según el token
        stubFor(post(urlEqualTo(RUTA))
                .withRequestBody(matchingJsonPath("$.cardToken", equalTo("tok_fondos_ok")))
                .willReturn(okJson("""
                        {"authorizationId":"AUTH-7F3K9Q","status":"APPROVED","approvedAmount":150.75}
                        """)));
        stubFor(post(urlEqualTo(RUTA))
                .withRequestBody(matchingJsonPath("$.cardToken", equalTo("tok_sin_fondos")))
                .willReturn(aResponse()
                        .withStatus(402)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                {"status":"DECLINED","reason":"INSUFFICIENT_FUNDS"}
                                """)));

        // Ejecutar
        ResultadoAutorizacion aprobada = cliente.autorizar(
                new SolicitudPago("ORD-2001", new BigDecimal("150.75"), "USD", "tok_fondos_ok"));
        ResultadoAutorizacion rechazada = cliente.autorizar(
                new SolicitudPago("ORD-2002", new BigDecimal("980.00"), "USD", "tok_sin_fondos"));

        // Verificar
        assertAll(
                () -> assertEquals(EstadoAutorizacion.APROBADA, aprobada.estado()),
                () -> assertEquals("AUTH-7F3K9Q", aprobada.autorizacionId()),
                () -> assertEquals(new BigDecimal("150.75"), aprobada.montoAprobado()),
                () -> assertEquals(EstadoAutorizacion.RECHAZADA, rechazada.estado()),
                () -> assertEquals("INSUFFICIENT_FUNDS", rechazada.motivoRechazo()));
        verify(2, postRequestedFor(urlEqualTo(RUTA)));
    }

    @Test
    @DisplayName("El cliente envía el cuerpo JSON y las cabeceras que exige el contrato")
    void autorizar_envia_el_cuerpo_y_las_cabeceras_esperadas() {
        // Preparar
        stubFor(post(urlEqualTo(RUTA)).willReturn(okJson("""
                {"authorizationId":"AUTH-1","status":"APPROVED","approvedAmount":20.00}
                """)));

        // Ejecutar
        cliente.autorizar(new SolicitudPago("ORD-2003", new BigDecimal("20.00"), "USD", "tok_fondos_ok"));

        // Verificar
        verify(postRequestedFor(urlEqualTo(RUTA))
                .withHeader("Content-Type", equalTo("application/json"))
                .withHeader("Accept", equalTo("application/json"))
                .withRequestBody(equalToJson("""
                        {"orderId":"ORD-2003","amount":20.00,"currency":"USD","cardToken":"tok_fondos_ok"}
                        """)));
    }

    @Test
    @DisplayName("Si el proveedor no está disponible (503) se lanza ProveedorPagosException")
    void proveedor_caido_lanza_proveedor_pagos_exception() {
        // Preparar
        stubFor(post(urlEqualTo(RUTA)).willReturn(serviceUnavailable()));

        // Ejecutar
        ProveedorPagosException error = assertThrows(ProveedorPagosException.class,
                () -> cliente.autorizar(new SolicitudPago("ORD-2004", new BigDecimal("10.00"), "USD", "tok_fondos_ok")));

        // Verificar
        assertEquals(503, error.getEstadoHttp());
    }
}
