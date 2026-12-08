package com.arqpruebas.comision;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

import org.springframework.stereotype.Service;

/**
 * Calcula la comisión de una venta según el tramo al que pertenece el monto.
 * La tasa del tramo se aplica sobre todo el monto y el resultado se redondea
 * a 2 decimales con {@link RoundingMode#HALF_UP} (0,005 sube a 0,01).
 */
@Service
public class CommissionService {

    private static final int DECIMALES = 2;

    private final TramoRepository tramoRepository;

    public CommissionService(TramoRepository tramoRepository) {
        this.tramoRepository = tramoRepository;
    }

    public BigDecimal calcular(BigDecimal monto) {
        if (monto == null) {
            throw new IllegalArgumentException("El monto es obligatorio");
        }
        if (monto.signum() < 0) {
            throw new IllegalArgumentException("El monto no puede ser negativo: " + monto);
        }

        List<TramoComision> tramos = tramoRepository.tramosVigentes();
        if (tramos.isEmpty()) {
            throw new IllegalStateException("No hay tramos de comisión configurados");
        }

        TramoComision tramo = tramos.stream()
                .filter(t -> t.cubre(monto))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Ningún tramo cubre el monto " + monto));

        return monto.multiply(tramo.tasa()).setScale(DECIMALES, RoundingMode.HALF_UP);
    }
}
