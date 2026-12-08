package com.arqpruebas.comision;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * Casos principales de CommissionService: un monto típico de cada tramo, el redondeo
 * y los montos inválidos. El repositorio de tramos es un mock de Mockito que actúa
 * como stub (devuelve los tramos) y se verifica la interacción con él.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("CommissionService: casos principales")
class CommissionServiceTest {

    static final List<TramoComision> TRAMOS = List.of(
            new TramoComision(new BigDecimal("1000.00"), new BigDecimal("0.02")),
            new TramoComision(new BigDecimal("5000.00"), new BigDecimal("0.035")),
            new TramoComision(null, new BigDecimal("0.05")));

    @Mock
    TramoRepository tramoRepository;

    @InjectMocks
    CommissionService service;

    /** Programa el mock como stub: devuelve los tramos de la tabla de comisiones. */
    private void dadosLosTramosVigentes() {
        when(tramoRepository.tramosVigentes()).thenReturn(TRAMOS);
    }

    @Test
    @DisplayName("Un monto del primer tramo paga el 2 %")
    void monto_del_primer_tramo_paga_dos_por_ciento() {
        // Preparar
        dadosLosTramosVigentes();
        BigDecimal monto = new BigDecimal("500.00");

        // Ejecutar
        BigDecimal comision = service.calcular(monto);

        // Verificar
        assertEquals(new BigDecimal("10.00"), comision);
    }

    @Test
    @DisplayName("Un monto del segundo tramo paga el 3,5 %")
    void monto_del_segundo_tramo_paga_tres_punto_cinco_por_ciento() {
        // Preparar
        dadosLosTramosVigentes();
        BigDecimal monto = new BigDecimal("2500.00");

        // Ejecutar
        BigDecimal comision = service.calcular(monto);

        // Verificar
        assertEquals(new BigDecimal("87.50"), comision);
    }

    @Test
    @DisplayName("Un monto del tercer tramo paga el 5 %")
    void monto_del_tercer_tramo_paga_cinco_por_ciento() {
        // Preparar
        dadosLosTramosVigentes();
        BigDecimal monto = new BigDecimal("10000.00");

        // Ejecutar
        BigDecimal comision = service.calcular(monto);

        // Verificar
        assertEquals(new BigDecimal("500.00"), comision);
    }

    @Test
    @DisplayName("El redondeo es HALF_UP: 35,105 se redondea a 35,11 y no a 35,10")
    void comision_con_tercer_decimal_cinco_redondea_hacia_arriba() {
        // Preparar: 1.003,00 x 3,5 % = 35,105
        dadosLosTramosVigentes();
        BigDecimal monto = new BigDecimal("1003.00");

        // Ejecutar
        BigDecimal comision = service.calcular(monto);

        // Verificar
        assertEquals(new BigDecimal("35.11"), comision);
    }

    @Test
    @DisplayName("El resultado siempre tiene 2 decimales: 2.000,01 x 3,5 % = 70,00035 queda en 70,00")
    void comision_con_muchos_decimales_queda_con_dos_decimales() {
        // Preparar
        dadosLosTramosVigentes();
        BigDecimal monto = new BigDecimal("2000.01");

        // Ejecutar
        BigDecimal comision = service.calcular(monto);

        // Verificar
        assertEquals(new BigDecimal("70.00"), comision);
        assertEquals(2, comision.scale());
    }

    @Test
    @DisplayName("Consulta los tramos una sola vez por cálculo")
    void calcular_consulta_los_tramos_una_sola_vez() {
        // Preparar
        dadosLosTramosVigentes();
        BigDecimal monto = new BigDecimal("750.00");

        // Ejecutar
        service.calcular(monto);

        // Verificar
        verify(tramoRepository, times(1)).tramosVigentes();
    }

    @Test
    @DisplayName("Un monto negativo se rechaza sin consultar los tramos")
    void monto_negativo_lanza_excepcion_sin_consultar_tramos() {
        // Preparar
        BigDecimal monto = new BigDecimal("-100.00");

        // Ejecutar
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> service.calcular(monto));

        // Verificar
        assertEquals("El monto no puede ser negativo: -100.00", error.getMessage());
        verifyNoInteractions(tramoRepository);
    }

    @Test
    @DisplayName("Un monto nulo se rechaza")
    void monto_nulo_lanza_excepcion() {
        // Ejecutar
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> service.calcular(null));

        // Verificar
        assertEquals("El monto es obligatorio", error.getMessage());
        verifyNoInteractions(tramoRepository);
    }
}
