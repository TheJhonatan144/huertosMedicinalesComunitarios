# Trazabilidad V2 — rankings (Abraham)

| Requisito | Historia | Criterios verificables | Implementación | Prueba |
| --- | --- | --- | --- | --- |
| RF-GAM-07 | HU-050 | Filtro por provincia y búsqueda por nombre; puesto general conservado; empate compartido; aviso sin coincidencias | `PublicoController`, `PublicoServicio.filtrarRanking`, `publico/ranking.html` | `RankingV2Test` (filtros y puesto); `PosicionRankingTest` (empates generales) |
| RF-GAM-08 | HU-051 | Orden por puntos individuales; solo integrantes activos; empate compartido; fila propia resaltada; acceso solo desde la propia comunidad | `RankingInternoServicio`, `RecompensaIndividualRepository`, `RankingInternoController`, `gamificacion/ranking-interno.html` | `RankingV2Test` (empates y permisos) |

El puesto público se calcula sobre todas las comunidades activas antes de aplicar filtros. El ranking interno deriva la comunidad del usuario autenticado, sin aceptar un identificador de comunidad en la URL. El recorrido V1 de integración sigue en `RecorridoPrincipalIT` y se ejecuta al integrar ramas.

## Verificación local

`RankingV2Test` y `PublicoPaginasTest` pasaron con Java 25. `RankingInternoIT` quedó pendiente de ejecución: Testcontainers no encontró un entorno Docker disponible. Por el mismo motivo, aún no se ha repetido `RecorridoPrincipalIT` para esta integración. La prueba pendiente cubre la consulta real de puntos, separación entre comunidades, baja de integrantes y permisos HTTP.
