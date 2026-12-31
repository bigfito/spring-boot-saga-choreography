# Auditoría documental

## 1. Resumen ejecutivo

**saga-choreography**, 31 de diciembre de 2026. Se ha comprobado si otra persona podría entender, arrancar, operar y mantener el proyecto solo con su documentación.

- **Veredicto: READY FOR DELIVERY.**
- **Puntuación:** 52,6 antes de corregir (Significant Remediation Required) y **96,5 después (Excellent)**.
- **Hallazgos:** 24, ninguno crítico. 22 corregidos, uno pendiente y uno aceptado.
- **Lo más grave, ya corregido:** una garantía falsa sobre el vencimiento de las reservas y la falta de una guía para actualizar una base con datos.
- **Pendiente, sin bloquear:** decidir sobre los ADR.

La base era buena: datos, configuración, eventos y estados coincidían con el código. Los fallos venían sobre todo de que la descripción general no se actualizó al añadir la página web.

Confianza alta en Windows. En Linux, alta en la compilación y las pruebas, y media en el arranque local.

## 2. Alcance

- **Audiencia:** de programadores que empiezan a perfiles sénior, según el propio README.
- **Objetivo de entrega:** proyecto de demostración y aprendizaje que se ejecuta en local.
- **Criterios de aceptación:** instalación reproducible, contratos y datos correctos, arquitectura fiel, y seguridad y recuperación explicadas.
- **Revisado:** los dos README completos, `mockups/README.md`, 13 diagramas por idioma, el dibujo de arquitectura, comentarios de configuración, migraciones y OpenAPI.
- **Excluido:** `.env`, `data/`, `target/` y carpetas de los editores.

## 3. Línea base del repositorio

`main` en `a4d0284`, igual que `origin/main`, sin cambios locales y con 30 commits. La auditoría trabaja en la rama `docs/documentation-audit`. Hay 119 clases Java de producción y 43 archivos de prueba en cinco módulos.

## 4. Metodología

Cada afirmación relevante se comparó con código, SQL, configuración o pruebas, y también a la inversa. Los procedimientos se ejecutaron en una copia limpia, con contenedores propios que se eliminaron al terminar. Una afirmación solo se da por corregida tras comprobarla.

Los criterios de la puntuación se fijaron después de la revisión, no antes: conviene leer la nota como orientación.

### Audit Execution Governance

Modalidad con subagentes: sí. Máximo autorizado: 2. Participantes distintos utilizados: 2, ambos de solo lectura y sin delegar. El responsable principal revisó arquitectura, seguridad, operación y trazabilidad, ejecutó todas las pruebas, decidió cada hallazgo e hizo todas las correcciones. En una segunda ronda, el usuario pidió corregir H-011, H-015 y H-020, que exigían tocar código y configuración, en una tercera, la prueba de H-021, y en una cuarta, la automatización de H-023.

| Momento | Decisión o cambio de autorización | Máximo vigente | Asignación, responsable y alcance | Estado o cancelación | Evidencia recibida |
|---|---|---|---|---|---|
| Análisis previo | Se propone y se espera respuesta | 0 | Responsable principal: inventario | Terminado | Inventario |
| Respuesta del usuario | «Autorizo 2» | 2 | Ninguna todavía | Vigente | Mensaje en la conversación |
| Revisión | Sin cambios | 2 | Revisor A: README 2, 4, 5, 6 y 8 frente al código | Terminado | 23 discrepancias con archivo y línea |
| Revisión | Sin cambios | 2 | Revisor B: puesta en marcha, enlaces, idiomas, mockups y redacción | Terminado | 17 discrepancias con evidencia |
| Validación y cierre | Sin cambios | 2 | Responsable principal | Terminado | V-01 a V-12 |

## 5. Inventario documental

