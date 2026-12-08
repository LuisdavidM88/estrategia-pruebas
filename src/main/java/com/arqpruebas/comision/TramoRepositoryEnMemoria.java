package com.arqpruebas.comision;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.stereotype.Component;

/**
 * Tramos de comisión definidos como supuesto de diseño, porque el enunciado no fija valores:
 * <ul>
 *   <li>Hasta 1.000,00: 2 %</li>
 *   <li>De 1.000,01 a 5.000,00: 3,5 %</li>
 *   <li>Más de 5.000,00: 5 %</li>
 * </ul>
 */
@Component
public class TramoRepositoryEnMemoria implements TramoRepository {

    private static final List<TramoComision> TRAMOS = List.of(
            new TramoComision(new BigDecimal("1000.00"), new BigDecimal("0.02")),
            new TramoComision(new BigDecimal("5000.00"), new BigDecimal("0.035")),
            new TramoComision(null, new BigDecimal("0.05")));

    @Override
    public List<TramoComision> tramosVigentes() {
        return TRAMOS;
    }
}
