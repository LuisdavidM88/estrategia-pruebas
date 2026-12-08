# Estrategia de Pruebas

Tarea de ISWZ2202 Diseño y Arquitectura de Software (UDLA): pruebas unitarias con Mockito y PIT, pruebas de integración con `@DataJpaTest` y Testcontainers, y pruebas de contrato con Pact y WireMock.

Para ejecutarlo se necesita JDK 21 y Docker encendido:

```
mvnw.cmd clean verify
```

Las instrucciones completas están en [LEEME.md](LEEME.md).

## Evidencias

**Pruebas unitarias, de contrato y de H2 en verde**

![Pruebas unitarias, de contrato y H2](docs/capturas/fig1.png)

**Pruebas sobre PostgreSQL con Testcontainers: 46 pruebas, 0 fallos**

![PostgreSQL con Testcontainers](docs/capturas/fig2.png)

**PIT, primera pasada: 9 de 13 mutantes eliminados (69 %)**

![PIT primera pasada](docs/capturas/fig3.png)

**Mutantes que sobrevivieron en la primera pasada**

![Mutantes vivos](docs/capturas/fig4.png)

**PIT, segunda pasada: 13 de 13 mutantes eliminados (100 %)**

![PIT segunda pasada](docs/capturas/fig5.png)

**Contrato Pact generado por el consumidor**

![Contrato Pact](docs/capturas/fig6.png)
