package com.arqpruebas.comision;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * Tramo de comisión: los montos menores o iguales a {@code hasta} pagan la {@code tasa} indicada.
 * Un tramo con {@code hasta} nulo no tiene tope y cubre cualquier monto mayor a los anteriores.
 *
 * @param hasta límite superior del tramo, incluido; {@code null} para el último tramo
 * @param tasa  porcentaje expresado como fracción (0.02 equivale al 2 %)
 */
public record TramoComision(BigDecimal hasta, BigDecimal tasa) {

    public TramoComision {
        Objects.requireNonNull(tasa, "La tasa del tramo es obligatoria");
    }

    /** Indica si el monto pertenece a este tramo (el límite superior está incluido). */
    public boolean cubre(BigDecimal monto) {
        return hasta == null || monto.compareTo(hasta) <= 0;
    }
}
