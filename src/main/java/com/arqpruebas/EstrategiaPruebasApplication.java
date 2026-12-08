package com.arqpruebas;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Aplicación base de la tarea Estrategia de Pruebas. Su único papel es dar el contexto
 * de Spring que usan las pruebas de integración (@DataJpaTest).
 */
@SpringBootApplication
public class EstrategiaPruebasApplication {

    public static void main(String[] args) {
        SpringApplication.run(EstrategiaPruebasApplication.class, args);
    }
}
