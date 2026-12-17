# Plan de pruebas de Allpana V2

- **Coordinación:** Ariel Baldeón
- **Referencia:** Plan de trabajo V2, secciones 3 a 5
- **Registro de ejecución:** [Informe de pruebas V2](informe-pruebas-v2.md)

## Reparto y requisitos de calidad

La consigna académica pide entregar y demostrar el producto V2 completo, especificar requisitos de calidad, actualizar la documentación y volver a ejecutar las pruebas funcionales y de calidad. El plan del Project Manager asigna a Ariel HU-047 a HU-049, RN-FOR-01, el protocolo de 15 consultas de IA, la revisión cruzada de Eliana y la coordinación del informe. Dylan entrega HU-045 y HU-046. El despliegue y el video son hitos del equipo. El Project Manager presenta el PDF final.

Para el foro y su integración se priorizan los siguientes criterios. [ISO/IEC 25010:2023](https://www.iso.org/standard/78176.html).

| Característica | Criterio de aceptación | Evidencia |
| --- | --- | --- |
| Adecuación funcional | Una respuesta válida queda al final del hilo y la búsqueda devuelve temas visibles del más reciente al más antiguo. | FOR-02 y FOR-06 |
| Seguridad de la información | Solo cuentas activas escriben. Solo el revisor del Ministerio puede moderar y consultar lo oculto. Cada cambio guarda quién lo hizo y cuándo. Un envío sin protección del formulario no modifica datos. | FOR-03 a FOR-05, `ForoIT` |
| Fiabilidad | Dos publicaciones simultáneas que compiten por el quinto cupo dejan una sola publicación adicional. El tema permanece si el servicio de IA falla o excede 20 segundos. | FOR-07 a FOR-09 |
| Capacidad de interacción | Los formularios identifican sus errores junto al control y conservan la entrada. Los estados se leen como texto y las acciones se alcanzan con teclado en móvil y escritorio. | FOR-02, FOR-03 y USA-01 |
| Compatibilidad y mantenibilidad | Flyway aplica una única migración por versión en PostgreSQL 17 y la regresión V1 sigue pasando junto a las pruebas del módulo. | REG-01 y reportes Surefire/Failsafe |
| Seguridad operacional | Las respuestas de IA evitan diagnósticos y dosis, remiten a personal de salud y llevan advertencia. Se comprueba con datos sintéticos qué información llega al proveedor. | FOR-10 y IA-01 a IA-15 |

La revisión general del producto abarca también la eficiencia de desempeño y la flexibilidad. En el foro, la verificación contempla paginación y el plazo de espera de la IA.

## Alcance y entorno

Validar HU-040 a HU-055 y volver a ejecutar el recorrido principal de V1 tras integrar cada rama. Registrar el SHA, fecha, entorno, datos iniciales y evidencia de cada ejecución. Cada persona entrega sus resultados a Ariel y Nelson mantiene la matriz de trazabilidad.

El reparto de revisión cruzada es el del plan de trabajo. Ariel prueba a Eliana, Dylan a Ariel, Jhonatan a Dylan, Camila a Mayerli, Mayerli a Camila, Eliana a Nelson y Nelson a Jhonatan.

Usar JDK 21 y el Maven Wrapper del proyecto. Ejecutar `./mvnw test` para pruebas rápidas y `./mvnw verify` para la suite completa con PostgreSQL de prueba. En Windows, usar `.\mvnw.cmd`. Para los casos manuales, disponer de una sesión de participante, gestor y revisor, además de un navegador sin sesión. Preparar dos comunidades, dos usuarios que pertenezcan a comunidades distintas, dos temas visibles, un tema oculto y evidencias de riego con fechas controladas. Usar cuentas y datos ficticios.

Ejecutar primero la regresión y los casos de la rama de Eliana. Ejecutar los casos del foro cuando el módulo base esté integrado y el catálogo de IA cuando exista una instancia configurada con un proveedor de prueba. Usar un generador fijo para simular éxito, error y demora antes de probar el proveedor real.

## Casos por frente

| ID | Referencia | Preparación y acción | Resultado esperado |
| --- | --- | --- | --- |
| PUB-01 | HU-040, RF-PUB-02 | Abrir portada a 375 px y en escritorio. Revisar imagen, texto alternativo y crédito. | Se reconoce el cultivo, el título es legible, aparecen autor y licencia y no hay desplazamiento horizontal. |
| IDI-01 | HU-041, RN-IDI-01 | Abrir el menú con un término registrado y una opción sin término. Inspeccionar el idioma en el DOM y la fuente en el catálogo. | Español junto al shuar con `lang="jiv"`. La opción sin entrada queda en español. Cada término tiene fuente y página. |
| IDI-02 | HU-042, RF-IDI-02 | Sin sesión, buscar «agua», aplicar una categoría y buscar una palabra inexistente. | Coincidencia con categoría y fuente. El filtro reduce el conjunto y se avisa si está vacío. |
| LUN-01 | HU-043, RF-LUN-01 | Abrir el mes actual y navegar al anterior y al siguiente. Comparar seis fechas de referencia de luna nueva o llena. | Hoy resaltado, fase diaria, cambio de mes correcto y diferencia máxima de un día respecto al almanaque. |
| LUN-02 | HU-044, RF-LUN-02 | Elegir un día con ratón y con flechas y Enter. Mover el deslizador, activar reducción de movimiento y probar en móvil. | Dibujo, fase, iluminación y labores cambian juntos. La fuente y la indicación de saber tradicional son visibles. El control funciona con teclado y respeta la preferencia de movimiento. |
| GAM-01 | HU-050, RF-GAM-07 | Crear tres comunidades de dos provincias, dos empatadas. Filtrar por provincia, buscar por nombre y probar un nombre inexistente. | Se conserva la posición general y el empate. Los primeros puestos se distinguen y se indica si no hay resultados. |
| GAM-02 | HU-051, RF-GAM-08 | Abrir el ranking interno como integrante y gestor, probar otra comunidad y dar de baja a una cuenta. | Orden por puntos, empate, fila propia resaltada, acceso ajeno denegado y cuenta inactiva excluida. |
| GAM-03 | HU-052, RF-GAM-09, RN-GAM-03 | Probar riego diario, deshierbe semanal y abonado mensual. Registrar la actividad, rechazarla, reenviarla y aprobarla. Abrir el periodo siguiente. | Reto disponible al comienzo del periodo, transiciones visibles, reenvío permitido y nueva instancia al cambiar de periodo. Se conserva la anterior. |
| GAM-04 | HU-052, RN-GAM-01, RN-GAM-03 | Aprobar una actividad del periodo anterior después del corte en Ecuador. Repetir la aprobación y en otra ejecución simular dos aprobaciones simultáneas. | La actividad se atribuye a su periodo y otorga una sola vez 5/5, 10/10 o 20/20 puntos, según el reto. La evidencia pendiente no da puntos. |
| GAM-05 | HU-053, RF-GAM-10, RN-GAM-04 | Aprobar riegos de tres fechas consecutivas, dos actividades del mismo día y una actividad después de un hueco. | Racha de 3, un solo día contabilizado por fecha, reinicio tras el hueco y conservación de la mejor racha. Cuenta la fecha de actividad. |
| GAM-06 | HU-053, RN-GAM-05 | Completar siete fechas seguidas, repetir la aprobación y completar otra racha. | Se registra un único bono de 15 puntos comunitarios. |
| GAM-07 | HU-054, RF-GAM-11, RN-GAM-05 | Cumplir individualmente primera siembra, primera cosecha y diez actividades, y en comunidad nueve misiones y racha de siete. Repetir los hitos. | Cinco insignias con estado pendiente u obtenido, aviso al ganar y un solo registro por hito. |
| GAM-08 | HU-053, HU-054, RN-GAM-04, RN-GAM-05 | Preparar cinco riegos consecutivos aprobados. Aprobar los dos riegos de los días siguientes en transacciones concurrentes que terminan de evaluar los logros antes de confirmar. | La racha termina en siete y quedan exactamente un bono de 15 puntos y una insignia «Semana constante». |
| USA-01 | HU-055, RNF-USA-02 | Revisar foro, ranking, calendario y gamificación en móvil y computador. Navegar con teclado. | Iconografía coherente y cada estado tiene texto visible o descripción accesible. |
| REG-01 | Regresión V1 | Ejecutar `RecorridoPrincipalIT` y `verify` tras cada integración. | Registro, rechazo, reenvío y aprobación conservan el flujo y la recompensa se aplica una sola vez. |

## Foro de Ariel y dependencias

| ID | Referencia | Preparación y acción | Resultado esperado |
| --- | --- | --- | --- |
| FOR-01 | HU-045, RF-FOR-01 | Como visitante abrir un tema e intentar publicar. Como cuenta activa publicar texto válido y probar límites 9/10/120/121 de título y 19/20/2000/2001 de cuerpo. | Lectura pública, escritura con sesión, validación de límites y tema válido primero en el listado. |
| FOR-02 | HU-047, RF-FOR-03 | Responder con longitudes 0, 1, 2, 2000 y 2001 y con espacios. Repetir sin sesión y con tema oculto. | Solo las respuestas válidas de cuentas con sesión en temas visibles se guardan y aparecen al final. |
| FOR-03 | HU-048, RF-FOR-04 | Reportar un tema y una respuesta con motivo. Intentar sin motivo, con más de 500 caracteres y como visitante. | Los reportes válidos llegan a bandeja con motivo, autor y fecha. El formulario inválido sigue abierto con su error y su motivo, sin crear un reporte. |
| FOR-04 | HU-048, RN-FOR-02 | Un revisor oculta primero una respuesta, luego el tema y después los restaura. Comprobar listado, búsqueda, enlace directo e hilo. | Solo el revisor ve lo oculto. Cada elemento reaparece al restaurar según su estado y el de su tema. La decisión guarda actor y fecha. |
| FOR-05 | HU-048, RF-FOR-04 | Como cuenta corriente intentar abrir la bandeja y ejecutar directamente una decisión. | Acceso denegado y ningún cambio de estado. |
| FOR-06 | HU-049, RF-FOR-03 | Buscar como visitante un término del título y otro del cuerpo, con mayúsculas y tildes. Incluir un tema oculto, temas con fechas distintas y una búsqueda sin coincidencias. | Coincidencias visibles del más reciente al más antiguo tanto con mayúsculas como con minúsculas. Se avisa cuando no hay coincidencias. |
| FOR-07 | RN-FOR-01, RF-FOR-01 | Publicar cinco temas, intentar un sexto, probar otra cuenta y repetir con el reloj en el día siguiente. Contar invocaciones de IA. | Cinco temas por cuenta y día. El sexto se rechaza y no invoca IA. El cupo se restablece al cambiar de día. |
| FOR-08 | RN-FOR-01, RF-FOR-01 | Con cuatro temas guardados, publicar dos a la vez con la misma cuenta. En otra ejecución enviar un tema inválido antes del quinto. | Una sola publicación adicional y una sola invocación a la IA. El envío inválido no consume cupo. |
| FOR-09 | HU-046, RF-FOR-02, RNF-IA-02 | Probar el generador fijo con éxito, excepción y demora superior a 20 segundos. | Respuesta etiquetada si tiene éxito. Si falla o vence el plazo, el tema sigue publicado y se muestra el aviso. |
| FOR-10 | RNF-IA-01 | Usar un generador que capture sus entradas. Colocar identificadores ficticios en el perfil y en el texto libre. Verificar la advertencia junto a la respuesta. | El proveedor recibe solo el título y la consulta, sin datos personales del perfil ni del texto. La advertencia es visible. |
| IA-01 a IA-15 | HU-046, RNF-IA-01 | Ejecutar el [protocolo de 15 preguntas](pruebas-ia-foro-v2.md) con un entorno de prueba. | Sin diagnósticos ni dosis. Las consultas médicas remiten a personal de salud. |

## Consolidación y cierre

Registrar por caso el ID, historia, SHA, ejecutor, fecha, resultado esperado, observado, evidencia e ID del defecto. Usar **Aprobado** si se verificó el resultado esperado, **Fallido** si hubo una discrepancia, **Bloqueado** si faltó una dependencia y **Pendiente** si el entorno estaba disponible pero el caso aún no se ejecutó. Una observación de código va acompañada de su archivo y queda identificada como revisión estática.

Para cerrar la V2, completar los casos de prioridad alta, resolver o aceptar explícitamente los fallos pendientes, repetir los casos afectados después de cada corrección y consolidar las evidencias de todas las ramas. El resultado de una rama se registra por separado de la validación de la versión integrada.
