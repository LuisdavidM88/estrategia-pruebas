package com.arqpruebas.pago;

import java.math.BigDecimal;

/**
 * Datos que el checkout envía al proveedor para autorizar un pago. Los nombres de los
 * campos siguen el JSON del API del proveedor (POST /payments/authorize).
 *
 * @param orderId   identificador del pedido
 * @param amount    monto a autorizar
 * @param currency  moneda ISO 4217, por ejemplo USD
 * @param cardToken token de la tarjeta (nunca el número real)
 */
public record SolicitudPago(String orderId, BigDecimal amount, String currency, String cardToken) {
}
