package com.arqpruebas.transaccion;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;

import javax.sql.DataSource;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;

/**
 * Pruebas del rango de fechas de TransactionRepository. La clase es abstracta para que las
 * mismas pruebas corran, sin cambios, en H2 y en PostgreSQL (ver las dos subclases).
 *
 * El rango probado es diciembre de 2026: [2026-12-01 00:00:00, 2027-01-01 00:00:00).
 *
 * La anotación @Transactional también se declara aquí: Spring busca la anotación en la clase que declara
 * el método de prueba (esta clase abstracta) y no en la subclase con @DataJpaTest. Sin ella,
 * cada prueba confirmaba (commit) sus datos y la siguiente los veía duplicados.
 */
@Transactional
abstract class TransactionRepositoryContractTest {

    static final LocalDateTime DESDE = LocalDateTime.of(2026, 12, 1, 0, 0, 0);
    static final LocalDateTime HASTA = LocalDateTime.of(2027, 1, 1, 0, 0, 0);

    @Autowired
    TransactionRepository repository;

    @Autowired
    DataSource dataSource;

    /** Nombre del motor que debe reportar la conexión JDBC ("H2" o "PostgreSQL"). */
    abstract String motorEsperado();

    @BeforeEach
    void registrarTransaccionesAlrededorDelRango() {
        repository.saveAllAndFlush(List.of(
                transaccion("fuera-antes", LocalDateTime.of(2026, 11, 15, 10, 0, 0)),
                transaccion("un-segundo-antes-del-inicio", DESDE.minusSeconds(1)),
                transaccion("inicio-exacto", DESDE),
                transaccion("dentro", LocalDateTime.of(2026, 12, 15, 12, 30, 0)),
                transaccion("un-segundo-antes-del-final", HASTA.minusSeconds(1)),
                transaccion("final-exacto", HASTA),
                transaccion("un-segundo-despues-del-final", HASTA.plusSeconds(1)),
                transaccion("fuera-despues", LocalDateTime.of(2027, 1, 20, 9, 0, 0))));
    }

    @Test
    @DisplayName("La prueba corre sobre el motor de base de datos esperado")
    void conexion_usa_el_motor_esperado() throws SQLException {
        // Ejecutar
        String motor;
        try (Connection conexion = dataSource.getConnection()) {
            motor = conexion.getMetaData().getDatabaseProductName();
        }

        // Verificar
        assertThat(motor).isEqualTo(motorEsperado());
    }

    @Test
    @DisplayName("Dentro del rango: devuelve solo las transacciones de diciembre, ordenadas por fecha")
    void buscar_en_rango_devuelve_solo_las_del_rango_ordenadas() {
        // Ejecutar
        List<Transaction> resultado = repository.buscarEnRango(DESDE, HASTA);

        // Verificar
        assertThat(descripciones(resultado))
                .containsExactly("inicio-exacto", "dentro", "un-segundo-antes-del-final");
    }

    @Test
    @DisplayName("Borde inicial: la transacción en el instante exacto 'desde' se incluye")
    void buscar_en_rango_incluye_el_borde_inicial() {
        // Ejecutar
        List<Transaction> resultado = repository.buscarEnRango(DESDE, HASTA);

        // Verificar
        assertThat(descripciones(resultado)).contains("inicio-exacto");
    }

    @Test
    @DisplayName("Un segundo antes del borde inicial: la transacción se excluye")
    void buscar_en_rango_excluye_un_segundo_antes_del_inicio() {
        // Ejecutar
        List<Transaction> resultado = repository.buscarEnRango(DESDE, HASTA);

        // Verificar
        assertThat(descripciones(resultado)).doesNotContain("un-segundo-antes-del-inicio");
    }

    @Test
    @DisplayName("Borde final: la transacción en el instante exacto 'hasta' se excluye (rango semiabierto)")
    void buscar_en_rango_excluye_el_borde_final() {
        // Ejecutar
        List<Transaction> resultado = repository.buscarEnRango(DESDE, HASTA);

        // Verificar
        assertThat(descripciones(resultado)).doesNotContain("final-exacto");
    }

    @Test
    @DisplayName("Un segundo antes del borde final: la transacción se incluye")
    void buscar_en_rango_incluye_un_segundo_antes_del_final() {
        // Ejecutar
        List<Transaction> resultado = repository.buscarEnRango(DESDE, HASTA);

        // Verificar
        assertThat(descripciones(resultado)).contains("un-segundo-antes-del-final");
    }

    @Test
    @DisplayName("Fuera del rango: se excluyen las transacciones anteriores y posteriores")
    void buscar_en_rango_excluye_las_de_fuera() {
        // Ejecutar
        List<Transaction> resultado = repository.buscarEnRango(DESDE, HASTA);

        // Verificar
        assertThat(descripciones(resultado))
                .doesNotContain("fuera-antes", "un-segundo-despues-del-final", "fuera-despues");
    }

    @Test
    @DisplayName("Un rango sin transacciones devuelve una lista vacía")
    void buscar_en_rango_sin_coincidencias_devuelve_lista_vacia() {
        // Preparar
        LocalDateTime desde = LocalDateTime.of(2025, 1, 1, 0, 0);
        LocalDateTime hasta = LocalDateTime.of(2025, 2, 1, 0, 0);

        // Ejecutar
        List<Transaction> resultado = repository.buscarEnRango(desde, hasta);

        // Verificar
        assertThat(resultado).isEmpty();
    }

    @Test
    @DisplayName("BETWEEN de Spring Data incluye ambos bordes, a diferencia del rango semiabierto")
    void between_incluye_ambos_bordes() {
        // Ejecutar
        List<Transaction> resultado =
                repository.findByFechaCreacionBetweenOrderByFechaCreacionAsc(DESDE, HASTA);

        // Verificar
        assertThat(descripciones(resultado))
                .containsExactly("inicio-exacto", "dentro", "un-segundo-antes-del-final", "final-exacto");
    }

    @Test
    @DisplayName("El monto se guarda y se recupera con 2 decimales exactos")
    void monto_se_conserva_con_dos_decimales() {
        // Preparar
        Transaction guardada = repository.saveAndFlush(
                transaccion("monto-con-centavos", DESDE.plusDays(3), new BigDecimal("1234.56")));

        // Ejecutar
        Transaction leida = repository.findById(guardada.getId()).orElseThrow();

        // Verificar
        assertThat(leida.getMonto()).isEqualByComparingTo("1234.56");
        assertThat(leida.getFechaCreacion()).isEqualTo(DESDE.plusDays(3));
    }

    private static Transaction transaccion(String descripcion, LocalDateTime fecha) {
        return transaccion(descripcion, fecha, new BigDecimal("100.00"));
    }

    private static Transaction transaccion(String descripcion, LocalDateTime fecha, BigDecimal monto) {
        return new Transaction(descripcion, monto, fecha);
    }

    private static List<String> descripciones(List<Transaction> transacciones) {
        return transacciones.stream().map(Transaction::getDescripcion).toList();
    }
}
