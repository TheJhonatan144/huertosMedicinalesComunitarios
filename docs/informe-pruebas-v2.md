# Informe parcial de pruebas de Allpana V2

- **Coordinación:** Ariel Baldeón
- **Corte:** 16 de diciembre de 2026, hora de Bogotá
- **Base de integración:** `origin/Develop` en `85fc8f1`
- **Ramas comparadas:** `Ariel_Baldeon`, `Abraham-Minda` en `7449572`, `pinargote-eliana` en `3d234a5` y `Dylan_Casa` en `13dc38f`
- **Plan y registro de casos:** [Plan de pruebas de Allpana V2](plan-pruebas-v2.md)

## Resultados históricos

| Verificación | Resultado y evidencia |
| --- | --- |
| Eliana en `ea2c187`, 14 de diciembre | Pasaron 133 pruebas rápidas y 122 de integración, incluido `RecorridoPrincipalIT`. La revisión aún no incluía las implementaciones completas de retos, racha e insignias. |
| Ariel en `ac6a797`, 15 de diciembre | Pasaron 8 pruebas del foro, el recorrido principal V1 y 11 verificaciones de arquitectura y organización. |

## Ejecución del 16 de diciembre

Se ejecutó Maven 3.9.11 con Java 21 y PostgreSQL temporal 17.11. Cada combinación se probó en una copia de sus fuentes y con una base de pruebas independiente. Los detalles se generan en `target/surefire-reports` y `target/failsafe-reports` dentro de cada copia.

| Revisión probada | Pruebas rápidas | Pruebas de integración | Resultado |
| --- | ---: | ---: | --- |
| Ariel sobre Develop, `74a2386` | 133 | 129 | **262 aprobadas**, sin fallos, errores u omisiones. Incluye 9 casos en `ForoIT` y el recorrido principal V1. |
| Ariel con Abraham `7449572`, árbol `1ae04c7` | 13 | 11 | **24 aprobadas** en la selección de rankings, páginas públicas, foro y recorrido V1. Incluye `RankingInternoIT`. |
| Ariel con Eliana `3d234a5`, árbol `3ca8195` | 149 | 144 | **293 aprobadas** en la suite de la combinación, incluidas 12 de `RetosRachaInsigniasIT`, 9 del foro y el recorrido V1. Flyway aplicó `2026121501` y `2026121502` en orden. La prueba adicional GAM-08 se ejecutó por separado y reprodujo el fallo descrito abajo. |

La primera ejecución paralela de ambas combinaciones agotó las conexiones del PostgreSQL temporal. Para Eliana se repitió la suite y para Abraham se ejecutó la selección de su módulo y las regresiones del foro y V1, con servidores de prueba independientes. La cifra registrada para cada combinación corresponde a su ejecución aplicable.

## Revisión de las ramas vigentes

| Rama | Resultado de la revisión |
| --- | --- |
| Abraham | La rama `7449572` implementa HU-050 y HU-051, que el plan original atribuye a Nelson. Calcula el puesto general antes de filtrar el ranking, deriva la comunidad del usuario autenticado y aporta la trazabilidad de ambos requisitos. Se combina limpiamente con Ariel sobre la base verificada. |
| Eliana | La rama `3d234a5` añade unicidad por huerto, plantilla y periodo, las tres cadencias, el cálculo de racha con bono y las cinco insignias. Los hallazgos anteriores por ausencia de implementación quedan superados por este cambio. La rama se combina limpiamente con Ariel tras asignar `2026121502` al foro. |
| Abraham y Eliana | La simulación de integración de las dos ramas con Ariel produce siete conflictos en recursos y vistas compartidos. Afectan a `juego.css`, `juego3d.js`, `fragmentos/base.html`, `fragmentos/huerto-virtual.html`, `gestor/bodega.html`, `gestor/panel.html` y `publico/ranking.html`. La regresión de las tres ramas juntas queda pendiente de resolverlos. |
| Dylan | La referencia `13dc38f` y la base `85fc8f1` carecen del generador de IA del foro. Se mantienen bloqueados FOR-09, FOR-10 y los 15 casos de contenido hasta que exista una instancia de prueba con esa implementación. |

## Hallazgo reproducido en Eliana

**GAM-V2-04 · GAM-08 · Fallido.** Con cinco días consecutivos de riego aprobados, se registran dos riegos para los dos días siguientes. Cada revisión aprueba una evidencia distinta en una transacción. Una barrera espera a que ambas revisiones terminen antes de confirmar cualquiera de las transacciones. Tras confirmarlas, el panel calcula una racha de siete, pero el bono de 15 puntos y la insignia «Semana constante» quedan ausentes. Las dos aprobaciones se confirman y la prueba falla solo en la comprobación del bono y la insignia.

El caso `RachaConcurrenteRevisionIT` se ejecutó el 16 de diciembre con PostgreSQL 17.11 y Java 21, sobre el árbol de prueba combinado de Ariel y Eliana. Cada evaluación lee sus propios cambios mientras la otra aprobación aún está sin confirmar. La restricción de unicidad evita duplicar el bono, pero ambas evaluaciones pueden concluir que todavía no corresponde. El criterio de cierre es que ese mismo escenario termine con exactamente un bono y una insignia.

## Limpieza del repositorio

En la revisión previa del volcado PostgreSQL se encontraron patrones de correo electrónico y hashes bcrypt. Esta rama retira del seguimiento los 158 archivos de `bin/` y `tmp/huertos-antes-catalogo.dump`. Develop volvió a incorporar el volcado, por lo que se excluyó de nuevo al integrar la base. Ambos elementos se excluyen de Git, el volcado se excluye también del contexto de Docker y la copia local se conserva. El volcado sigue accesible en commits previos. La eventual remediación del historial y de credenciales requiere coordinación con el propietario del repositorio.

## Implementación del foro en la rama de Ariel

La publicación mínima de temas permite probar respuestas humanas, búsqueda, reportes, moderación y cupo sin un proveedor externo. La migración, las pantallas y los servicios forman parte de la rama de Ariel. [Contrato de integración con Dylan](integracion-foro-v2.md).

La verificación automatizada usa `ForoIT` sobre PostgreSQL real y MockMvc. Cubre lectura pública, búsqueda en título y cuerpo, paginación, validación y orden de respuestas, permisos y CSRF, reportes, visibilidad del hilo y de sus respuestas, persistencia del historial, revocación del rol de revisor y el límite de cinco temas por cuenta y día, incluso con publicaciones simultáneas.

## Casos pendientes de la revisión integrada

| ID de caso | Fecha y ejecutor | SHA y entorno | Resultado observado | Estado | Evidencia o defecto |
| --- | --- | --- | --- | --- | --- |
| FOR-09 y FOR-10 | | | | Bloqueado | Generador de Dylan, tratamiento de datos y manejo del fallo |
| IA-01 a IA-15 | | | | Bloqueado | [Registro individual](pruebas-ia-foro-v2.md#registro-por-ejecución) |
| USA-01 | | | | Pendiente | Revisión transversal en navegadores, móvil y teclado |
| Resto de casos V2 | | | | Pendiente de consolidación | Evidencias de los demás responsables |
