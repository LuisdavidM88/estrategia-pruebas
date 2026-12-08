package com.arqpruebas.comision;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * Pruebas de límites agregadas después de analizar el informe de PIT de la primera pasada.
 * Cada grupo indica qué mutante vivo o sin cobertura elimina:
 * <ul>
 *   <li>Bordes de tramo: límite de "cubre" (&lt;= cambiado a &lt;) en TramoComision.</li>
 *   <li>Monto cero: límite de "signum() &lt; 0" (cambiado a &lt;= 0) en CommissionService.</li>
 *   <li>Configuración inválida: el orElseThrow que ninguna prueba ejecutaba.</li>
 *   <li>Tabla real de tramos: el repositorio en memoria que ninguna prueba usaba.</li>
 * </ul>
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("CommissionService: límites de tramo (agregadas tras el análisis de PIT)")
class CommissionServiceLimitesTest {

    @Mock
    TramoRepository tramoRepository;

    @InjectMocks
    CommissionService service;

    private BigDecimal comisionDe(String monto) {
        when(tramoRepository.tramosVigentes()).thenReturn(CommissionServiceTest.TRAMOS);
        return service.calcular(new BigDecimal(monto));
    }

    @Nested
    @DisplayName("Límite entre el tramo 1 (2 %) y el tramo 2 (3,5 %): 1.000,00")
    class LimiteEntreTramo1YTramo2 {

        @Test
        @DisplayName("Uno antes del límite (999,99) paga el 2 %: 19,9998 se redondea a 20,00")
        void un_centavo_antes_del_limite_paga_dos_por_ciento() {
            // Preparar, ejecutar
            BigDecimal comision = comisionDe("999.99");

            // Verificar
            assertEquals(new BigDecimal("20.00"), comision);
        }

        @Test
        @DisplayName("En el límite (1.000,00) sigue en el tramo 1 y paga 20,00")
        void comision_en_el_limite_del_tramo_sigue_en_el_primer_tramo() {
            // Preparar, ejecutar
            BigDecimal comision = comisionDe("1000.00");

            // Verificar
            assertEquals(new BigDecimal("20.00"), comision);
        }

        @Test
        @DisplayName("Uno después del límite (1.000,01) pasa al tramo 2 y paga 35,00")
        void un_centavo_despues_del_limite_pasa_al_segundo_tramo() {
            // Preparar, ejecutar
            BigDecimal comision = comisionDe("1000.01");

            // Verificar
            assertEquals(new BigDecimal("35.00"), comision);
        }
    }

    @Nested
    @DisplayName("Límite entre el tramo 2 (3,5 %) y el tramo 3 (5 %): 5.000,00")
    class LimiteEntreTramo2YTramo3 {

        @Test
        @DisplayName("Uno antes del límite (4.999,99) paga el 3,5 %: 174,99965 se redondea a 175,00")
        void un_centavo_antes_del_limite_paga_tres_punto_cinco_por_ciento() {
            // Preparar, ejecutar
            BigDecimal comision = comisionDe("4999.99");

            // Verificar
            assertEquals(new BigDecimal("175.00"), comision);
        }

        @Test
        @DisplayName("En el límite (5.000,00) sigue en el tramo 2 y paga 175,00")
        void comision_en_el_limite_del_tramo_sigue_en_el_segundo_tramo() {
            // Preparar, ejecutar
            BigDecimal comision = comisionDe("5000.00");

            // Verificar
            assertEquals(new BigDecimal("175.00"), comision);
        }

        @Test
        @DisplayName("Uno después del límite (5.000,01) pasa al tramo 3 y paga 250,00")
        void un_centavo_despues_del_limite_pasa_al_tercer_tramo() {
            // Preparar, ejecutar
            BigDecimal comision = comisionDe("5000.01");

            // Verificar
            assertEquals(new BigDecimal("250.00"), comision);
        }
    }

    @Nested
    @DisplayName("Límite inferior del monto: 0,00")
    class LimiteInferior {

        @Test
        @DisplayName("Un monto de cero es válido y su comisión es 0,00")
        void monto_cero_es_valido_y_no_genera_comision() {
            // Preparar, ejecutar
            BigDecimal comision = comisionDe("0.00");

            // Verificar
            assertEquals(new BigDecimal("0.00"), comision);
        }

        @Test
        @DisplayName("Un centavo paga 0,00 porque 0,0002 se redondea hacia abajo")
        void un_centavo_redondea_a_comision_cero() {
            // Preparar, ejecutar
            BigDecimal comision = comisionDe("0.01");

            // Verificar
            assertEquals(new BigDecimal("0.00"), comision);
        }

        @Test
        @DisplayName("Un centavo negativo (-0,01) se rechaza")
        void un_centavo_negativo_lanza_excepcion() {
            // Ejecutar
            IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                    () -> service.calcular(new BigDecimal("-0.01")));

            // Verificar
            assertEquals("El monto no puede ser negativo: -0.01", error.getMessage());
        }
    }

    @Nested
    @DisplayName("Configuración de tramos inválida")
    class ConfiguracionInvalida {

        @Test
        @DisplayName("Sin tramos configurados se lanza IllegalStateException")
        void sin_tramos_lanza_illegal_state_exception() {
            // Preparar
            when(tramoRepository.tramosVigentes()).thenReturn(List.of());

            // Ejecutar
            IllegalStateException error = assertThrows(IllegalStateException.class,
                    () -> service.calcular(new BigDecimal("100.00")));

            // Verificar
            assertEquals("No hay tramos de comisión configurados", error.getMessage());
        }

        @Test
        @DisplayName("Si ningún tramo cubre el monto (falta el tramo sin tope) se lanza IllegalStateException")
        void monto_sin_tramo_que_lo_cubra_lanza_illegal_state_exception() {
            // Preparar: solo existe el tramo hasta 1.000,00
            when(tramoRepository.tramosVigentes()).thenReturn(List.of(
                    new TramoComision(new BigDecimal("1000.00"), new BigDecimal("0.02"))));

            // Ejecutar
            IllegalStateException error = assertThrows(IllegalStateException.class,
                    () -> service.calcular(new BigDecimal("1000.01")));

            // Verificar
            assertEquals("Ningún tramo cubre el monto 1000.01", error.getMessage());
        }
    }

    @Nested
    @DisplayName("Con la tabla real de tramos (TramoRepositoryEnMemoria, un Fake en lugar del mock)")
    class ConTablaRealDeTramos {

        private final CommissionService servicioReal = new CommissionService(new TramoRepositoryEnMemoria());

        @Test
        @DisplayName("La tabla configurada aplica 2 %, 3,5 % y 5 % en sus límites")
        void tabla_configurada_aplica_la_tasa_de_cada_tramo() {
            // Ejecutar y verificar
            assertEquals(new BigDecimal("20.00"), servicioReal.calcular(new BigDecimal("1000.00")));
            assertEquals(new BigDecimal("35.00"), servicioReal.calcular(new BigDecimal("1000.01")));
            assertEquals(new BigDecimal("175.00"), servicioReal.calcular(new BigDecimal("5000.00")));
            assertEquals(new BigDecimal("250.00"), servicioReal.calcular(new BigDecimal("5000.01")));
        }
    }
}
