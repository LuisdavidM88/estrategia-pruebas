package com.arqpruebas.transaccion;

import org.junit.jupiter.api.DisplayName;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * Las mismas pruebas del repositorio, ahora sobre PostgreSQL real. Testcontainers levanta
 * un contenedor de Docker y @ServiceConnection conecta el DataSource de Spring a él.
 * Replace.NONE evita que @DataJpaTest cambie la conexión por H2.
 */
@DataJpaTest(showSql = false)
@Testcontainers
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@DisplayName("TransactionRepository sobre PostgreSQL 17 (Testcontainers)")
class TransactionRepositoryPostgresTest extends TransactionRepositoryContractTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17-alpine");

    @Override
    String motorEsperado() {
        return "PostgreSQL";
    }
}
