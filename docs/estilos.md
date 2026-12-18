# Guía de estilos de la aplicación (estilo V2)

Las hojas de estilo están en `frontend/static/css/` y se empaquetan en `static/css/`. `fragmentos/base.html` las carga en este orden; cada capa viste a las anteriores:

| Orden | Hoja | Uso |
|---|---|---|
| 1 | `vendor/bootstrap/bootstrap.min.css` | Rejilla, formularios y componentes base. |
| 2 | `paleta.css` | Colores de marca ALLPANA y roles `--al-*` (base de todo lo demás). |
| 3 | `app.css`, `interior.css` | Estructura común y pantallas internas de la versión anterior. |
| 4 | `huerto-virtual.css`, `retos.css`, `shuar.css` | Huerto virtual, ruta de retos y etiquetas en shuar. |
| 5 | `juego.css` (al final del `<body>`) | Capa «selva de madera»: barra y pie de madera, fondo de hojas, tipografías. |
| 6 | `v2.css` | Estilo V2 de las pantallas internas (todas las plantillas con la clase raíz `.v2`). |
| 7 | `foro.css` | Foro y moderación. |

Las hojas propias de un área (`publico.css`, `portada.css`, `fases-lunares.css`, `plantas.css`, `bodega.css`, `revision.css`) se cargan solo en las plantillas que las usan. Antes de crear reglas nuevas, reutilicen las variables y clases de `v2.css`.

## Tipografía

| Uso | Fuente | Archivo |
|---|---|---|
| Títulos, marca, cifras grandes | Lilita One (400) | `fuentes/lilita-one-latin*.woff2` |
| Texto, etiquetas y botones | Nunito (400 a 900) | `fuentes/nunito-latin*.woff2` |

Las fuentes se sirven desde la propia aplicación (`@font-face` en `juego.css`); no se descargan de servicios externos. Variables: `--j-titulo` y `--j-texto`.

## Colores

### Estilo V2 (`v2.css`)

| Uso | Variable | Color |
|---|---|---|
| Papel de paneles | `--v2-papel` | `#FFFDF6` |
| Borde de paneles | `--v2-borde` | `#D9C7A3` |
| Borde suave | `--v2-borde-suave` | `#E5DCCB` |
| Rayas de tabla | `--v2-raya` | `#EADFC8` |
| Cabecera de tabla | `--v2-cabeza-tabla` | `#F6EEDB` |
| Verde oscuro | `--v2-verde` | `#2F5E1F` |
| Verde medio | `--v2-verde-medio` | `#4E8F2B` |
| Verde de botón | `--v2-verde-boton` | `#5DA332` |
| Verde claro | `--v2-verde-claro` | `#EAF4D9` |
| Verde de estado aprobado | `--v2-verde-ok` | `#E3F1D2` |
| Ceja (texto pequeño en mayúsculas) | `--v2-ceja` | `#3E7A24` |
| Tinta | `--v2-tinta` | `#3A2E1F` |
| Café | `--v2-cafe` | `#5A3414` |
| Café suave | `--v2-cafe-suave` | `#7A5A3A` |
| Gris cálido | `--v2-gris` | `#8A7F6E` |
| Dorado | `--v2-oro` | `#FFE08A` |
| Sombra verde | `--v2-sombra-verde` | `#1E4012` |
| Rojo de error | `--v2-rojo` | `#B84A2E` |

### Capa de juego (`juego.css`)

| Uso | Variable | Valor |
|---|---|---|
| Textura de barra y pie | `--j-madera` | `img/juego/madera.svg` |
| Borde y sombra de madera | `--j-borde`, `--j-sombra` | `#5A2A08`, `#3A1903` |
| Crema sobre madera | `--j-crema` | `#FFF6CF` |
| Dorado de la marca | `--j-oro` | `#FFC928` |
| Hojas | `--j-hoja`, `--j-hoja2` | `#3F9A22`, `#86CC33` |
| Tinta general | `--j-tinta` | `#43210A` |

### Marca (`paleta.css`)

Se mantiene como base: verde `#008405`, café oscuro `#3B2A18`, tinta `#110102`, óxido `#B7532C`, sauce `#BBD88C`, helecho `#66BE00`, musgo `#A0AF14` y gris polvo `#DBD0CD`, con sus roles `--al-primario`, `--al-acento`, `--al-fondo`, etc.

## Estructura de una pantalla V2

```html
<section class="v2">
  <header class="v2-cab">
    <div class="v2-cab-banda">
      <span class="v2-cab-icono"><!-- icono SVG --></span>
      <div class="v2-cab-texto">
        <p class="v2-cab-ceja">Panel del gestor de huerto</p>
        <h1>Comunidad Demo Sumak Allpa</h1>
        <p class="v2-cab-bajada">Huerto Demo Sumak Allpa · Imbabura, Otavalo</p>
      </div>
      <div class="v2-cab-acciones"><!-- botones o tarjeta de rol --></div>
    </div>
  </header>

  <div class="v2-panel">
    <div class="v2-panel-cabeza">
      <div><p class="v2-ceja">Actividades</p><h2 class="v2-h2">Últimos registros</h2></div>
    </div>
    <!-- tabla, formulario o lista -->
  </div>
</section>
```

