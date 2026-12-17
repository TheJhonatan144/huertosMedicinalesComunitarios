# Transferencia de diseño a desarrollo — ALLPANA V2

**Propósito:** entregar a desarrollo los diseños y recursos visuales de la versión 2 con criterios suficientes para implementarlos y revisarlos.

**Documento rector:** `Plan_trabajo_V2_Allpana.docx`. Esta transferencia concreta las tareas de diseño de Mayerli y las dependencias con las historias de usuario; no cambia responsables, prioridades ni alcance aprobados en el plan.

## Alcance de diseño para V2

### Entregas de Mayerli

| Entrega | Historia / requisito | Especificación que recibe desarrollo |
|---|---|---|
| Imagen de portada del huerto amazónico | HU-040 / RF-PUB-02 | Imagen que muestre un huerto cultivado, no solo selva o río; crédito, autor y licencia; texto alternativo; exportaciones WebP de 800, 1280, 1920 y 2880 px, y JPG de 1920 px. Comprobar encuadre y legibilidad en móvil y escritorio. |
| Sistema de iconos | HU-055 / RNF-USA-02 | Paquete SVG coherente en trazo y paleta. Cada icono debe tener etiqueta visible o nombre accesible; el icono por sí solo no comunica un estado. |
| Pantallas de gamificación | Coordinación con HU-052 a HU-054 | Tarjeta de reto para disponible, en revisión, completado y en espera; contador de racha; cinco insignias en estado bloqueado y obtenido; aviso al ganar una insignia. Acordar con Eliana qué datos y acciones aparecen en cada estado. |
| Pantallas de foro | Coordinación con HU-045 a HU-049 | Lista y detalle del tema, formulario de publicación y respuesta, respuesta de IA visualmente diferenciada, estado de respuesta no disponible y contenido reportado/oculto. Acordar con Dylan y Ariel permisos y estados que debe reflejar la interfaz. |
| Rankings | Coordinación con HU-050 y HU-051 | Ranking público con provincia/búsqueda y podio; ranking interno con puesto, puntos y fila de la persona resaltada. Mostrar empates con el mismo puesto. Acordar con Nelson los campos y filtros. |
| Calendario lunar | Coordinación con HU-043 y HU-044 | Vista mensual, ocho fases, detalle de fecha/fase/iluminación/labores con fuente, control para recorrer el ciclo, estados de selección y foco. Acordar con Jhonatan el comportamiento de teclado y reducción de movimiento. |

La persona responsable de cada módulo debe aprobar el boceto antes de que comience su implementación, como indica el plan. Los responsables de desarrollo se conservan según el plan: Eliana para gamificación; Jhonatan para fases lunares; Dylan y Ariel para foro; Nelson para rankings. Camila mantiene las decisiones de idioma y glosario que afecten textos.

## Condiciones de aceptación visual

- Las vistas tienen estados vacíos, carga, éxito y error cuando el flujo los requiere; los estados de negocio indicados arriba tienen representación propia.
- Los iconos acompañan texto o una descripción accesible. Los colores no son el único medio para diferenciar estados.
- Los diseños se revisan en escritorio y en una pantalla de 375 px de ancho; no hay desbordamiento horizontal en las vistas normales.
- Controles, foco y orden de lectura funcionan con teclado. Las animaciones respetan la preferencia de movimiento reducido.
- Los recursos llevan nombres y formatos acordados, licencia/crédito cuando corresponda y una ruta de integración definida en el repositorio.
- Desarrollo informa cualquier diferencia entre los datos disponibles y los estados diseñados antes de simularlos o inferir reglas.

## Referencia y relación con el prototipo

Prototipo de referencia: [Allpana — Interfaz actual V1](https://claude.ai/artifact/HSRq3dM548PL3pPGq4RnSs#artboard-33d8e3c9655d). Incluye pantallas V1 y comparativas de composiciones de Huerta Virtual. Sirve para consultar dirección visual y alternativas; las láminas identificadas como prototipo académico no representan datos reales ni una distribución final aprobada.

El prototipo no sustituye los bocetos específicos de las nuevas pantallas V2. El foro, el calendario lunar, los estados de retos/rachas/insignias y las variantes de rankings deben quedar especificados y aprobados con sus respectivos responsables antes de programarse.

## Propuesta de Huerta Virtual: tratar como alcance separado

Los documentos 01–06 y las láminas de terreno, balcones, ventanas, gradas, cercas y otros espacios desarrollan una evolución de la Huerta Virtual. El Plan V2 no asigna una historia para implementar esa evolución: las HU-040 y HU-055 cubren portada e iconografía, y las HU-052–054 cubren funcionalidades de gamificación.

Si el equipo decide incluir la Huerta Virtual isométrica en V2, registrar primero una historia/épica con responsable, prioridad, estimación y criterios de aceptación. Como mínimo debe acordar:

1. Cómo se seleccionan y presentan varios espacios de una misma comunidad.
2. Cómo se dimensiona visualmente el terreno convencional a partir del área y cuáles son sus límites en móvil.
3. Quién registra la etapa individual de cada planta, con qué permisos y qué estado inicial se utiliza.
4. Qué se muestra si falta una etapa o su ilustración, y cómo se versionan/entregan los recursos por especie y etapa.
5. Si la escena reemplaza las animaciones actuales o si se mantendrán algunas con alternativa de movimiento reducido.

En el código actual hay una escena común y las plantas se muestran con una ilustración por especie; el progreso general del huerto no equivale a una etapa individual de cada planta. La implementación de esa propuesta implica trabajo de presentación y, para las etapas, una ampliación del modelo de datos.

## Paquete a compartir con el equipo

Compartir este documento junto con el Plan V2, los bocetos aprobados y los recursos exportados. Los documentos de diseño y el prototipo están actualmente en ubicaciones de trabajo/descargas; colocar las copias acordadas en una carpeta compartida o en el repositorio para que el equipo pueda accederlas. Las copias reunidas en el paquete de entrega alinean las versiones internas y las referencias cruzadas con los nombres de archivo; los originales de Descargas se conservan sin modificar.
