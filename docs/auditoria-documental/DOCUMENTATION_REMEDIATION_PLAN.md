# Plan de remediación

La prioridad 1 es la más alta. No hay acciones bloqueantes pendientes. El responsable de cada acción está por confirmar.

| ID | Actividad | Hallazgo o brecha | Prioridad | Dependencias | Resultado esperado | Criterio de aceptación y método | Estado |
|---|---|---|---|---|---|---|---|
| A-01 | Corregir la documentación | [H-001](DOCUMENTATION_FINDINGS.md#h-001--plazo-de-la-reserva-cuando-inventario-está-parado) a [H-010](DOCUMENTATION_FINDINGS.md#h-010--mockups-parecía-una-propuesta-pendiente), [H-012](DOCUMENTATION_FINDINGS.md#h-012--tabla-de-errores-incompleta) a [H-014](DOCUMENTATION_FINDINGS.md#h-014--qué-cambia-el-estado-de-un-asiento) y [H-016](DOCUMENTATION_FINDINGS.md#h-016--efectos-cruzados-de-la-configuración) a [H-019](DOCUMENTATION_FINDINGS.md#h-019--términos-con-dos-nombres) | 1 | Ninguna | Guías, dibujo y diagramas al día en los dos idiomas | Validaciones V-01 a V-10 | Hecha |
| A-02 | Completar el contrato OpenAPI | [H-011](DOCUMENTATION_FINDINGS.md#h-011--contrato-openapi-incompleto) | 2 | Cambio de código en booking-service | Errores 400, 401 y 404 declarados y `amount` obligatorio | V-12 | Hecha |
| A-03 | Corregir dos comentarios | [H-015](DOCUMENTATION_FINDINGS.md#h-015--el-mismo-error-en-un-comentario-del-código) y [H-020](DOCUMENTATION_FINDINGS.md#h-020--envexample-no-avisa-sobre-los-símbolos) | 2 | Ninguna | Javadoc de `ShowController` y aviso en `.env.example` | Lectura de los dos archivos | Hecha |
| A-04 | Probar la caída de PostgreSQL | [H-021](DOCUMENTATION_FINDINGS.md#h-021--garantía-ante-la-caída-de-la-base-de-datos) | 3 | Testcontainers | El evento se procesa al volver la base | Prueba de integración en verde | Pendiente |
| A-05 | Decidir si se escriben ADR | [H-022](DOCUMENTATION_FINDINGS.md#h-022--requisitos-y-decisiones-sin-historial) | 4 | Decisión de la persona responsable | Decisión registrada | Columna de alternativas, ADR o descarte explícito | Pendiente de decisión |
| A-06 | Automatizar las comprobaciones | [H-023](DOCUMENTATION_FINDINGS.md#h-023--mantenimiento-manual) | 4 | GitHub Actions u otro servicio | `mvn verify`, enlaces e igualdad entre idiomas en cada cambio | Ejecución en verde | Pendiente |
| A-07 | Mantener la nota de la licencia | [H-024](DOCUMENTATION_FINDINGS.md#h-024--fragmentos-de-un-proyecto-sin-licencia) | 4 | Ninguna | La sección 9 sigue al día | Revisarla si cambia el código heredado | Riesgo aceptado |
