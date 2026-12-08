package com.arqpruebas.pago;

import java.math.BigDecimal;

/**
 * Respuesta de la autorización ya traducida al dominio del checkout.
 *
 * @param estado          aprobada o rechazada
 * @param autorizacionId  código de autorización (solo si fue aprobada)
 * @param montoAprobado   monto aprobado (solo si fue aprobada)
 * @param motivoRechazo   motivo del rechazo (solo si fue rechazada)
 */
public record ResultadoAutorizacion(EstadoAutorizacion estado, String autorizacionId,
                                    BigDecimal montoAprobado, String motivoRechazo) {

    static ResultadoAutorizacion aprobada(String autorizacionId, BigDecimal montoAprobado) {
        return new ResultadoAutorizacion(EstadoAutorizacion.APROBADA, autorizacionId, montoAprobado, null);
    }

    static ResultadoAutorizacion rechazada(String motivo) {
        return new ResultadoAutorizacion(EstadoAutorizacion.RECHAZADA, null, null, motivo);
    }
}
