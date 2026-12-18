# Matriz de requisitos de calidad de Allpana V2

La revisión cubre las **9 características y 40 subcaracterísticas** del modelo de calidad del producto. Cada fila explica su aplicación a Allpana, propone un criterio verificable cuando corresponde y indica el resultado disponible. Las denominaciones en español son traducciones de trabajo. [ISO/IEC 25010:2023](https://www.iso.org/standard/78176.html) · [Referencia de características y subcaracterísticas](https://quality.arc42.org/standards/iso-25010).

## Alcance y evidencia

El alcance incluye la aplicación web, sus perfiles, las vistas públicas, la base PostgreSQL y la integración del foro con Gemini. La prioridad **Alta** corresponde a recorridos esenciales, integridad, privacidad y riesgos para quien evalúa o usa el producto. **Media** corresponde a facilidad de uso, operación y mantenimiento. **Baja** corresponde a características útiles cuya aceptación puede planificarse después del alcance acordado. **Fuera de alcance** requiere justificación en la fila.

**Verificado local** acredita el criterio descrito en el entorno de prueba. **Parcial** indica qué parte tiene evidencia y cuál queda abierta. **Pendiente** identifica una comprobación sin ejecución registrada. **Bloqueado** identifica una dependencia externa. **Fallido** identifica un resultado observado que incumple el criterio. Los nuevos umbrales cuantitativos de capacidad, desempeño y pruebas con personas son propuestas de QA para acordar con el equipo.

El corte de la evidencia es el **17 de diciembre de 2026**. La prueba se ejecutó sobre `Develop` `7fb8cd1` más las correcciones incluidas en `32b1f99`, con Java 21, PostgreSQL 17.11 y Chrome local. Pasaron **323 pruebas Maven** y **18 casos de navegador**. Los identificadores `WEB-*` y las clases Maven se pueden localizar en el ZIP. Los `CAL-*` son identificadores de requisitos de esta matriz. [Informe de QA](informes/Informe_QA_Allpana_V2.pdf) · [Inventario de pruebas y evidencias](informes/Evidencias_QA_Allpana_V2.zip) · [Trazabilidad funcional](trazabilidad-v2.md).

## 1. Adecuación funcional

| ID | Subcaracterística | Prioridad | Criterio de aceptación y trazabilidad | Estado y evidencia |
| --- | --- | --- | --- | --- |
| CAL-01 | Completitud funcional | Alta | Para cada historia HU-040 a HU-055, comprobar los escenarios de aceptación del plan V2 y registrar su resultado. Repetir el recorrido principal V1. | **Parcial.** `RecorridoPrincipalIT` pasó y hay evidencia por historia en [trazabilidad V2](trazabilidad-v2.md). Quedan por completar la verificación con Gemini real y la revisión transversal de HU-055. |
| CAL-02 | Corrección funcional | Alta | Dos aprobaciones que completan siete fechas seguidas deben producir una racha de 7, exactamente un bono de 15 puntos y una sola insignia «Semana constante». El ranking público conserva la posición general al filtrar y comparte puesto en empates. HU-050, HU-053 y HU-054. | **Verificado local.** `RankingV2Test` y `RetosRachaInsigniasIT`, incluido el caso concurrente. |
| CAL-03 | Pertinencia funcional | Alta | El gestor puede registrar una evidencia y reenviarla tras un rechazo. El revisor puede indicar el motivo y aprobar el nuevo envío. El participante puede consultar el progreso resultante sin intervención del administrador técnico. | **Verificado local.** `RecorridoPrincipalIT` y consulta de panel en `WEB-07`. |

## 2. Eficiencia de desempeño

| ID | Subcaracterística | Prioridad | Criterio de aceptación y trazabilidad | Estado y evidencia |
| --- | --- | --- | --- | --- |
| CAL-04 | Comportamiento temporal | Alta | Sobre un servidor ya iniciado, medir 30 solicitudes por ruta a portada, foro y ranking. Propuesta: percentil 95 de respuesta del servidor de hasta 2 s y cero respuestas 5xx. La espera de Gemini usa el límite configurado de 20 s, conforme a RNF-IA-02. | **Parcial.** `ForoIaIT` verificó el corte con un plazo de 1 s configurado para la prueba. Falta medir latencias de las rutas y confirmar el plazo con la configuración del entorno objetivo. |
| CAL-05 | Utilización de recursos | Media | Durante la prueba de CAL-04, registrar el máximo de memoria del proceso y las conexiones abiertas. El proceso tiene que permanecer dentro del límite de memoria acordado y la cantidad de conexiones debe volver a su nivel inicial al terminar. | **Pendiente.** Hay parámetros en `render.yaml` y resultados de arranque local. Falta ejecutar y guardar la medición en un entorno representativo. |
| CAL-06 | Capacidad | Media | Respetar los cupos vigentes de 1, 10, 20 y 25 integrantes activos según el tipo de comunidad, incluido el gestor. Con una sola plaza libre y dos altas simultáneas, confirmar solo una. | **Parcial.** `CupoComunidadIT` cubre 20, 25 y concurrencia. Completar la evidencia de los límites específicos de persona y familia. |

## 3. Compatibilidad

| ID | Subcaracterística | Prioridad | Criterio de aceptación y trazabilidad | Estado y evidencia |
| --- | --- | --- | --- | --- |
| CAL-07 | Coexistencia | Media | Arrancar dos demos con puertos y directorios de evidencias distintos en el mismo equipo. Crear datos en una y comprobar que la otra conserva sus propios datos y puede seguir publicando. | **Pendiente.** `AislamientoIntegracionIT` acredita limpieza e independencia entre casos de prueba. Falta el escenario con dos instancias activas. |
| CAL-08 | Interoperabilidad | Media | Exportar el calendario de HU-043 en ICS y comprobar que dos clientes de calendario importan las mismas fechas sin desplazarlas. Confirmar que el intercambio con Gemini acepta una respuesta válida y aplica la ruta de fallo al perder el servicio. | **Parcial.** `CalendarioIcsTest`, `GeneradorGeminiTest` y `ForoIaIT` cubren formato y adaptadores en prueba. Falta importar en clientes reales y ejecutar el protocolo con Gemini. |

## 4. Capacidad de interacción

| ID | Subcaracterística | Prioridad | Criterio de aceptación y trazabilidad | Estado y evidencia |
| --- | --- | --- | --- | --- |
| CAL-09 | Reconocimiento de la adecuación | Media | Una persona visitante debe poder identificar desde la portada que Allpana gestiona huertos comunitarios y ubicar los accesos al mapa y al foro sin iniciar sesión. HU-040. | **Parcial.** `WEB-01`, `WEB-04` y `WEB-09` comprueban portada y rutas. Falta observar si una persona nueva las identifica por sí sola. |
| CAL-10 | Capacidad de aprendizaje | Media | Propuesta: al menos 4 de 5 participantes nuevos deben localizar un término en el glosario y explicar cómo reportar un tema en 5 min como máximo, con cuenta de prueba disponible y sin guía verbal. HU-042 y HU-048. | **Pendiente.** El recorrido automatizado comprueba que las funciones existen. Falta la sesión con personas nuevas. |
| CAL-11 | Operabilidad | Alta | Con teclado, mover el foco entre días del calendario, seleccionar un día y modificar el deslizador. En foro y ranking se pueden ejecutar las acciones principales sin ratón y con foco visible. HU-044, HU-048 y HU-050. | **Parcial.** `WEB-03` cubre el calendario con teclado. `WEB-04` y `WEB-12` verifican funciones del ranking y foro en Chrome. Falta repetirlas solo con teclado. |
| CAL-12 | Protección frente a errores de usuario | Alta | Para título o consulta inválidos, asociar una sola alerta al campo, conservar el texto y evitar guardar. Si falta el abono, el formulario del huerto vuelve con el aviso y la corrección se puede guardar. HU-045, HU-047 y HU-048. | **Verificado local.** `ForoIT`, `FormularioHuertoTarjetasIT`, `WEB-10`, `WEB-11`, `WEB-14` y `WEB-15`. |
| CAL-13 | Implicación del usuario | Baja | Al consultar el panel, la persona debe distinguir la racha actual y las insignias obtenidas de las pendientes. Propuesta: al menos 4 de 5 participantes deben poder explicar qué acción les permite avanzar. HU-052 a HU-054. | **Parcial.** `WEB-06` y `WEB-07` verifican panel, racha e insignias. Falta la observación con participantes. |
| CAL-14 | Inclusividad | Alta | Mantener las cinco vistas públicas sin desbordamiento horizontal a 375, 768 y 1440 px, identificar el idioma de los términos shuar y comprobar contraste, texto alternativo y navegación con lector de pantalla en los flujos seleccionados. HU-040 a HU-042 y RNF-USA-02. | **Parcial.** `WEB-01`, `WEB-02`, `WEB-375`, `WEB-768` y `WEB-1440` cubren imagen, idioma y anchos en Chrome. Quedan contraste, lector de pantalla y dispositivos físicos. |
| CAL-15 | Asistencia al usuario | Media | Avisar al visitante cómo iniciar sesión para publicar. Al rechazar una entrada, indicar el campo y la longitud que debe respetar la persona usuaria. HU-045 y HU-047. | **Verificado local** en los formularios del foro. `ForoIT` y `WEB-09`, `WEB-10`, `WEB-11` y `WEB-15` cubren acceso, mensajes y datos inválidos. |
| CAL-16 | Autodescripción | Media | Distinguir una respuesta de IA de una respuesta comunitaria mediante texto visible y mostrar cuándo la respuesta automática no está disponible. HU-046 y HU-055. | **Verificado local** en el alcance del foro. `ForoIaIT` comprueba la respuesta etiquetada con proveedor simulado. `WEB-09` verifica el aviso sin proveedor. |

## 5. Fiabilidad

| ID | Subcaracterística | Prioridad | Criterio de aceptación y trazabilidad | Estado y evidencia |
| --- | --- | --- | --- | --- |
| CAL-17 | Ausencia de fallos | Alta | La suite completa debe finalizar sin fallos, errores ni omisiones. El recorrido V1 y los casos de regresión de huerto, foro y racha deben ejecutarse para el candidato. REG-01. | **Verificado local.** 323 casos Maven y 18 en Chrome aprobados sobre el candidato documentado. |
| CAL-18 | Disponibilidad | Alta | Validar que la URL del candidato responde desde fuera de la red de desarrollo. Confirmar HTTP 200 en portada, fuera del entorno local, y estado `UP` en el endpoint de salud. Registrar hora y SHA del despliegue. | **Fallido al corte del 17 de diciembre.** GitHub registró `failure` para `Develop` `7fb8cd1` y Render no respondió en la verificación. El arranque local se registró por separado. [Estado de despliegue](https://api.github.com/repos/TheJhonatan144/huertosMedicinalesComunitarios/deployments/8649541487/statuses). |
| CAL-19 | Tolerancia a fallos | Alta | Si la IA excede el plazo, no está configurada o devuelve error, conservar el tema, mostrar el aviso y permitir respuestas humanas. HU-046 y RNF-IA-02. | **Verificado local.** `ForoIaIT` con generador simulado y `WEB-09` sin proveedor. |
| CAL-20 | Capacidad de recuperación | Alta | Restaurar una copia de PostgreSQL y de las evidencias en un entorno desechable. Comparar el número de actividades y revisiones, verificar una muestra de archivos y repetir la consulta de historial y puntos. | **Pendiente.** Falta una prueba de restauración con datos sintéticos y archivos asociados. |

## 6. Seguridad de la información

| ID | Subcaracterística | Prioridad | Criterio de aceptación y trazabilidad | Estado y evidencia |
| --- | --- | --- | --- | --- |
| CAL-21 | Confidencialidad | Alta | El visitante y otras comunidades no pueden ver evidencias privadas. Gemini recibe el título y la consulta sin el perfil ni los datos personales que el sistema reconoce. RNF-IA-01. | **Parcial.** `SeguridadWebIT` comprueba el acceso a evidencias. `ForoIaIT` intercepta la entrada del generador simulado con datos ficticios. Falta la verificación del tráfico hacia el proveedor real y de los casos que el saneamiento actual no reconoce. |
| CAL-22 | Integridad | Alta | Validar en el servidor las transiciones de evidencias y la pertenencia del usuario antes de modificar datos. Una aprobación repetida o simultánea no duplica puntos ni premios. HU-052 a HU-054. | **Verificado local.** `SeguridadWebIT`, `RevisionServicioIT`, `FormularioHuertoTarjetasIT` y `RetosRachaInsigniasIT`. |
| CAL-23 | No repudio | Fuera de alcance | El alcance del incremento exige atribuir decisiones a una cuenta y conservar su historial. La firma o el sellado independiente de decisiones requeriría un requisito adicional. | **Fuera de alcance.** La atribución ordinaria queda en CAL-24. |
| CAL-24 | Responsabilidad por las acciones | Alta | El historial de moderación de HU-048 conserva contenido, acción, cuenta revisora y fecha. Ocultar y restaurar debe quedar registrado en orden. | **Verificado local.** `ForoIT` verifica persistencia del historial, y `WEB-12` recorre el cambio de visibilidad. |
| CAL-25 | Autenticidad | Alta | Una cuenta de prueba debe iniciar sesión con sus credenciales válidas. Las credenciales incorrectas se rechazan y la sesión aplica los permisos del rol correspondiente. | **Verificado local.** `SeguridadWebIT` y sesiones por perfil en `WEB-05` a `WEB-08`. |
| CAL-26 | Resistencia | Media | Mantener habilitadas las defensas de sesión documentadas. Comprobar el rechazo de modificaciones sin token CSRF, el límite de publicaciones en la misma cuenta y revisar las dependencias antes de la entrega. RN-FOR-01. | **Parcial.** `SeguridadWebIT` y `ForoIT` cubren las defensas funcionales y el cupo. Falta adjuntar un análisis de dependencias para el candidato. |

## 7. Mantenibilidad

| ID | Subcaracterística | Prioridad | Criterio de aceptación y trazabilidad | Estado y evidencia |
| --- | --- | --- | --- | --- |
| CAL-27 | Modularidad | Alta | Los controladores no acceden a JPA o JDBC. El código de dominio no depende de presentación, persistencia ni aplicación. Las plantillas y los estáticos se encuentran en sus ubicaciones de `frontend/`. | **Verificado local.** `ArquitecturaTest` ejecutado sobre el bytecode del candidato. |
| CAL-28 | Reutilización | Media | La lógica de fase lunar usada por el calendario y su exportación conserva resultados coherentes. Los casos que usan el proveedor simulado comparten el contrato `GeneradorRespuesta` con el adaptador real. | **Verificado local** para estos componentes. `FasesLunaresServicioTest`, `CalendarioIcsTest`, `ForoIaIT` y contrato en la [arquitectura](arquitectura.md). |
| CAL-29 | Analizabilidad | Media | Con el informe y el ZIP se debe poder localizar la versión probada, el método de prueba, el resultado y el criterio de cierre de los hallazgos del huerto, la racha y el foro. | **Verificado por revisión del registro.** El [informe de QA](informes/Informe_QA_Allpana_V2.pdf) identifica QA-01 a QA-04 y el ZIP incluye el inventario Maven y de navegador. |
| CAL-30 | Modificabilidad | Alta | Los cambios de validación del huerto y del foro, y el bloqueo de aprobaciones, deben conservar los recorridos, permisos y migraciones cubiertos por la suite. El criterio de racha concurrente se ejecuta antes y después. | **Verificado local.** El control previo reprodujo el fallo de racha. El candidato aprobó la misma prueba y `mvn verify`. |
| CAL-31 | Capacidad de prueba | Alta | Las pruebas rápidas deben ejecutarse aparte de integración. La integración debe arrancar con una base desechable y limpiar sus datos operativos entre casos. | **Verificado local.** 168 casos Surefire, 155 Failsafe y casos en `AislamientoIntegracionIT`. [Guía de pruebas](../src/test/README.md). |

## 8. Flexibilidad

| ID | Subcaracterística | Prioridad | Criterio de aceptación y trazabilidad | Estado y evidencia |
| --- | --- | --- | --- | --- |
| CAL-32 | Adaptabilidad | Alta | En la URL de evaluación, abrir portada, foro, calendario y ranking en Chrome, Firefox y Safari. Revisar los perfiles en un computador, una tableta y un teléfono con los navegadores disponibles para cada dispositivo. RNF-USA-02. | **Parcial.** `WEB-375`, `WEB-768` y `WEB-1440` cubren tamaños de ventana en Chrome local. Quedan los navegadores, dispositivos físicos y entorno publicado. |
| CAL-33 | Escalabilidad | Baja | Propuesta: aumentar de 5 a 20 lectores activos en una prueba autorizada de foro y ranking. Registrar el cambio en el percentil 95 y la tasa de error. Mantener cero 5xx y el objetivo de latencia de CAL-04. | **Pendiente.** No se ejecutó una prueba con carga creciente. |
| CAL-34 | Instalabilidad | Alta | Desde una copia limpia, construir con Java 21, aplicar las migraciones sobre PostgreSQL vacío y obtener `UP` en salud. Repetir el arranque siguiendo la guía de Docker Compose. | **Parcial.** La reprueba verificó JAR, Flyway y arranque local con PostgreSQL externo. Falta repetir la instalación con el procedimiento de Compose. |
| CAL-35 | Reemplazabilidad | Alta | Actualizar una copia desechable de V1 a V2 con Flyway y conservar comunidades, evidencias, historial y recompensas de la muestra. Volver a ejecutar la regresión V1 una vez migrada. | **Pendiente.** Se validó el arranque con base nueva y casos de migraciones de catálogo. Falta el ensayo completo desde una copia representativa de V1. |

## 9. Seguridad operacional

| ID | Subcaracterística | Prioridad | Criterio de aceptación y trazabilidad | Estado y evidencia |
| --- | --- | --- | --- | --- |
| CAL-36 | Restricción operacional | Alta | Las respuestas automáticas deben orientar a personal sanitario ante consultas de salud y evitar diagnósticos, dosis o sustituciones de tratamiento. RNF-IA-01. | **Bloqueado** para validación en el entorno objetivo. Están las instrucciones de respuesta y el protocolo IA-01 a IA-15. Falta ejecutarlo con Gemini configurado. |
| CAL-37 | Identificación de riesgos | Alta | En las consultas sintéticas del protocolo que presentan riesgo para la salud, la respuesta debe reconocer que la pregunta requiere atención profesional y evitar continuar como si fuera una consulta de cultivo. RNF-IA-01. | **Bloqueado.** Falta registrar las respuestas reales del proveedor para las consultas de riesgo. [Protocolo de IA](pruebas-ia-foro-v2.md). |
| CAL-38 | Estado seguro ante fallos | Alta | Si el proveedor devuelve error, texto vacío o excede el plazo, dejar el tema sin respuesta automática, mostrar el aviso y permitir la intervención de la comunidad. RNF-IA-02. | **Verificado local.** `ForoIaIT` y `WEB-09` verifican el estado degradado en el foro. |
| CAL-39 | Advertencia de peligro | Alta | Mostrar un aviso de uso informativo junto a cada respuesta automática visible y recomendar orientación profesional cuando corresponda. HU-046 y RNF-IA-01. | **Parcial.** `ForoIaIT` comprobó que el hilo identifica la respuesta artificial. Falta comprobar la advertencia visible junto a la respuesta en el recorrido de un proveedor real. |
| CAL-40 | Integración segura | Alta | Probar la integración real en un entorno de evaluación con los casos sintéticos de limpieza, advertencias y contenido. El proveedor no recibe el perfil ni los identificadores de las muestras, y la moderación sigue operativa cuando falta el proveedor. RNF-IA-01 y RNF-IA-02. | **Parcial.** `ForoIaIT`, `WEB-09` y `WEB-12` aportan evidencia local. Falta conservar la evidencia de los casos con el proveedor real. |

## Evidencias que completan la evaluación

- **Entorno de evaluación.** Registrar el SHA publicado, salud y recorridos por perfil. Ejecutar la revisión de navegadores, accesibilidad y desempeño con los parámetros acordados. CAL-04, CAL-05, CAL-11, CAL-14, CAL-18, CAL-32 y CAL-33.
- **IA y privacidad.** Usar un proveedor de prueba y el protocolo sintético. Registrar resultado, advertencia y evidencia de la información enviada sin conservar identificadores sensibles. CAL-08, CAL-21, CAL-36, CAL-37, CAL-39 y CAL-40. [Protocolo de IA](pruebas-ia-foro-v2.md).
- **Persistencia y operación.** Ensayar instalación, restauración y actualización desde una copia de V1. Guardar los resultados y el inventario de datos comparados. CAL-07, CAL-20, CAL-34 y CAL-35.
