# Estrategia de Pruebas — ISWZ2202 Diseño y Arquitectura de Software

Proyecto de la tarea **Estrategia de Pruebas** (UDLA). Reúne en un solo proyecto Maven los tres ejercicios de la consigna, cada uno en su propio paquete:

| Ejercicio | Paquete | Qué se prueba | Herramientas |
|---|---|---|---|
| A · Unitarias | `com.arqpruebas.comision` | `CommissionService` con tramos: límites, redondeo y monto negativo | JUnit 5, Mockito, PIT |
| B · Integración | `com.arqpruebas.transaccion` | `TransactionRepository`: consultas por rango de fechas | `@DataJpaTest`, H2, PostgreSQL 17 con Testcontainers, Flyway |
| C · Contratos | `com.arqpruebas.pago` | Cliente de `POST /payments/authorize` | Pact JVM (consumidor), WireMock |

## Requisitos

- **JDK 21** (probado con Eclipse Temurin 21.0.12).
- **Docker Desktop encendido**, porque Testcontainers levanta PostgreSQL en un contenedor (probado con Docker Engine 29.9).
- Conexión a internet la primera vez, para descargar Maven, las dependencias y la imagen `postgres:17-alpine`.

No hace falta instalar Maven: el proyecto trae el Maven Wrapper (`mvnw` / `mvnw.cmd`).

## Ejecución con un solo comando

En Windows (PowerShell o CMD), desde la carpeta del proyecto:

```
mvnw.cmd clean verify
```

En Linux o macOS:

```
./mvnw clean verify
```

El comando compila, ejecuta las **46 pruebas** (A, B y C) y, en la fase `verify`, corre **PIT** sobre el paquete de comisiones. El build falla si el porcentaje de mutantes eliminados baja del **90 %** (umbral configurado en `pom.xml`, propiedad `pit.umbral`).

### Dónde quedan los resultados

| Resultado | Ubicación |
|---|---|
| Reportes de JUnit (Surefire) | `target/surefire-reports/` |
| Informe HTML de PIT | `target/pit-reports/index.html` |
| Contrato Pact generado | `target/pacts/checkout-service-payments-api.json` |

### Reproducir la primera pasada de PIT

La primera pasada usó solo las pruebas iniciales (`CommissionServiceTest`) y dejó mutantes vivos. Para repetirla:

```
mvnw.cmd clean test-compile org.pitest:pitest-maven:mutationCoverage -Dpit.pruebas=com.arqpruebas.comision.CommissionServiceTest -Dpit.umbral=0 -Dpit.reportes=target/pit-antes
```

El informe de esa pasada también está guardado en `docs/pit-primera-pasada/index.html`.

## Estructura

```
src/main/java/com/arqpruebas/
├── comision/      CommissionService, TramoComision, TramoRepository, TramoRepositoryEnMemoria
├── transaccion/   Transaction (entidad), TransactionRepository
└── pago/          PaymentClient, SolicitudPago, ResultadoAutorizacion y excepciones
src/main/resources/db/migration/V1__crear_tabla_transacciones.sql   (Flyway, igual en H2 y PostgreSQL)
src/test/java/com/arqpruebas/
├── comision/      CommissionServiceTest (casos principales), CommissionServiceLimitesTest (agregadas tras PIT)
├── transaccion/   TransactionRepositoryContractTest (pruebas comunes), ...H2Test y ...PostgresTest
└── pago/          PaymentClientPactTest (contrato), PaymentClientWireMockTest (API simulada)
```

## Decisiones principales

- **Tramos de comisión (supuesto de diseño).** La consigna no fija valores, así que se usan tres tramos: hasta 1.000,00 paga 2 %, de 1.000,01 a 5.000,00 paga 3,5 % y más de 5.000,00 paga 5 %. La tasa se aplica a todo el monto y el resultado se redondea a 2 decimales con `HALF_UP`. Un monto negativo lanza `IllegalArgumentException`.
- **Rango de fechas semiabierto `[desde, hasta)`.** Incluye el inicio y excluye el final, para que una transacción en el borde no caiga en dos periodos. Se compara con la consulta derivada `Between`, que incluye ambos extremos.
- **Las mismas pruebas en H2 y PostgreSQL.** Las pruebas están en una clase abstracta y las dos subclases solo cambian la base de datos.
- **Contrato dirigido por el consumidor.** `checkout-service` define tres interacciones con `payments-api`: 200 aprobado, 402 sin fondos y 422 tarjeta inválida.

## Capturas

Ejecución de `mvnw.cmd clean verify`: pruebas unitarias, de contrato y de H2 en verde.

![Pruebas unitarias, de contrato y H2](docs/capturas/fig1.png)

Pruebas sobre PostgreSQL 17 con Testcontainers y resumen final (46 pruebas, 0 fallos).

![PostgreSQL con Testcontainers y resultado final](docs/capturas/fig2.png)

Informe de PIT, primera pasada (69 % de mutantes eliminados).

![PIT primera pasada](docs/capturas/fig3.png)

Mutantes vivos y sin cobertura de la primera pasada.

![Mutantes vivos](docs/capturas/fig4.png)

Informe de PIT tras agregar las pruebas de límites (100 %) y cierre del build.

![PIT segunda pasada](docs/capturas/fig5.png)

Contrato Pact generado por el consumidor.

![Contrato Pact](docs/capturas/fig6.png)

## Declaración de uso de IA

Se utilizó **Claude (Anthropic)** como herramienta de apoyo para generar una primera versión del código, de las pruebas y del borrador del informe. La aprobación del plan de trabajo, la preparación del entorno de ejecución y la revisión de los resultados se realizaron por cuenta propia; el detalle de lo decidido por criterio propio está en el informe.

## Autor

David Morales — Universidad de las Américas, Ingeniería de Software.