## Componentes

| Componente | Clases | Notas |
|---|---|---|
| Banda de encabezado | `.v2-cab`, `.v2-cab-banda`, `.v2-cab-icono`, `.v2-cab-ceja`, `.v2-cab-bajada`, `.v2-cab-acciones`, `.v2-cab-etiqueta`, `.v2-cab-mini` | Degradado verde con sombra inferior y hojas decorativas; título en Lilita One blanco. |
| Panel | `.v2-panel`, `.v2-panel-cabeza`, `.v2-panel-resumen`, `.v2-panel-bloque`, `.v2-panel-fila` | Papel claro, borde beige y esquinas de 18 px. Las `.card`, tablas y formularios dentro de `.v2` toman este aspecto automáticamente. |
| Títulos de sección | `.v2-ceja`, `.v2-h2` | Ceja en mayúsculas verde y título en Lilita One. |
| Cifras | `.v2-dato`, `.v2-dato-cabeza`, `.v2-dato-icono`, `.v2-datos-3` | Tarjetas de indicadores; 3 columnas en computador, 2 en tableta, 1 en celular. |
| Tablas | `.table` dentro de `.v2` | Cabecera beige redondeada, filas con raya suave y resaltado al pasar el cursor. |
| Estados | `.badge` con `text-bg-success`, `-warning`, `-danger`, `-secondary`, `-info` | Píldoras: verde con ✓, ámbar, rojo con ✕, gris y verde claro. Fragmento `componentes :: estado(e)`. |
| Botones | `.btn-huerto` (principal), `.btn-outline-success` (secundario), `.btn-outline-danger`/`.btn-danger` (destructivo), `.btn-sm`, `.btn-link` | Mínimo 40 px de alto (34 px en `.btn-sm`), sombra inferior, foco dorado visible. |
| Formularios | `.form-label`, `.form-control`, `.form-select`, `.v2-form-sep`, `.v2-chips` | Etiquetas en negrita; las opciones `.form-check` se ven como fichas que se resaltan en verde al elegirlas. |
| Opciones con imagen | `.opcion-visual` y `.huerto-opcion` | Tipo de huerto, suelo, diseños y cerramientos. |
| Avisos | `.alert-success`, `-warning`, `-danger`, `-info`, `.v2-nota`, `.v2-vacio` | Fondos suaves con borde del mismo tono. |
| Progreso | `.progress`, `.progress-bar`, `.v2-barra`, `.v2-prog` | Barra redondeada con degradado verde. Fragmentos `progreso(p)` y `progresoNivel(p)`. |
| Pestañas | `.plantas-pestanas` | Mis plantas, Catálogo y Bodega; la activa en verde. |
| Buscador | `.v2-buscador` | Campo con icono de lupa (mapa, glosario, catálogo, foro). |
| Acceso | `.v2-acceso` | Formulario de inicio de sesión centrado y angosto. |
| Errores | `.v2-error`, `.v2-error-icono` | Pantallas 403, 404, regla y 500. |
| Gamificación | `.v2-racha`, `.v2-vitrina`, `.v2-ruta`, `.v2-ruta-lista`, `.v2-ruta-paso`, `.v2-tabla-rk`, `.v2-tu-comunidad`, `.v2-tu-puesto`, `.v2-moneda`, `.v2-niv` | Racha, vitrina de insignias, ruta de retos y rankings. Fragmentos en `componentes.html` y `retos.html`. |

Íconos: los SVG de interfaz salen de `fragmentos/cabecera :: icono('i-…')`; las ilustraciones de juego (madera, hojas, estrellas, moneda, candado, podio e insignias) están en `static/img/juego/`.

## Diseño adaptable y accesibilidad

- Puntos de corte: tableta `max-width: 991.98px` y celular `max-width: 575.98px`.
- En celular, la banda apila icono, texto y acciones; los botones de acciones ocupan el ancho completo.
- Las tablas anchas se desplazan dentro de `.table-responsive`.
- Foco visible con contorno dorado de 3 px en botones y enlaces.
- Las animaciones (rayos de celebración, hojas) se detienen con `prefers-reduced-motion: reduce`.
- Contraste: el texto usa `--v2-tinta` o `--v2-cafe` sobre papel claro; el blanco solo se usa sobre la banda verde o sobre botones verdes.

## Reglas para nuevas pantallas

1. Envolver la pantalla en `<section class="v2">` y abrirla con la banda `.v2-cab`.
2. Poner el contenido en `.v2-panel` y usar los fragmentos de `componentes.html` para estados, progreso e insignias.
3. Si hace falta un componente nuevo, agregarlo a `v2.css` con el prefijo `v2-` en lugar de duplicar reglas en la plantilla.
4. Revisar la pantalla en 1280 px y 390 px, y agregar su captura a la página «Sistema actual V2» del mockup.
