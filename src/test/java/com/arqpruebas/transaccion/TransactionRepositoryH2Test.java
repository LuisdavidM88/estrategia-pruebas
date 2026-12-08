package com.arqpruebas.transaccion;

import org.junit.jupiter.api.DisplayName;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

/**
 * Corre las pruebas del repositorio con @DataJpaTest sobre H2 en memoria,
 * la base que Spring Boot configura por defecto en este tipo de prueba.
 */
@DataJpaTest(showSql = false)
@DisplayName("TransactionRepository sobre H2 en memoria (@DataJpaTest)")
class TransactionRepositoryH2Test extends TransactionRepositoryContractTest {

    @Override
    String motorEsperado() {
        return "H2";
    }
}
