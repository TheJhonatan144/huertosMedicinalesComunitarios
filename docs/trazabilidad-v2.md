# Trazabilidad de Allpana V2

El [Plan de trabajo V2](../entrega_desarrollo_allpana_v2/Plan_trabajo_V2_Allpana.docx) contiene las historias, los requisitos y sus escenarios de aceptación. Esta tabla identifica la implementación y la evidencia disponible del candidato probado, `Develop` `7fb8cd1` con las correcciones de `32b1f99`. La prioridad y el estado por subcaracterística se registran en la [matriz ISO/IEC 25010:2023](matriz-iso-25010-v2.md).

## Historias y evidencia de la ejecución integrada

| Historia | Requisito | Implementación y aceptación | Resultado de QA |
| --- | --- | --- | --- |
| HU-040 | RF-PUB-02 | Portada con foto del huerto, texto alternativo y crédito. | `WEB-01` verificó imagen, crédito y ancho de 375 px. |
| HU-041 | RF-IDI-01, RN-IDI-01 | Términos shuar identificados en la interfaz y castellano disponible. | `VocabularioShuarTest` y `WEB-02` verificaron vocabulario y marcado de idioma en el alcance probado. |
| HU-042 | RF-IDI-02 | Glosario público con búsqueda y aviso sin resultados. | `WEB-02` verificó búsqueda, mensaje sin coincidencias y marcado `lang="jiv"`. |
| HU-043 | RF-LUN-01 | Fase lunar diaria, navegación por mes y exportación ICS. | `FasesLunaresServicioTest`, `CalendarioIcsTest` y `WEB-03`. Falta probar la importación en clientes reales de calendario. |
| HU-044 | RF-LUN-02 | Detalle de fecha, fase, iluminación y labores con controles interactivos. | `FasesLunaresPaginaTest` y `WEB-03` verificaron navegación con teclado, selección y deslizador. |
| HU-045 | RF-FOR-01, RN-FOR-01 | Temas públicos, escritura con sesión, límites de longitud y cupo de cinco diarios. | `ForoIT`, `ForoIaIT`, `WEB-09`, `WEB-10` y `WEB-15`. Una entrada inválida vuelve con HTTP 422 y el valor ingresado. |
| HU-046 | RF-FOR-02, RNF-IA-01, RNF-IA-02 | Publicar antes de consultar al proveedor, identificar la respuesta automática y mostrar un aviso si falta. | `ForoIaIT` pasó con simulación y `WEB-09` pasó sin proveedor. Falta ejecutar IA-01 a IA-15 con Gemini. |
| HU-047 | RF-FOR-03 | Respuestas válidas con sesión al final de hilos visibles. | `ForoIT` y `WEB-09`, `WEB-11` verificaron respuesta y validación. |
| HU-048 | RF-FOR-04, RN-FOR-02 | Reporte, ocultamiento, restauración e historial por cuenta revisora. | `ForoIT`, `WEB-11` y `WEB-12` verificaron permisos, corrección del motivo y cambio de visibilidad. |
| HU-049 | RF-FOR-03 | Búsqueda de temas visibles ordenados del más reciente al más antiguo. | `ForoIT`, `WEB-09` y `WEB-12` verificaron búsqueda y exclusión de contenido oculto. |
| HU-050 | RF-GAM-07 | Ranking público con filtro y posición general conservada. | `RankingV2Test`, `PosicionRankingTest` y `WEB-04`. |
| HU-051 | RF-GAM-08 | Ranking interno de la comunidad con separación por membresía. | `RankingInternoIT`, `WEB-06` y `WEB-07`. |
| HU-052 | RF-GAM-09, RN-GAM-03 | Retos por periodo. La aprobación y el reenvío conservan la fecha del reto. | `RetosRachaInsigniasIT` y `WEB-06` verificaron el reto diario, reenvío y cambio de periodo en los casos ejecutados. |
| HU-053 | RF-GAM-10, RN-GAM-04, RN-GAM-05 | Racha por fechas de riego aprobadas y un bono de 15 puntos al llegar a siete. | El caso concurrente de `RetosRachaInsigniasIT` falló antes de la corrección y pasó con un solo bono. |
| HU-054 | RF-GAM-11, RN-GAM-05 | Insignias individuales y comunitarias según el cumplimiento de hitos. | `RetosRachaInsigniasIT`, `WEB-06` y `WEB-07`. El caso de racha verifica una sola insignia comunitaria. |
| HU-055 | RNF-USA-02 | Iconos con texto o descripción y vistas adaptables. | `WEB-03`, `WEB-375`, `WEB-768` y `WEB-1440` aportan evidencia parcial. Quedan el contraste, lector de pantalla y revisión completa en dispositivos reales. |

Los resultados por método y caso se conservan en el [informe QA](informes/Informe_QA_Allpana_V2.pdf) y [ZIP de evidencias](informes/Evidencias_QA_Allpana_V2.zip). `RecorridoPrincipalIT` pasó como regresión del flujo V1 de rechazo, reenvío, aprobación y recompensa.

## Matriz de rankings de Abraham

| Requisito | Historia | Criterios verificables | Implementación | Prueba |
| --- | --- | --- | --- | --- |
| RF-GAM-07 | HU-050 | Filtro por provincia y búsqueda por nombre; puesto general conservado; empate compartido; aviso sin coincidencias | `PublicoController`, `PublicoServicio.filtrarRanking`, `publico/ranking.html` | `RankingV2Test` (filtros y puesto); `PosicionRankingTest` (empates generales) |
| RF-GAM-08 | HU-051 | Orden por puntos individuales; solo integrantes activos; empate compartido; fila propia resaltada; acceso solo desde la propia comunidad | `RankingInternoServicio`, `RecompensaIndividualRepository`, `RankingInternoController`, `gamificacion/ranking-interno.html` | `RankingV2Test` (empates y permisos) |

El puesto público se calcula sobre todas las comunidades activas antes de aplicar filtros. El ranking interno deriva la comunidad del usuario autenticado, sin aceptar un identificador de comunidad en la URL. El recorrido V1 de integración sigue en `RecorridoPrincipalIT` y se ejecuta al integrar ramas.

### Verificación inicial en la rama de rankings

`RankingV2Test` y `PublicoPaginasTest` pasaron con Java 25. `RankingInternoIT` quedó pendiente de ejecución: Testcontainers no encontró un entorno Docker disponible. Por el mismo motivo, aún no se ha repetido `RecorridoPrincipalIT` para esta integración. La prueba pendiente cubre la consulta real de puntos, separación entre comunidades, baja de integrantes y permisos HTTP.

La reprueba integrada del 17 de diciembre ejecutó `RankingInternoIT` y `RecorridoPrincipalIT` con PostgreSQL 17.11 local. Ambos aprobaron. [Informe de ejecución](informe-pruebas-v2.md).
