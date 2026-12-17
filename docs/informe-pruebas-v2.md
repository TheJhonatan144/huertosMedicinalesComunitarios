# Informe parcial de pruebas de Allpana V2

- **Coordinación:** Ariel Baldeón
- **Ejecución:** 14–15 de diciembre de 2026, hora de Bogotá
- **Rama evaluada:** `origin/pinargote-eliana`
- **Revisión evaluada:** `ea2c1876858d3091d9c789c420e3396e6d076d01`
- **Plan y registro de casos:** [Plan de pruebas de Allpana V2](plan-pruebas-v2.md)

## Resultados de ejecución

| Verificación | Resultado y evidencia |
| --- | --- |
| Suite rápida de la rama de Eliana | **133 pruebas, cero fallos, errores u omisiones**, con Maven 3.9.11, Java 21 y Spring Boot 4.1.2. Surefire genera los reportes en `target/surefire-reports`. |
| Integración y regresión de la rama de Eliana | **122 pruebas, cero fallos, errores u omisiones** con PostgreSQL temporal 17.11. Incluye el recorrido principal de V1, `RecorridoPrincipalIT`. Maven `verify` terminó con `BUILD SUCCESS` y 255 pruebas en total. Failsafe genera el resumen en `target/failsafe-reports/failsafe-summary.xml`. |
| Interfaz de gamificación V2 | Pendiente de ejecución de los criterios GAM-03 a GAM-07. La revisión del código indica qué partes del alcance siguen sin estar disponibles. |
| Foro y respuesta de IA | El foro no estaba disponible en la revisión de Eliana. La verificación del módulo implementado en la rama de Ariel se registra abajo. |
| Resto de la V2 | Pendiente de recibir evidencias de los responsables y verificar la revisión integrada. |

## Hallazgos en la rama de Eliana

| ID | Casos | Hallazgo de revisión estática | Criterio para verificar el cierre |
| --- | --- | --- | --- |
| GAM-V2-01 | GAM-03 y GAM-04 | La migración vigente define `UNIQUE (huerto_id, plantilla_id)`. El modelo incluye un tipo de recurrencia y un estado de enfriamiento, pero la restricción sigue impidiendo una segunda instancia de la misma plantilla para el mismo huerto. | Verificar la migración por periodo, las tres cadencias y la atribución según la fecha de la actividad, con recompensa única. |
| GAM-V2-02 | GAM-05 y GAM-06 | En la revisión evaluada no se localizaron cálculo de racha de riego, su bono ni sus pruebas específicas. | Probar racha, corte, fecha de actividad, mejor racha y bono de 15 puntos una sola vez. |
| GAM-V2-03 | GAM-07 | En la revisión evaluada no se localizaron persistencia, evaluación ni presentación de las cinco insignias del requisito RF-GAM-11. | Probar cada hito, visibilidad de obtenidas y pendientes, aviso al obtener y ausencia de duplicados. |

Evidencia de GAM-V2-01 en la revisión evaluada: [migración de misiones por huerto](../src/main/resources/db/migration/V2026111101__misiones_por_huerto.sql), [EstadoMision](../src/main/java/ec/edu/epn/huertos/misiones/dominio/EstadoMision.java) y [RecurrenciaMision](../src/main/java/ec/edu/epn/huertos/misiones/dominio/RecurrenciaMision.java). Los cambios de huerto y bodega en 3D de la rama son un frente distinto de los casos GAM-03 a GAM-07.

## Limpieza del repositorio

Se revisaron localmente las entradas y los datos comprimidos del volcado PostgreSQL. Se confirmaron patrones de correo electrónico y hashes bcrypt. Se retiraron del seguimiento los 158 archivos de `bin/` y `tmp/huertos-antes-catalogo.dump` en la rama de trabajo y se añadieron al archivo de exclusión. Las copias de trabajo se conservaron. El volcado sigue accesible en commits previos. La eventual remediación del historial y de credenciales requiere coordinación con el propietario del repositorio.

## Implementación del foro en la rama de Ariel

La publicación mínima de temas permite probar respuestas humanas, búsqueda, reportes, moderación y cupo sin un proveedor externo. La migración, las pantallas y los servicios forman parte de la rama de Ariel. [Contrato de integración con Dylan](integracion-foro-v2.md).

La verificación automatizada usa `ForoIT` sobre PostgreSQL real y MockMvc. Cubre lectura pública, búsqueda en título y cuerpo, paginación, validación y orden de respuestas, permisos y CSRF, reportes, visibilidad del hilo y de sus respuestas, persistencia del historial, revocación del rol de revisor y el límite de cinco temas por cuenta y día, incluso con publicaciones simultáneas.

El 15 de diciembre se verificó el commit `ac6a797` en una copia limpia, con Java 21 y PostgreSQL temporal 17.11. **Pasaron 8 pruebas del foro, 1 recorrido principal de V1 y 11 verificaciones de arquitectura y organización**, sin fallos, errores ni omisiones.

## Registro para las siguientes ejecuciones

| ID de caso | Fecha y ejecutor | SHA y entorno | Resultado observado | Estado | Evidencia o defecto |
| --- | --- | --- | --- | --- | --- |
| GAM-03 a GAM-07 | | | | Bloqueado | GAM-V2-01 a GAM-V2-03 |
| FOR-01 a FOR-08 | 15/12/2026 | `ac6a797`, Java 21 y PostgreSQL 17.11 | Flujos principales verificados | Aprobado en el alcance automatizado | `ForoIT`, 8 casos |
| FOR-09 y FOR-10 | | | | Bloqueado | Generador de Dylan, tratamiento de datos y manejo del fallo |
| IA-01 a IA-15 | | | | Bloqueado | [Registro individual](pruebas-ia-foro-v2.md#registro-por-ejecución) |
| Resto de casos V2 | | | | Pendiente de consolidación | |