| ID y documento | Ruta y versión | Propósito | Estado | Relaciones | Problemas o límites |
|---|---|---|---|---|---|
| DOC-01 README | `README.md` | Guía principal | Vigente, corregido | DOC-02 | Extenso |
| DOC-02 README en inglés | `README.en.md` | Traducción | Vigente, corregido | DOC-01 | Se sincroniza a mano |
| DOC-03 Diseño del frontend | `mockups/README.md` | Propuesta original | Histórico, corregido | `services/showcase` | Usa datos simulados |
| DOC-04 Dibujos y etiquetas | `docs/images`, 45 SVG | Arquitectura y estilo | Vigente, dos corregidos | DOC-01 y DOC-02 | Ninguno sin usar |
| DOC-05 Contrato de la API | `/v3/api-docs` | OpenAPI generado | Vigente, corregido | booking-service | [H-011](DOCUMENTATION_FINDINGS.md#h-011--contrato-openapi-incompleto) |
| DOC-06 Configuración comentada | `compose.yaml`, `.env.example`, `application.yml` | Referencia | Vigente | DOC-01 | [H-020](DOCUMENTATION_FINDINGS.md#h-020--envexample-no-avisa-sobre-los-símbolos) |
| DOC-07 Migraciones | `db/migration`, `db/demo` | Modelo de datos | Vigente | DOC-01 | Ninguno |
| DOC-08 Licencia | `LICENSE` | MIT | Vigente | README 9 | [H-024](DOCUMENTATION_FINDINGS.md#h-024--fragmentos-de-un-proyecto-sin-licencia) |

## 6. Evaluación global

| Dimensión | Peso | Criterios y evidencia | Aprobados / evaluados | Pendientes o excluidos | Nota y justificación |
|---|---|---|---|---|---|
| Exactitud técnica | 20 | 9 criterios. Todos cumplidos | 4 → 9 de 9 | 0 | 44,4 → **100,0** |
| Correspondencia con el código | 20 | 15 criterios. Todos cumplidos | 8 → 15 de 15 | 0 | 53,3 → **100,0** |
| Consistencia transversal | 15 | 10 criterios. Todos cumplidos | 2 → 10 de 10 | 0 | 20,0 → **100,0** |
| Cobertura documental | 15 | 13 criterios. Todos cumplidos | 10 → 13 de 13 | 0 | 76,9 → **100,0** |
| Diagramas | 10 | 14 criterios. Todos cumplidos | 10 → 14 de 14 | 0 | 71,4 → **100,0** |
| Trazabilidad y decisiones | 10 | 8 criterios. Fallan: Decisiones con alternativas, estado y fecha ([H-022](DOCUMENTATION_FINDINGS.md#h-022--requisitos-y-decisiones-sin-historial)); Requisitos con identificador ([H-022](DOCUMENTATION_FINDINGS.md#h-022--requisitos-y-decisiones-sin-historial)) | 4 → 6 de 8 | 0 | 50,0 → **75,0** |
| Calidad editorial | 5 | 6 criterios. Todos cumplidos | 4 → 6 de 6 | 0 | 66,7 → **100,0** |
| Mantenibilidad | 5 | 5 criterios. Fallan: Un solo lugar por dato ([H-023](DOCUMENTATION_FINDINGS.md#h-023--mantenimiento-manual)) | 3 → 4 de 5 | 0 | 60,0 → **80,0** |

**Global: 52,6 → 96,5** (Excellent). Se calcula con los pesos originales, como suma de cada nota por su peso entre 100. No se ha excluido ningún criterio.

<details>
<summary>Exactitud técnica</summary>

| Criterio | Antes | Después | Evidencia |
|---|---|---|---|
| Instalación en limpio en Windows | PASS | PASS | V-01 |
| Arranque de Kafka en Linux sin preparar nada más | FAIL | PASS | [H-006](DOCUMENTATION_FINDINGS.md#h-006--kafka-no-arranca-en-linux), V-06 |
| Contraseñas válidas para Docker y Spring | FAIL | PASS | [H-003](DOCUMENTATION_FINDINGS.md#h-003--contraseñas-con-símbolos-en-env), V-03 |
| Primera reserva y escenarios de la API, seguidos en orden | FAIL | PASS | [H-007](DOCUMENTATION_FINDINGS.md#h-007--pasos-que-dependían-de-supuestos), V-01 |
| Recompilar con los servicios en marcha | FAIL | PASS | [H-007](DOCUMENTATION_FINDINGS.md#h-007--pasos-que-dependían-de-supuestos), V-05 |
| Tabla de síntomas y causas | FAIL | PASS | [H-001](DOCUMENTATION_FINDINGS.md#h-001--plazo-de-la-reserva-cuando-inventario-está-parado), V-04 |
| Recuperar un mensaje de un topic -dlt | PASS | PASS | V-02 |
| Explorar las tablas | PASS | PASS | V-01 |
| Versiones declaradas | PASS | PASS | pom.xml y compose.yaml |

</details>

<details>
<summary>Correspondencia con el código</summary>

| Criterio | Antes | Después | Evidencia |
|---|---|---|---|
| Métodos, rutas y acceso de los endpoints | PASS | PASS | V-01 |
| Respuesta 401 | FAIL | PASS | [H-004](DOCUMENTATION_FINDINGS.md#h-004--cuerpo-de-la-respuesta-401), V-07 |
| Tabla de errores de la API | FAIL | PASS | [H-012](DOCUMENTATION_FINDINGS.md#h-012--tabla-de-errores-incompleta), V-07 |
| Límites de validación | PASS | PASS | V-01 y EventValidationTest |
| Topics, claves y campos de los eventos | PASS | PASS | SagaTopics y registros de eventos |
| Efecto de cada evento en -dlt | FAIL | PASS | [H-009](DOCUMENTATION_FINDINGS.md#h-009--recuperación-de-eventos-incompleta) |
| Tablas y columnas tras V3 | PASS | PASS | V-01 y migraciones |
| Índices y restricciones | PASS | PASS | migraciones V1 a V3 |
| Variables de entorno y sus valores | PASS | PASS | application.yml y compose.yaml |
| Propiedades y sus valores | PASS | PASS | saga-defaults.yml |
| Reintentos | PASS | PASS | KafkaErrorHandlingConfig |
| Qué cambia el estado de un asiento | FAIL | PASS | [H-014](DOCUMENTATION_FINDINGS.md#h-014--qué-cambia-el-estado-de-un-asiento) |
| Respuestas de la página web | FAIL | PASS | [H-018](DOCUMENTATION_FINDINGS.md#h-018--respuestas-de-la-página-web), V-01 |
| Contrato OpenAPI generado | FAIL | PASS | [H-011](DOCUMENTATION_FINDINGS.md#h-011--contrato-openapi-incompleto), V-12 |
| Javadoc de ShowController | FAIL | PASS | [H-015](DOCUMENTATION_FINDINGS.md#h-015--el-mismo-error-en-un-comentario-del-código) |

</details>

<details>
<summary>Consistencia transversal</summary>

| Criterio | Antes | Después | Evidencia |
|---|---|---|---|
| Reglas de arquitectura y página web | FAIL | PASS | [H-005](DOCUMENTATION_FINDINGS.md#h-005--la-página-web-no-aparecía-en-la-descripción-de-la-arquitectura) |
| Quién ofrece una API | FAIL | PASS | [H-005](DOCUMENTATION_FINDINGS.md#h-005--la-página-web-no-aparecía-en-la-descripción-de-la-arquitectura) |
| Quién consume cada topic | FAIL | PASS | [H-005](DOCUMENTATION_FINDINGS.md#h-005--la-página-web-no-aparecía-en-la-descripción-de-la-arquitectura) |
| Plazo de la reserva y papel de inventario | FAIL | PASS | [H-001](DOCUMENTATION_FINDINGS.md#h-001--plazo-de-la-reserva-cuando-inventario-está-parado) |
| Escalado de cada servicio | FAIL | PASS | [H-017](DOCUMENTATION_FINDINGS.md#h-017--orden-y-paralelismo) |
| Estructura y comandos iguales en los dos idiomas | PASS | PASS | V-09 |
| Puertos y nombres entre guías y configuración | PASS | PASS | V-01 |
| Términos | FAIL | PASS | [H-019](DOCUMENTATION_FINDINGS.md#h-019--términos-con-dos-nombres) |
| Estado del diseño en mockups | FAIL | PASS | [H-010](DOCUMENTATION_FINDINGS.md#h-010--mockups-parecía-una-propuesta-pendiente) |
| Aviso sobre contraseñas también en .env.example | FAIL | PASS | [H-020](DOCUMENTATION_FINDINGS.md#h-020--envexample-no-avisa-sobre-los-símbolos) |

</details>

<details>
<summary>Cobertura documental</summary>

| Criterio | Antes | Después | Evidencia |
|---|---|---|---|
| Propósito | PASS | PASS | README 1 |
| Arquitectura | PASS | PASS | README 2 |
| Puesta en marcha | PASS | PASS | README 3 |
| API y eventos | PASS | PASS | README 4 |
| Modelo de datos | PASS | PASS | README 4 |
| Configuración | PASS | PASS | README 5 |
| Fiabilidad y operación | PASS | PASS | README 6 |
| Pruebas | PASS | PASS | README 7 |
| Límites y seguridad | PASS | PASS | README 8 y 4.1.4 |
| Licencia | PASS | PASS | README 9 |
| Actualizar y volver atrás | FAIL | PASS | [H-002](DOCUMENTATION_FINDINGS.md#h-002--actualizar-una-base-con-datos), V-08 |
| Diagnóstico y logs | FAIL | PASS | [H-008](DOCUMENTATION_FINDINGS.md#h-008--diagnóstico-incompleto) |
| Recuperar un evento no enviado | FAIL | PASS | [H-009](DOCUMENTATION_FINDINGS.md#h-009--recuperación-de-eventos-incompleta), V-08 |

</details>

<details>
<summary>Diagramas</summary>

| Criterio | Antes | Después | Evidencia |
|---|---|---|---|
| Arquitectura | FAIL | PASS | [H-005](DOCUMENTATION_FINDINGS.md#h-005--la-página-web-no-aparecía-en-la-descripción-de-la-arquitectura), V-10 |
| 2.4 Saga completa | FAIL | PASS | [H-013](DOCUMENTATION_FINDINGS.md#h-013--tres-diagramas-de-secuencia-imprecisos), V-10 |
| 4.2.4 Crear y consultar | PASS | PASS | V-10 |
| 4.2.4 Recibir el resultado | FAIL | PASS | [H-013](DOCUMENTATION_FINDINGS.md#h-013--tres-diagramas-de-secuencia-imprecisos), V-10 |
| 4.2.4 Estados de la reserva | PASS | PASS | V-10 |
| 4.2.5 Datos de booking | PASS | PASS | V-10 |
| 4.3.4 Apartar | PASS | PASS | V-10 |
| 4.3.4 Vender o liberar | PASS | PASS | V-10 |
| 4.3.4 Estados de la reserva de asientos | PASS | PASS | V-10 |
| 4.3.5 Datos de inventory | PASS | PASS | V-10 |
| 4.4.4 Cobrar y reembolsar | PASS | PASS | V-10 |
| 4.4.4 Estados del pago | PASS | PASS | V-10 |
| 4.4.5 Datos de payment | PASS | PASS | V-10 |
| 4.5.2 Página web | FAIL | PASS | [H-013](DOCUMENTATION_FINDINGS.md#h-013--tres-diagramas-de-secuencia-imprecisos), V-10 |

</details>

<details>
<summary>Trazabilidad y decisiones</summary>

| Criterio | Antes | Después | Evidencia |
|---|---|---|---|
| Garantías 1, 2, 3, 4 y 6 con prueba | PASS | PASS | [R-02](DOCUMENTATION_TRACEABILITY.md) a [R-07](DOCUMENTATION_TRACEABILITY.md) |
| Garantía 5 con prueba de extremo a extremo | FAIL | PASS | [H-021](DOCUMENTATION_FINDINGS.md#h-021--garantía-ante-la-caída-de-la-base-de-datos), V-13 |
| Decisiones con ventajas y costes | PASS | PASS | README 2.5 |
| Decisiones que coinciden con el código | FAIL | PASS | [H-005](DOCUMENTATION_FINDINGS.md#h-005--la-página-web-no-aparecía-en-la-descripción-de-la-arquitectura) |
| Decisiones con alternativas, estado y fecha | FAIL | FAIL | [H-022](DOCUMENTATION_FINDINGS.md#h-022--requisitos-y-decisiones-sin-historial) |
| Requisitos con identificador | FAIL | FAIL | [H-022](DOCUMENTATION_FINDINGS.md#h-022--requisitos-y-decisiones-sin-historial) |
| Funciones del código documentadas | PASS | PASS | matriz de trazabilidad |
| Reglas de arquitectura verificadas | PASS | PASS | ArchitectureTest en los cuatro servicios |

</details>

<details>
<summary>Calidad editorial</summary>

| Criterio | Antes | Después | Evidencia |
|---|---|---|---|
| Enlaces y anclas | PASS | PASS | V-09 |
| Tablas y bloques Markdown | PASS | PASS | V-09 |
| Glosario de los términos usados | FAIL | PASS | [H-019](DOCUMENTATION_FINDINGS.md#h-019--términos-con-dos-nombres) |
| Ortografía única en inglés | FAIL | PASS | [H-019](DOCUMENTATION_FINDINGS.md#h-019--términos-con-dos-nombres) |
| Redacción en español | PASS | PASS | revisor B |
| Rutas de lectura | PASS | PASS | README 1.2 |

</details>

<details>
<summary>Mantenibilidad</summary>

| Criterio | Antes | Después | Evidencia |
|---|---|---|---|
| Fuente editable de los diagramas | PASS | PASS | Mermaid y SVG |
| Aviso de sincronización entre idiomas | PASS | PASS | cabecera de los README |
| API documentada desde el código | PASS | PASS | springdoc |
| Un solo lugar por dato | FAIL | FAIL | [H-023](DOCUMENTATION_FINDINGS.md#h-023--mantenimiento-manual) |
| Comprobación automática de la documentación | FAIL | PASS | [H-023](DOCUMENTATION_FINDINGS.md#h-023--mantenimiento-manual), V-14 |

</details>

## 7. Hallazgos por severidad

| Severidad | Iniciales | Corregidos | Pendientes | Riesgo aceptado |
|---|---|---|---|---|
| CRITICAL | 0 | 0 | 0 | 0 |
| HIGH | 2 | 2 | 0 | 0 |
| MEDIUM | 9 | 9 | 0 | 0 |
| LOW | 10 | 10 | 0 | 0 |
| INFO | 3 | 1 | 1 | 1 |

Detalle en el [registro de hallazgos](DOCUMENTATION_FINDINGS.md).

## 8. Concordancia arquitectónica

- **Reales y documentados:** los tres servicios de la saga, la página web, el módulo compartido, Kafka y PostgreSQL.
- **Contradicción corregida:** la página web usa HTTP y escucha los tres topics, algo que la vista general no recogía ([H-005](DOCUMENTATION_FINDINGS.md#h-005--la-página-web-no-aparecía-en-la-descripción-de-la-arquitectura)).
- **Punto crítico, ahora explícito:** sin inventario, las reservas ni avanzan ni vencen ([H-001](DOCUMENTATION_FINDINGS.md#h-001--plazo-de-la-reserva-cuando-inventario-está-parado)).
- **Planeado u obsoleto:** nada, salvo el prototipo de `mockups`, ya marcado como histórico.

## 9. Correspondencia con el código

Coinciden rutas, límites de validación, eventos, reintentos, tablas, tipos, claves, índices y valores por defecto. Se corrigieron el formato del 401, varios detalles de errores y respuestas, el contrato OpenAPI ([H-011](DOCUMENTATION_FINDINGS.md#h-011--contrato-openapi-incompleto)) y un comentario de `ShowController` ([H-015](DOCUMENTATION_FINDINGS.md#h-015--el-mismo-error-en-un-comentario-del-código)).

## 10. Evaluación de diagramas

La columna de fidelidad describe el resultado final en los dos idiomas.

| Fuente y propósito | Sintaxis | Renderizado | Inspección visual | Fidelidad al sistema | Evidencia y límites |
|---|---|---|---|---|---|
| Arquitectura (2.1) | Correcta | Correcto | Correcta | Corregido: faltaba la página web. [H-005](DOCUMENTATION_FINDINGS.md#h-005--la-página-web-no-aparecía-en-la-descripción-de-la-arquitectura) | V-10 |
| Saga completa (2.4) | Correcta | Correcto | Correcta | Corregido: vencimiento. [H-013](DOCUMENTATION_FINDINGS.md#h-013--tres-diagramas-de-secuencia-imprecisos) | V-10 |
| Crear y consultar (4.2.4) | Correcta | Correcto | Correcta | Fiel | V-10 |
| Recibir el resultado (4.2.4) | Correcta | Correcto | Correcta | Corregido: `LOCKED`. [H-013](DOCUMENTATION_FINDINGS.md#h-013--tres-diagramas-de-secuencia-imprecisos) | V-10 |
| Estados de la reserva (4.2.4) | Correcta | Correcto | Correcta | Fiel | V-10 |
| Datos de booking (4.2.5) | Correcta | Correcto | Correcta | Fiel | V-10 |
| Apartar (4.3.4) | Correcta | Correcto | Correcta | Fiel | V-10 |
| Vender o liberar (4.3.4) | Correcta | Correcto | Correcta | Fiel | V-10 |
| Estados de la reserva de asientos (4.3.4) | Correcta | Correcto | Correcta | Fiel | V-10 |
| Datos de inventory (4.3.5) | Correcta | Correcto | Correcta | Fiel | V-10 |
| Cobrar y reembolsar (4.4.4) | Correcta | Correcto | Correcta | Fiel | V-10 |
| Estados del pago (4.4.4) | Correcta | Correcto | Correcta | Fiel | V-10 |
| Datos de payment (4.4.5) | Correcta | Correcto | Correcta | Fiel | V-10 |
| Página web (4.5.2) | Correcta | Correcto | Correcta | Corregido: comprobación previa. [H-013](DOCUMENTATION_FINDINGS.md#h-013--tres-diagramas-de-secuencia-imprecisos) | V-10 |

De los diagramas sin cambios, la versión inglesa se dibujó, pero su inspección visual no se repitió.

## 11. Trazabilidad de requisitos

No hay requisitos escritos. La [matriz](DOCUMENTATION_TRACEABILITY.md) usa diez deducidos y dos funciones sin requisito. Todos tienen implementación, prueba y documentación. Queda una decisión ([H-022](DOCUMENTATION_FINDINGS.md#h-022--requisitos-y-decisiones-sin-historial)).

## 12. Evaluación de ADR

No hay ADR. La sección 2.5 del README recoge diez decisiones vigentes, con lo que aportan y lo que cuestan. El motivo se deduce de esa tabla, no de un registro de la época.

| Decisión y estado | Contexto y problema | Alternativas | Motivo acreditado | Consecuencias y riesgos | Evidencia o vacío |
|---|---|---|---|---|---|
| D-01 Coreografía | Resumido en 2.5 | Orquestador, nombrada | Columna «Qué aporta» | Columna «Qué cuesta» | Sin fecha ni historial. [H-022](DOCUMENTATION_FINDINGS.md#h-022--requisitos-y-decisiones-sin-historial) |
| D-02 Inventario decide | Resumido en 2.5 | No constan | Columna «Qué aporta» | Columna «Qué cuesta» | Sin fecha ni historial. [H-022](DOCUMENTATION_FINDINGS.md#h-022--requisitos-y-decisiones-sin-historial) |
| D-03 *Outbox* con sondeo | Resumido en 2.5 | No constan | Columna «Qué aporta» | Columna «Qué cuesta» | Sin fecha ni historial. [H-022](DOCUMENTATION_FINDINGS.md#h-022--requisitos-y-decisiones-sin-historial) |
| D-04 Al menos una vez | Resumido en 2.5 | No constan | Columna «Qué aporta» | Columna «Qué cuesta» | Sin fecha ni historial. [H-022](DOCUMENTATION_FINDINGS.md#h-022--requisitos-y-decisiones-sin-historial) |
| D-05 Bloqueo pesimista | Resumido en 2.5 | No constan | Columna «Qué aporta» | Columna «Qué cuesta» | Sin fecha ni historial. [H-022](DOCUMENTATION_FINDINGS.md#h-022--requisitos-y-decisiones-sin-historial) |
| D-06 `202` y consulta | Resumido en 2.5 | No constan | Columna «Qué aporta» | Columna «Qué cuesta» | Sin fecha ni historial. [H-022](DOCUMENTATION_FINDINGS.md#h-022--requisitos-y-decisiones-sin-historial) |
| D-07 Un esquema por servicio | Resumido en 2.5 | No constan | Columna «Qué aporta» | Columna «Qué cuesta» | Sin fecha ni historial. [H-022](DOCUMENTATION_FINDINGS.md#h-022--requisitos-y-decisiones-sin-historial) |
| D-08 Contratos compartidos | Resumido en 2.5 | No constan | Columna «Qué aporta» | Columna «Qué cuesta» | Sin fecha ni historial. [H-022](DOCUMENTATION_FINDINGS.md#h-022--requisitos-y-decisiones-sin-historial) |
| D-09 Hexagonal | Resumido en 2.5 | Duplicar entidades, nombrada | Columna «Qué aporta» | Columna «Qué cuesta» | Sin fecha ni historial. [H-022](DOCUMENTATION_FINDINGS.md#h-022--requisitos-y-decisiones-sin-historial) |
| D-10 Página aparte | Resumido en 2.5 | No constan | Columna «Qué aporta» | Columna «Qué cuesta» | Sin fecha ni historial. [H-022](DOCUMENTATION_FINDINGS.md#h-022--requisitos-y-decisiones-sin-historial) |

## 13. Seguridad y operación

| Control o procedimiento | Documentado | Implementado | Comprobado | Riesgo residual |
|---|---|---|---|---|
| Autenticación de la API | 4.2.1 | HTTP Basic | V-01 y V-07 | Una sola credencial. Declarado en 8 |
| Servicios sin autenticación | 4.1.4 | Solo salud, información y consulta de asientos | V-01 | No exponerlos fuera de local |
| Secretos | 3.2 y 5.1 | `.env` ignorado por Git. No arranca sin contraseñas | V-01 y `ApiSecurityPropertiesTest` | [H-020](DOCUMENTATION_FINDINGS.md#h-020--envexample-no-avisa-sobre-los-símbolos) |
| Credenciales fuera del navegador | 2.5 | La página llama desde el servidor | `HttpBookingGatewayTest` | Sin límite de reservas por visitante. Declarado en 8 |
| Cifrado y alta disponibilidad | 8 | No, solo local | Lectura | Declarado |
| Aislamiento entre esquemas | 2.5 y 8 | Por convención | Lectura | Usuario compartido. Declarado |
| Copia y vuelta atrás | 3.7 | `pg_dump` y `pg_restore` | V-08 | No incluye Kafka |
| Mensajes sin procesar | 6.4 y 6.5 | `-dlt` y `failed_at` | V-02 y V-08 | Nadie los vigila. Declarado en 8 |
| Vulnerabilidades de dependencias | No | No | No revisado | Fuera del alcance de esta auditoría |

## 14. Brechas documentales

Siete, seis de ellas cubiertas, incluidas las dos obligatorias. Ver el [análisis de brechas](DOCUMENTATION_GAP_ANALYSIS.md).

## 15. Correcciones aplicadas

Veinte cambios, en la [bitácora](DOCUMENTATION_CHANGELOG.md): quince de documentación, tres en código y configuración que no alteran el comportamiento, una prueba nueva y la automatización.

## 16. Resultados de validación

| ID | Comando o procedimiento saneado | Entorno y revisión | Método | Resultado y evidencia | Límites |
|---|---|---|---|---|---|
| V-01 | Instalación, arranque, 22 rutas, API, escenarios y tablas según las secciones 3 y 4 | Copia limpia en Windows, `a4d0284` | Ejecución | Correcto. El primer escenario falla después de 3.3 por usar el mismo asiento | No incluye IntelliJ |
| V-02 | Leer y reenviar un mensaje de `-dlt` (6.5) | Igual que V-01 | Ejecución | Correcto: el pago pasó a `REFUNDED` | Un topic de tres |
| V-03 | Arrancar pagos con `$` en la contraseña | Igual que V-01 | Ejecución | Falla: `password authentication failed` | Un símbolo de los citados. Los demás, por la lectura de `.env` de Docker |
| V-04 | Reserva y página web sin inventario | Igual que V-01, con plazo de 8 s | Ejecución | La reserva sigue en `PENDING`. La página responde `503` | No se esperó con el plazo real |
| V-05 | `mvn clean` con un JAR en uso | Windows | Ejecución | Código 1: `Failed to delete` | Solo Windows |
| V-06 | Kafka con la carpeta creada por Docker y con el dueño 1000 | Ubuntu en WSL 2 | Ejecución | Falla y arranca, respectivamente | No es un Linux nativo. El dueño se cambió desde un contenedor, no con `sudo` |
| V-07 | Respuestas 401, 404, 415 y 400, e idioma de los mensajes | Igual que V-01 | Ejecución | Coinciden con el texto corregido | Ninguno |
| V-08 | Secciones 3.7 y 6.4, con los comandos tomados del README | Versión `25b1d61` → `a4d0284` → `25b1d61`, con reservas e inventario | Ejecución | Copia, actualización, restauración y reenvío correctos | Dos intentos previos fallaron: uno por el guion de prueba y otro por faltar `IF EXISTS`, ya añadido. Pagos no participó |
| V-09 | Enlaces, anclas, columnas de las tablas e igualdad entre idiomas | Rama de la auditoría | Script local | Sin errores: mismas líneas, estructura y comandos | Las direcciones externas se comprobaron antes: la única pública responde 200 |
| V-10 | 26 diagramas Mermaid y 2 dibujos | Mermaid 11 en Chrome sin ventana | Ejecución y vista | Todos se dibujan. Vistos en español los 13, y los corregidos en los dos idiomas | Tema oscuro y GitHub no repetidos tras los cambios |
| V-11 | `mvn verify` | Tras la tercera ronda | Ejecución | 267 pruebas sin fallos en los cinco módulos | Ninguno |
| V-12 | `GET /v3/api-docs`: respuestas, esquema de error y campos obligatorios | Servicio arrancado por la prueba de integración | Ejecución | Declara 400, 401, 404 y 500, y `amount` como obligatorio | No declara 405 ni 415. Están en el README |
| V-13 | Parar PostgreSQL con eventos en camino y volver a arrancarlo | `payment-service` con contenedores propios | Ejecución | Tras más de cuatro intentos, cobra y reembolsa en orden, sin nada en `-dlt`. Sin los reintentos ilimitados, la prueba falla | Probado en un servicio: la política es común a los tres |
| V-14 | `mvn verify` y `check_docs.py` en GitHub Actions | Ubuntu 24.04, Java 25, [ejecución](https://github.com/bigfito/spring-boot-saga-choreography/actions/runs/53051929691) | Ejecución | Las dos tareas en verde. En local, el comprobador detecta siete errores hechos a propósito | No revisa enlaces externos, el dibujo de los diagramas ni el sentido de la traducción |

## 17. Limitaciones conocidas

1. **Independencia.** El responsable de la auditoría escribió antes gran parte de esta documentación. Los dos revisores la leyeron sin conocer sus sospechas, pero son del mismo tipo de sistema.
2. **Linux.** Las pruebas pasan en WSL y en GitHub Actions. De la guía de arranque solo se probó Kafka, en WSL.
3. **Sin ejecutar:** IntelliJ IDEA, carga y borrado de topics en Windows.

Ninguna impide el veredicto para el uso previsto.

## 18. Riesgos restantes

- Ningún bloqueo.
- **Aceptado:** fragmentos de un proyecto sin licencia ([H-024](DOCUMENTATION_FINDINGS.md#h-024--fragmentos-de-un-proyecto-sin-licencia)).
- **Pendiente de decisión:** requisitos y ADR ([H-022](DOCUMENTATION_FINDINGS.md#h-022--requisitos-y-decisiones-sin-historial)).
- **Vigilar:** la comprobación automática compara la estructura y los comandos de los dos README, no su sentido ni si coinciden con el código ([H-023](DOCUMENTATION_FINDINGS.md#h-023--mantenimiento-manual)).

## 19. Acciones recomendadas

1. Decidir si se quieren ADR.

Detalle en el [plan](DOCUMENTATION_REMEDIATION_PLAN.md).

## 20. Veredicto de preparación documental

**READY FOR DELIVERY**

Los criterios esenciales están demostrados: la instalación se reproduce (V-01), los contratos y datos coinciden con el código, la arquitectura es fiel y existen procedimientos probados de recuperación (V-02 y V-08).

Antes de fusionar, el veredicto era READY WITH CONDITIONS. Su última condición, llevar las correcciones a `main`, se cierra con el commit que incluye este informe.

El único hallazgo abierto ([H-022](DOCUMENTATION_FINDINGS.md#h-022--requisitos-y-decisiones-sin-historial)) es una mejora, no una condición.

La auditoría está **completa** para el alcance acordado.
