# Registro de hallazgos

Una ficha por causa, por orden de severidad. Las líneas se refieren a la versión auditada, `a4d0284`. Los códigos V remiten a la [tabla de validaciones](DOCUMENTATION_AUDIT_REPORT.md#16-resultados-de-validación).

## H-001 · Plazo de la reserva cuando inventario está parado

| Campo | Detalle |
|---|---|
| Categoría y severidad | Exactitud · **HIGH** |
| Documento, ubicación y versión | README.md líneas 89, 340 y 1211 en `a4d0284` |
| Afirmación y discrepancia observada | Decía que la reserva vence si un servicio no responde. Solo inventario aplica el plazo: si es él quien está parado, la reserva sigue en `PENDING`. |
| Evidencia reproducible y fuentes en conflicto | `ReservationExpiryJob` solo existe en inventario. V-04: con un plazo de 8 segundos y sin inventario, a los 18 seguía en `PENDING`. |
| Impacto y carácter bloqueante | Garantía falsa y causa equivocada en la tabla de síntomas. No bloquea tras la corrección. |
| Recomendación y criterio de cierre | Corregir 1.1, 3.6 y 6.1 y añadir el límite en 8. Se cierra si el texto coincide con V-04. |
| Estado y confianza justificada | **FIXED** · Alta: ejecutado |
| Requisito, brecha, acción y cambio asociados | Requisito [R-05](DOCUMENTATION_TRACEABILITY.md) · Brecha [G-02](DOCUMENTATION_GAP_ANALYSIS.md) · Acción [A-01](DOCUMENTATION_REMEDIATION_PLAN.md) · Cambio [C-01](DOCUMENTATION_CHANGELOG.md) |

## H-002 · Actualizar una base con datos

| Campo | Detalle |
|---|---|
| Categoría y severidad | Cobertura · **HIGH** |
| Documento, ubicación y versión | README.md, sección 3, ausente en `a4d0284` |
| Afirmación y discrepancia observada | Las migraciones V3 cambian el esquema al arrancar y no tienen vuelta atrás. No había aviso ni procedimiento. |
| Evidencia reproducible y fuentes en conflicto | Búsqueda en los dos README y en los comentarios SQL. V-08: la versión anterior no arranca con el esquema nuevo (`Schema validation: missing column`). |
| Impacto y carácter bloqueante | Pérdida de datos o parada sin salida al actualizar. No bloquea tras la corrección. |
| Recomendación y criterio de cierre | Añadir copia, actualización y vuelta atrás. Se cierra si el procedimiento escrito funciona. |
| Estado y confianza justificada | **FIXED** · Alta: ejecutado |
| Requisito, brecha, acción y cambio asociados | Requisito [R-10](DOCUMENTATION_TRACEABILITY.md) · Brecha [G-01](DOCUMENTATION_GAP_ANALYSIS.md) · Acción [A-01](DOCUMENTATION_REMEDIATION_PLAN.md) · Cambio [C-02](DOCUMENTATION_CHANGELOG.md) |

## H-003 · Contraseñas con símbolos en .env

| Campo | Detalle |
|---|---|
| Categoría y severidad | Exactitud · **MEDIUM** |
| Documento, ubicación y versión | README.md línea 245, en `a4d0284` |
| Afirmación y discrepancia observada | Docker y Spring leen `.env` de forma distinta, y la guía no decía qué caracteres usar. |
| Evidencia reproducible y fuentes en conflicto | V-03: con un `$` en la contraseña, PostgreSQL la rechaza (`password authentication failed`). |
| Impacto y carácter bloqueante | Primer arranque fallido con una causa difícil de encontrar. |
| Recomendación y criterio de cierre | Limitar los caracteres. Se cierra con el aviso en el paso 1. |
| Estado y confianza justificada | **FIXED** · Alta: ejecutado |
| Requisito, brecha, acción y cambio asociados | Requisito [R-09](DOCUMENTATION_TRACEABILITY.md) · Brecha [G-02](DOCUMENTATION_GAP_ANALYSIS.md) · Acción [A-01](DOCUMENTATION_REMEDIATION_PLAN.md) · Cambio [C-03](DOCUMENTATION_CHANGELOG.md) |

## H-004 · Cuerpo de la respuesta 401

| Campo | Detalle |
|---|---|
| Categoría y severidad | Contrato · **MEDIUM** |
| Documento, ubicación y versión | README.md línea 454, en `a4d0284` |
| Afirmación y discrepancia observada | Decía que el 401 llega sin cuerpo. Llega con el JSON de error de Spring Boot, sin `errorCode`. |
| Evidencia reproducible y fuentes en conflicto | V-07. Las pruebas con MockMvc no lo muestran porque no pasan por `/error`. |
| Impacto y carácter bloqueante | Contrato equivocado para quien escribe un cliente. |
| Recomendación y criterio de cierre | Corregir la frase. Se cierra si coincide con la respuesta real. |
| Estado y confianza justificada | **FIXED** · Alta: ejecutado |
| Requisito, brecha, acción y cambio asociados | Requisito [R-01](DOCUMENTATION_TRACEABILITY.md) · Brecha ninguna · Acción [A-01](DOCUMENTATION_REMEDIATION_PLAN.md) · Cambio [C-04](DOCUMENTATION_CHANGELOG.md) |

## H-005 · La página web no aparecía en la descripción de la arquitectura

| Campo | Detalle |
|---|---|
| Categoría y severidad | Arquitectura · **MEDIUM** |
| Documento, ubicación y versión | README.md líneas 116, 121, 140 a 144, 206, 213, 215, 217, 407 y 1138; `docs/images/arquitectura.svg`, en `a4d0284` |
| Afirmación y discrepancia observada | El dibujo y varias frases describían el sistema antes de `showcase-service`: «los servicios nunca se llaman», «único servicio con API», «solo escucha». |
| Evidencia reproducible y fuentes en conflicto | `HttpBookingGateway`, `HttpSeatInventory`, `SagaEventsListener` y `ShowController`. |
| Impacto y carácter bloqueante | Primer modelo mental incorrecto. Un cambio de contrato podría romper la página sin aviso. |
| Recomendación y criterio de cierre | Rehacer el dibujo y corregir las frases en los dos idiomas. |
| Estado y confianza justificada | **FIXED** · Alta: leído en el código por dos revisores |
| Requisito, brecha, acción y cambio asociados | Requisito [R-08](DOCUMENTATION_TRACEABILITY.md) · Brecha ninguna · Acción [A-01](DOCUMENTATION_REMEDIATION_PLAN.md) · Cambio [C-05](DOCUMENTATION_CHANGELOG.md) |

## H-006 · Kafka no arranca en Linux

| Campo | Detalle |
|---|---|
| Categoría y severidad | Exactitud · **MEDIUM** |
| Documento, ubicación y versión | README.md línea 250; `compose.yaml`, en `a4d0284` |
| Afirmación y discrepancia observada | Docker crea `data/kafka` como root y la imagen usa el usuario 1000. |
| Evidencia reproducible y fuentes en conflicto | V-06: se detiene con `AccessDeniedException`. Con el dueño correcto, arranca. |
| Impacto y carácter bloqueante | La guía no servía en Linux sin Docker Desktop. |
| Recomendación y criterio de cierre | Añadir el comando previo. Se cierra si Kafka arranca al aplicarlo. |
| Estado y confianza justificada | **FIXED** · Media-alta: probado en WSL, no en un Linux nativo |
| Requisito, brecha, acción y cambio asociados | Requisito [R-09](DOCUMENTATION_TRACEABILITY.md) · Brecha [G-02](DOCUMENTATION_GAP_ANALYSIS.md) · Acción [A-01](DOCUMENTATION_REMEDIATION_PLAN.md) · Cambio [C-06](DOCUMENTATION_CHANGELOG.md) |

## H-007 · Pasos que dependían de supuestos

| Campo | Detalle |
|---|---|
| Categoría y severidad | Procedimiento · **MEDIUM** |
| Documento, ubicación y versión | README.md líneas 247 a 284, 301, 318, 473 y 1277, en `a4d0284` |
| Afirmación y discrepancia observada | `up -d` no espera a PostgreSQL. En Windows no se puede recompilar con los JAR en uso. Dos ejemplos usaban el mismo asiento. «Parar» no incluía los servicios. |
| Evidencia reproducible y fuentes en conflicto | V-01 y V-05 (`Failed to delete … showcase-service-0.0.1-SNAPSHOT.jar`). |
| Impacto y carácter bloqueante | Errores en el primer uso, sin explicación. |
| Recomendación y criterio de cierre | Usar `--wait`, avisar antes de compilar y separar los asientos. |
| Estado y confianza justificada | **FIXED** · Alta: ejecutado |
| Requisito, brecha, acción y cambio asociados | Requisito [R-09](DOCUMENTATION_TRACEABILITY.md) · Brecha [G-02](DOCUMENTATION_GAP_ANALYSIS.md) · Acción [A-01](DOCUMENTATION_REMEDIATION_PLAN.md) · Cambio [C-07](DOCUMENTATION_CHANGELOG.md) |

## H-008 · Diagnóstico incompleto

| Campo | Detalle |
|---|---|
| Categoría y severidad | Operación · **MEDIUM** |
| Documento, ubicación y versión | README.md líneas 328 a 341, en `a4d0284` |
| Afirmación y discrepancia observada | Faltaban dónde está el log, los puertos ocupados y el mensaje «Inventario no contesta». |
| Evidencia reproducible y fuentes en conflicto | Búsqueda en la sección 3.6. V-04 muestra ese mensaje. |
| Impacto y carácter bloqueante | La persona no sabe dónde mirar. |
| Recomendación y criterio de cierre | Completar la tabla. |
| Estado y confianza justificada | **FIXED** · Alta |
| Requisito, brecha, acción y cambio asociados | Requisito [R-09](DOCUMENTATION_TRACEABILITY.md) · Brecha [G-02](DOCUMENTATION_GAP_ANALYSIS.md) · Acción [A-01](DOCUMENTATION_REMEDIATION_PLAN.md) · Cambio [C-08](DOCUMENTATION_CHANGELOG.md) |

## H-009 · Recuperación de eventos incompleta

| Campo | Detalle |
|---|---|
| Categoría y severidad | Operación · **MEDIUM** |
| Documento, ubicación y versión | README.md líneas 1234 a 1271, en `a4d0284` |
| Afirmación y discrepancia observada | 6.4 no decía cómo encontrar ni reenviar un evento fallido. La tabla de 6.5 omitía `REJECTED`. No se indicaba cómo salir de las consolas. |
| Evidencia reproducible y fuentes en conflicto | `OutboxRelay` y `SeatReservationEventListener` de booking. V-08: el evento reenviado sale de la tabla. |
| Impacto y carácter bloqueante | Sagas a medias sin procedimiento de reparación. |
| Recomendación y criterio de cierre | Añadir consulta, reenvío y la fila que falta. |
| Estado y confianza justificada | **FIXED** · Alta: ejecutado |
| Requisito, brecha, acción y cambio asociados | Requisito [R-07](DOCUMENTATION_TRACEABILITY.md) · Brecha [G-03](DOCUMENTATION_GAP_ANALYSIS.md) · Acción [A-01](DOCUMENTATION_REMEDIATION_PLAN.md) · Cambio [C-09](DOCUMENTATION_CHANGELOG.md) |

## H-010 · mockups parecía una propuesta pendiente

| Campo | Detalle |
|---|---|
| Categoría y severidad | Vigencia · **MEDIUM** |
| Documento, ubicación y versión | `mockups/README.md` líneas 1 a 5, en `a4d0284` |
| Afirmación y discrepancia observada | El título y la introducción presentaban el diseño como propuesta. El aviso de que está construido aparecía en la línea 94. |
| Evidencia reproducible y fuentes en conflicto | Comparación con `services/showcase`. |
| Impacto y carácter bloqueante | Confundir el prototipo con la página real. |
| Recomendación y criterio de cierre | Poner el estado al principio. |
| Estado y confianza justificada | **FIXED** · Alta |
| Requisito, brecha, acción y cambio asociados | Requisito [R-08](DOCUMENTATION_TRACEABILITY.md) · Brecha ninguna · Acción [A-01](DOCUMENTATION_REMEDIATION_PLAN.md) · Cambio [C-10](DOCUMENTATION_CHANGELOG.md) |

## H-011 · Contrato OpenAPI incompleto

| Campo | Detalle |
|---|---|
| Categoría y severidad | Contrato · **MEDIUM** |
| Documento, ubicación y versión | Especificación generada en `/v3/api-docs`, en `a4d0284` |
| Afirmación y discrepancia observada | Solo declara `202` y `200`. No incluye los errores ni marca `amount` como obligatorio. El README sí los explica. |
| Evidencia reproducible y fuentes en conflicto | V-01: respuestas y campo `required` de la especificación generada. |
| Impacto y carácter bloqueante | Un cliente generado trataría `amount` como opcional y no conocería los errores. No bloquea. |
| Recomendación y criterio de cierre | Anotar los controladores y `BookingRequest`. Se cierra cuando la especificación incluya 400, 401, 404 y `amount`. |
| Estado y confianza justificada | **FIXED** · Alta: ejecutado. Corregido en una segunda ronda, a petición del usuario |
| Requisito, brecha, acción y cambio asociados | Requisito [R-01](DOCUMENTATION_TRACEABILITY.md) · Brecha [G-04](DOCUMENTATION_GAP_ANALYSIS.md) · Acción [A-02](DOCUMENTATION_REMEDIATION_PLAN.md) · Cambio [C-16](DOCUMENTATION_CHANGELOG.md) |

## H-012 · Tabla de errores incompleta

| Campo | Detalle |
|---|---|
| Categoría y severidad | Contrato · **LOW** |
| Documento, ubicación y versión | README.md líneas 389 y 456 a 463, en `a4d0284` |
| Afirmación y discrepancia observada | Omitía los errores que detecta Spring, el idioma de los mensajes y que la lista de campos es solo de booking-service. |
| Evidencia reproducible y fuentes en conflicto | V-07: `UNSUPPORTED_MEDIA_TYPE`, `NOT_FOUND` y mensajes en tres idiomas. |
| Impacto y carácter bloqueante | Errores inesperados para un cliente. |
| Recomendación y criterio de cierre | Completar la tabla. |
| Estado y confianza justificada | **FIXED** · Alta: ejecutado |
| Requisito, brecha, acción y cambio asociados | Requisito [R-01](DOCUMENTATION_TRACEABILITY.md) · Brecha ninguna · Acción [A-01](DOCUMENTATION_REMEDIATION_PLAN.md) · Cambio [C-04](DOCUMENTATION_CHANGELOG.md) |

## H-013 · Tres diagramas de secuencia imprecisos

| Campo | Detalle |
|---|---|
| Categoría y severidad | Diagramas · **LOW** |
| Documento, ubicación y versión | README.md, diagramas de 2.4, 4.2.4 y 4.5.2, en `a4d0284` |
| Afirmación y discrepancia observada | El vencimiento aparecía después del evento de pago. `LOCKED` parecía consultar la reserva. Faltaba la comprobación previa de butacas. |
| Evidencia reproducible y fuentes en conflicto | `SeatReservationEventListener` y `SagaService.priceOf`. |
| Impacto y carácter bloqueante | Interpretación errónea de casos secundarios. |
| Recomendación y criterio de cierre | Corregir los tres en los dos idiomas. |
| Estado y confianza justificada | **FIXED** · Alta |
| Requisito, brecha, acción y cambio asociados | Requisito [R-05](DOCUMENTATION_TRACEABILITY.md), [R-08](DOCUMENTATION_TRACEABILITY.md) · Brecha ninguna · Acción [A-01](DOCUMENTATION_REMEDIATION_PLAN.md) · Cambio [C-11](DOCUMENTATION_CHANGELOG.md) |

## H-014 · Qué cambia el estado de un asiento

| Campo | Detalle |
|---|---|
| Categoría y severidad | Exactitud · **LOW** |
| Documento, ubicación y versión | README.md líneas 670 y 702, en `a4d0284` |
| Afirmación y discrepancia observada | Decía que solo cambia con eventos de Kafka. También cambia al vencer una reserva y al reponer la demostración. |
| Evidencia reproducible y fuentes en conflicto | `ReservationExpiryJob` y `DemoSeatsJob`. |
| Impacto y carácter bloqueante | Diagnóstico equivocado de un asiento liberado. |
| Recomendación y criterio de cierre | Corregir la frase. |
| Estado y confianza justificada | **FIXED** · Alta |
| Requisito, brecha, acción y cambio asociados | Requisito [R-05](DOCUMENTATION_TRACEABILITY.md) · Brecha ninguna · Acción [A-01](DOCUMENTATION_REMEDIATION_PLAN.md) · Cambio [C-12](DOCUMENTATION_CHANGELOG.md) |

## H-015 · El mismo error en un comentario del código

| Campo | Detalle |
|---|---|
| Categoría y severidad | Exactitud · **LOW** |
| Documento, ubicación y versión | `ShowController.java` línea 16, en `a4d0284` |
| Afirmación y discrepancia observada | El Javadoc dice que los asientos solo cambian con los eventos de la saga. |
| Evidencia reproducible y fuentes en conflicto | Mismas clases que H-014. |
| Impacto y carácter bloqueante | Comentario engañoso. No cambia el comportamiento. |
| Recomendación y criterio de cierre | Corregir el Javadoc. |
| Estado y confianza justificada | **FIXED** · Alta. Corregido en una segunda ronda, a petición del usuario |
| Requisito, brecha, acción y cambio asociados | Requisito [R-05](DOCUMENTATION_TRACEABILITY.md) · Brecha ninguna · Acción [A-03](DOCUMENTATION_REMEDIATION_PLAN.md) · Cambio [C-17](DOCUMENTATION_CHANGELOG.md) |

## H-016 · Efectos cruzados de la configuración

| Campo | Detalle |
|---|---|
| Categoría y severidad | Configuración · **LOW** |
| Documento, ubicación y versión | README.md líneas 733, 1179, 1185 y 1191, en `a4d0284` |
| Afirmación y discrepancia observada | No avisaba de que `app.kafka` está en dos archivos, de que la página necesita las funciones de demostración ni de que sus textos dicen siempre dos minutos. |
| Evidencia reproducible y fuentes en conflicto | `saga-defaults.yml`, `application.yml` de showcase, `DemoShowRepository` y `messages.properties`. |
| Impacto y carácter bloqueante | Cambios a medias. |
| Recomendación y criterio de cierre | Añadir los avisos. |
| Estado y confianza justificada | **FIXED** · Media-alta: leído, no ejecutado |
| Requisito, brecha, acción y cambio asociados | Requisito [R-08](DOCUMENTATION_TRACEABILITY.md) · Brecha ninguna · Acción [A-01](DOCUMENTATION_REMEDIATION_PLAN.md) · Cambio [C-13](DOCUMENTATION_CHANGELOG.md) |

## H-017 · Orden y paralelismo

| Campo | Detalle |
|---|---|
| Categoría y severidad | Exactitud · **LOW** |
| Documento, ubicación y versión | README.md líneas 146 y 1227, en `a4d0284` |
| Afirmación y discrepancia observada | El orden solo se garantiza dentro de cada topic. El límite de tres instancias no se aplica a la página web. Faltaban los grupos de Kafka. |
| Evidencia reproducible y fuentes en conflicto | `application.yml` de los cuatro servicios y `SagaStep`. |
| Impacto y carácter bloqueante | Decisiones de escalado con datos incompletos. |
| Recomendación y criterio de cierre | Precisar las dos frases y nombrar los grupos. |
| Estado y confianza justificada | **FIXED** · Alta |
| Requisito, brecha, acción y cambio asociados | Requisito [R-06](DOCUMENTATION_TRACEABILITY.md) · Brecha ninguna · Acción [A-01](DOCUMENTATION_REMEDIATION_PLAN.md) · Cambio [C-13](DOCUMENTATION_CHANGELOG.md) |

## H-018 · Respuestas de la página web

| Campo | Detalle |
|---|---|
| Categoría y severidad | Contrato · **LOW** |
| Documento, ubicación y versión | README.md líneas 1096 a 1106 y 1142, en `a4d0284` |
| Afirmación y discrepancia observada | Faltaban los códigos 400, 404 y 503, la redirección del resultado y la elección del final simulado. |
| Evidencia reproducible y fuentes en conflicto | `ErrorPages` y `BookingController`. V-01 y V-04. |
| Impacto y carácter bloqueante | Detalle ausente. |
| Recomendación y criterio de cierre | Completar la sección. |
| Estado y confianza justificada | **FIXED** · Alta |
| Requisito, brecha, acción y cambio asociados | Requisito [R-08](DOCUMENTATION_TRACEABILITY.md) · Brecha ninguna · Acción [A-01](DOCUMENTATION_REMEDIATION_PLAN.md) · Cambio [C-14](DOCUMENTATION_CHANGELOG.md) |

## H-019 · Términos con dos nombres

| Campo | Detalle |
|---|---|
| Categoría y severidad | Editorial · **LOW** |
| Documento, ubicación y versión | README.md líneas 98 y 308; `README.en.md` línea 124 y sección 4.5, en `a4d0284` |
| Afirmación y discrepancia observada | «Asiento» y «butaca» sin equivalencia. En inglés se mezclaban grafías y *movie* con *film*. |
| Evidencia reproducible y fuentes en conflicto | Lectura completa del revisor B. |
| Impacto y carácter bloqueante | Dudas menores. |
| Recomendación y criterio de cierre | Añadir al glosario y unificar el inglés. |
| Estado y confianza justificada | **FIXED** · Alta |
| Requisito, brecha, acción y cambio asociados | Requisito ninguno · Brecha ninguna · Acción [A-01](DOCUMENTATION_REMEDIATION_PLAN.md) · Cambio [C-15](DOCUMENTATION_CHANGELOG.md) |

## H-020 · .env.example no avisa sobre los símbolos

| Campo | Detalle |
|---|---|
| Categoría y severidad | Configuración · **LOW** |
| Documento, ubicación y versión | `.env.example`, en `a4d0284` |
| Afirmación y discrepancia observada | El aviso de H-003 está en el README, pero no en la plantilla que se edita. |
| Evidencia reproducible y fuentes en conflicto | Lectura del archivo. |
| Impacto y carácter bloqueante | Quien copie la plantilla sin leer la guía puede repetir el fallo. |
| Recomendación y criterio de cierre | Añadir un comentario. |
| Estado y confianza justificada | **FIXED** · Alta. Corregido en una segunda ronda, a petición del usuario |
| Requisito, brecha, acción y cambio asociados | Requisito [R-09](DOCUMENTATION_TRACEABILITY.md) · Brecha ninguna · Acción [A-03](DOCUMENTATION_REMEDIATION_PLAN.md) · Cambio [C-18](DOCUMENTATION_CHANGELOG.md) |

## H-021 · Garantía ante la caída de la base de datos

| Campo | Detalle |
|---|---|
| Categoría y severidad | Trazabilidad · **LOW** |
| Documento, ubicación y versión | README.md 6.1, fila 5, en `a4d0284` |
| Afirmación y discrepancia observada | La garantía está documentada, pero las pruebas solo comprueban cómo se clasifica el error, no la recuperación completa. |
| Evidencia reproducible y fuentes en conflicto | `KafkaErrorHandlingConfigTest`. No hay prueba que pare PostgreSQL. |
| Impacto y carácter bloqueante | Afirmación con evidencia parcial. |
| Recomendación y criterio de cierre | Añadir una prueba de integración, o declararlo como no probado. |
| Estado y confianza justificada | **FIXED** · Alta: ejecutado. Corregido en una tercera ronda, a petición del usuario |
| Requisito, brecha, acción y cambio asociados | Requisito [R-07](DOCUMENTATION_TRACEABILITY.md) · Brecha [G-05](DOCUMENTATION_GAP_ANALYSIS.md) · Acción [A-04](DOCUMENTATION_REMEDIATION_PLAN.md) · Cambio [C-19](DOCUMENTATION_CHANGELOG.md) |

## H-022 · Requisitos y decisiones sin historial

| Campo | Detalle |
|---|---|
| Categoría y severidad | Trazabilidad · **INFO** |
| Documento, ubicación y versión | README.md 2.5, en `a4d0284` |
| Afirmación y discrepancia observada | Hay diez decisiones con ventajas y costes, pero sin alternativas, estado ni fecha. No hay requisitos con identificador. |
| Evidencia reproducible y fuentes en conflicto | Búsqueda de ADR y requisitos en todo el repositorio. |
| Impacto y carácter bloqueante | Se conoce la decisión, no todo su porqué. Bajo en un proyecto de demostración. |
| Recomendación y criterio de cierre | Decidir si se quieren ADR. Bastaría una columna de alternativas. |
| Estado y confianza justificada | **FIXED** · Alta. El usuario eligió la columna de alternativas en lugar de ADR. Sigue sin haber requisitos con identificador, y se acepta en un proyecto de demostración |
| Requisito, brecha, acción y cambio asociados | Requisito todos · Brecha [G-06](DOCUMENTATION_GAP_ANALYSIS.md) · Acción [A-05](DOCUMENTATION_REMEDIATION_PLAN.md) · Cambio [C-21](DOCUMENTATION_CHANGELOG.md) |

## H-023 · Mantenimiento manual

| Campo | Detalle |
|---|---|
| Categoría y severidad | Mantenibilidad · **INFO** |
| Documento, ubicación y versión | `README.md` y `README.en.md`, en `a4d0284` |
| Afirmación y discrepancia observada | Dos archivos de más de 1300 líneas se sincronizan a mano, y nada comprueba enlaces, diagramas ni pruebas al subir cambios. |
| Evidencia reproducible y fuentes en conflicto | No existe `.github` ni otra integración continua. |
| Impacto y carácter bloqueante | La documentación puede separarse del código, como pasó con H-005. |
| Recomendación y criterio de cierre | Añadir una comprobación automática. |
| Estado y confianza justificada | **FIXED** · Alta: ejecutado en GitHub. Corregido en una cuarta ronda, a petición del usuario. Los README se siguen escribiendo a mano |
| Requisito, brecha, acción y cambio asociados | Requisito ninguno · Brecha [G-07](DOCUMENTATION_GAP_ANALYSIS.md) · Acción [A-06](DOCUMENTATION_REMEDIATION_PLAN.md) · Cambio [C-20](DOCUMENTATION_CHANGELOG.md) |

## H-024 · Fragmentos de un proyecto sin licencia

| Campo | Detalle |
|---|---|
| Categoría y severidad | Legal · **INFO** |
| Documento, ubicación y versión | README.md, sección 9, en `a4d0284` |
| Afirmación y discrepancia observada | El README declara que algunos fragmentos proceden de un proyecto publicado sin licencia, así que la MIT no los cubre. |
| Evidencia reproducible y fuentes en conflicto | Sección 9. |
| Impacto y carácter bloqueante | Riesgo de redistribución para terceros. Está declarado. |
| Recomendación y criterio de cierre | Mantener la nota. |
| Estado y confianza justificada | **ACCEPTED_RISK** · Alta. El responsable del proyecto decidió mantenerlo («Déjalo como está») |
| Requisito, brecha, acción y cambio asociados | Requisito ninguno · Brecha ninguna · Acción [A-07](DOCUMENTATION_REMEDIATION_PLAN.md) · Cambio ninguno |
