# Diseño de interfaces de ALLPANA

**Versión V2 · Basado en la rama `Mayerli_Chavez` (commit `74b20af`, 17/12/2026) · Estilo visual V2 aplicado**

## Propósito

Este documento describe las pantallas y recorridos de ALLPANA tal como están implementados con el estilo V2. Reemplaza al borrador V1, que describía la interfaz anterior (barra café plana, paleta de `paleta.css` y pantallas sin la capa de juego). Sirve como base para el apartado de diseño de interfaces del informe y como referencia para quien modifique una plantilla.

La referencia visual es el lienzo de diseño **ALLPANA: propuesta visual profesional**:

- Página **Mockup completo V2**: la propuesta aprobada para cada pantalla.
- Página **Sistema actual V2 (dic 2026)**: 49 capturas reales del sistema, una por plantilla o estado, agrupadas por rol. Es navegable: en el modo Prototype (Play), los enlaces y botones de cada captura llevan a la pantalla correspondiente, como en el mockup V2. La plantilla y la ruta de cada tablero están en el inventario de abajo.
- Enlace: <https://claude.ai/artifact/NfQzXLkEQRBxUUnddwtVCy#page-sistema-v2>

Las capturas se tomaron con el perfil `demo` (datos sintéticos) a 1280 px de ancho. El mapa base de OpenStreetMap no aparece en ellas porque el entorno de captura no tenía acceso a los mosaicos; en el sistema real sí se muestra.

## Identidad visual y estructura común

El estilo V2 combina dos capas que se cargan al final de `fragmentos/base.html`:

1. **Capa de juego «selva de madera»** (`juego.css`): barra superior y pie de madera con borde oscuro, marca ALLPANA en placa de madera con emblema dorado, fondo de hojas suaves y tipografías propias (Lilita One para títulos y Nunito para el texto, servidas desde `static/css/fuentes/`, sin descargas externas).
2. **Pantallas internas V2** (`v2.css`): dentro de la página, cada pantalla abre con una **banda verde** (icono circular dorado, ceja en mayúsculas, título blanco con sombra, bajada y acciones a la derecha) y presenta su contenido en **paneles claros tipo papel** con borde beige y sombra inferior.

| Función visual | Variable | Color |
|---|---|---|
| Papel de los paneles | `--v2-papel` | `#FFFDF6` |
| Borde de paneles | `--v2-borde` | `#D9C7A3` |
| Encabezado de tablas | `--v2-cabeza-tabla` | `#F6EEDB` |
| Verde oscuro (banda, textos de estado) | `--v2-verde` | `#2F5E1F` |
| Verde medio (degradado de la banda) | `--v2-verde-medio` | `#4E8F2B` |
| Verde de botón principal | `--v2-verde-boton` | `#5DA332` |
| Verde claro (fondos de selección) | `--v2-verde-claro` | `#EAF4D9` |
| Tinta del texto | `--v2-tinta` | `#3A2E1F` |
| Café (etiquetas, celdas) | `--v2-cafe` | `#5A3414` |
| Dorado (ceja de la banda, foco) | `--v2-oro` | `#FFE08A` |
| Rojo de error y rechazo | `--v2-rojo` | `#B84A2E` |
| Madera de barra y pie | `--j-madera`, `--j-sombra` | textura `madera.svg`, borde `#3A1903` |

La plantilla compartida (`fragmentos/base.html`) presenta: enlace para saltar al contenido, barra de madera con la marca, menú según el rol (con la palabra shuar bajo cada opción, vía `fragmentos/vocabulario-shuar`), insignia del usuario con nombre y rol, área principal y pie de madera con enlaces públicos y la nota de prototipo académico. Las hojas de la guirnalda decoran el borde inferior de la página.

### Diseño adaptable

`v2.css` define tres tamaños: computador (≥ 992 px), tableta (≤ 991 px) y celular (≤ 575 px). En tableta y celular el menú se contrae en el botón de la barra, la banda verde apila icono, título y acciones, las cuadrículas de cifras pasan a dos y luego a una columna, y las tablas anchas se desplazan dentro de su panel. Las animaciones decorativas se detienen con `prefers-reduced-motion: reduce`.

### Pantallas con estilo propio

No llevan la clase raíz `.v2` y mantienen un diseño específico: la **portada** (`publico/inicio.html`, fotografía y hojas sobre fondo claro), el **calendario lunar** (`publico/fases-lunares.html`, con `fases-lunares.css`), **nuevo tema del foro** (`foro/nuevo.html`) y **moderación del foro** (`foro/bandeja.html`), que usan `foro.css`. Todas comparten la barra y el pie de madera.

## Navegación por rol

```mermaid
flowchart LR
  Visitante --> Inicio
  Visitante --> Mapa
  Visitante --> Ranking
  Visitante --> FasesLunares[Fases lunares]
  Visitante --> Glosario[Glosario shuar]
  Visitante --> Foro
  Visitante --> FichaComunidad[Ficha pública]
  Visitante --> Login[Iniciar sesión]
  Visitante --> Registro[Crear cuenta]

  SinComunidad[Cuenta sin comunidad] --> MiCuenta[Mi cuenta]
  SinComunidad --> CrearHuerta[Crear huerta]
  SinComunidad --> Solicitudes[Mis solicitudes]
  SinComunidad --> Invitaciones
  SinComunidad --> Archivadas[Huertas archivadas]

  Participante --> Progreso[Mi progreso]
  Participante --> RankingInterno[Ranking de mi comunidad]
  Participante --> Foro

  Gestor --> Panel[Mi comunidad]
  Gestor --> Actividades
  Gestor --> Misiones[Retos y misiones]
  Gestor --> Plantas
  Gestor --> Plantar
  Gestor --> Catalogo[Catálogo común]
  Gestor --> Bodega
  Gestor --> Integrantes
  Gestor --> DatosHuerto[Tipo y datos del huerto]
  Gestor --> RankingGestor[Ranking de mi comunidad]

  MSP[Administrador del Ministerio] --> Evidencias[Bandeja de evidencias]
  MSP --> Siembras[Revisión de siembras]
  MSP --> RevisionSolicitudes[Solicitudes comunitarias]
  MSP --> CatalogoMSP[Catálogo y fichas de especie]
  MSP --> Moderacion[Moderación del foro]
  MSP --> Historial

  AdminTecnico[Administrador técnico] --> PanelTecnico[Administración técnica]
```

Tras iniciar sesión, `/panel` redirige a cada cuenta a su inicio: gestor a `/gestor`, participante a `/participante`, Ministerio a `/revision`, técnico a `/admin-tecnico` y cuenta sin comunidad a `/cuenta`.

## Inventario de pantallas actuales

Cada fila corresponde a un tablero de la página «Sistema actual V2» del mockup.

### Público y acceso

| Pantalla | Plantilla | Ruta | Contenido |
|---|---|---|---|
| Portada | `publico/inicio.html` | `/` | Título «De la tierra nace lo que nos une», fotografía con crédito, acciones «Descubrir los huertos» y «Así crecemos juntos», cifras de comunidades y recorrido del proyecto. |
| Mapa público | `publico/mapa.html` | `/mapa` | Banda «Un país de pequeños grandes huertos», buscador, filtros por provincia y etapa, tarjetas de comunidades con «Ubicar» y mapa Leaflet con marcadores. |
| Ficha de comunidad | `publico/comunidad.html` | `/comunidades/{id}` | Datos públicos, cifras, huerto virtual, progreso, espacios, ubicación y plantas visibles; sin contactos ni evidencias. |
| Ranking de comunidades | `publico/ranking.html` | `/ranking` | Podio de las tres primeras, tabla de posiciones con provincia y puntos, y tarjeta «Tu comunidad» cuando hay sesión. |
| Calendario lunar | `publico/fases-lunares.html` | `/fases-lunares` | Calendario mensual con la fase de cada día, detalle del día elegido, labores sugeridas con el aviso de que no son una recomendación comprobada, y botón «Agregar a mi calendario» (`.ics`). |
| Glosario shuar | `publico/glosario-shuar.html` | `/glosario-shuar` | Libro de términos shuar usados en la interfaz, con buscador y cifras. |
| Iniciar sesión | `auth/login.html` | `/login` | Formulario centrado y angosto con usuario y contraseña. |
| Crear cuenta | `auth/registro.html` | `/registro` | Datos personales, nivel de experiencia, talentos y contraseña, en panel con separadores. |

### Foro comunitario

| Pantalla | Plantilla | Ruta | Contenido |
|---|---|---|---|
| Foro | `foro/lista.html` | `/foro` | Buscador y lista de temas con autor, fecha y respuestas. |
| Tema del foro | `foro/hilo.html` | `/foro/temas/{id}` | Pregunta, cifras de respuestas (de la comunidad y de la IA, marcadas «IA respondió»), respuestas y formulario para responder o reportar. |
| Nuevo tema | `foro/nuevo.html` | `/foro/nuevo` | Título (10 a 120 caracteres) y texto (20 a 2000 caracteres). |

### Cuenta sin comunidad

| Pantalla | Plantilla | Ruta | Contenido |
|---|---|---|---|
| Mi cuenta | `auth/cuenta.html` | `/cuenta` | Datos de la cuenta y atajos a crear huerta, solicitudes e invitaciones. |
| Registrar comunidad | `cuenta/comunidad-form.html` | `/cuenta/comunidad/nueva` | Formulario por grupos: comunidad, ubicación, ficha del huerto, diseños con imagen, suelo, agua, abono y cerramiento. |
| Invitaciones | `cuenta/invitaciones.html` | `/cuenta/invitaciones` | Invitaciones recibidas para unirse a una comunidad, con aceptar o rechazar. |
| Mis solicitudes comunitarias | `cuenta/solicitudes-comunidad.html` | `/cuenta/solicitudes-comunidad` | Estado de las solicitudes de creación o eliminación enviadas. |
| Huertas archivadas | `auth/archivadas.html` | `/cuenta/archivadas` | Comunidades a las que la persona perteneció y que fueron archivadas. |

### Participante

| Pantalla | Plantilla | Ruta | Contenido |
|---|---|---|---|
| Panel del participante | `participante/panel.html` | `/participante` | Nivel, puntos, racha, insignias, retos y huerto virtual de su comunidad. |
| Ranking interno | `gamificacion/ranking-interno.html` | `/participante/ranking` | Posiciones de los integrantes de su comunidad. |

### Gestor de huerto

| Pantalla | Plantilla | Ruta | Contenido |
|---|---|---|---|
| Panel del gestor | `gestor/panel.html` | `/gestor` | Banda con la comunidad y su rol, cifras (integrantes, puntos comunitarios, puntos individuales, actividades), huerto virtual 3D y acciones rápidas. |
| Tipo de huerto | `gestor/huerto-tipo.html` | `/gestor/huerto/tipo` | Elección visual del diseño del huerto (tierra, piso, vertical, colgante). |
| Datos del huerto | `gestor/huerto-form.html` | `/gestor/huerto` | Edición de comunidad y huerto: ubicación, área, espacios, suelo, agua, abono y cerramientos con imágenes. |
| Integrantes | `gestor/integrantes.html` | `/gestor/integrantes` | Integrantes con rol y estado, cupo, invitaciones y acciones de gestión. |
| Actividades | `gestor/actividades.html` | `/gestor/actividades` | Tabla con fecha, tipo, participantes, envíos y estado. |
| Registrar actividad | `gestor/actividad-form.html` | `/gestor/actividades/nueva` | Tipo en fichas, fecha, descripción, participantes y foto o video de evidencia. |
| Detalle de actividad | `gestor/actividad-detalle.html` | `/gestor/actividades/{id}` | Estado, participantes, historial de envíos y revisiones; corrección y reenvío tras un rechazo. |
| Retos y misiones | `gestor/misiones.html` | `/gestor/misiones` | Ruta de misiones con sus estados (bloqueada, disponible, en revisión, completada y en enfriamiento) y botón «Hacer» en las disponibles. |
| Ranking interno | `gamificacion/ranking-interno.html` | `/gestor/ranking` | Igual que la del participante, visto por el gestor. |
| Mis plantas | `gestor/plantas.html` | `/gestor/plantas` | Pestañas Mis plantas, Catálogo y Bodega; resumen y lista de plantas con su estado de siembra. |
| Plantar: elegir especie | `gestor/plantar-elegir.html` | `/gestor/plantar` | Cuadrícula de especies del catálogo con foto para elegir qué plantar. |
| Plantar: cantidad | `gestor/plantar-cantidad.html` | `/gestor/plantar/{especieId}` | Cantidad y si ya está plantada o solo se registra. |
| Plantar: listo | `gestor/plantar-listo.html` | `/gestor/plantar/{especieId}/listo` | Confirmación con celebración y accesos siguientes. |
| Registrar siembra | `gestor/siembra-form.html` | `/gestor/plantas/{id}/siembra` | Cantidad y marca de plantada para una planta existente. |
| Editar planta (validación) | `gestor/planta-form.html` | `POST /gestor/plantas/{id}` | Solo aparece cuando el formulario de edición vuelve con errores; muestra los mensajes por campo. |
| Catálogo común | `gestor/catalogo.html` | `/gestor/plantas/catalogo` | Buscador, filtros (región, provincia, altitud) y vista en cuadrícula o lista de especies. |
| Ficha de especie | `gestor/especie-detalle.html` | `/gestor/plantas/catalogo/{id}` | Foto, nombres, usos, regiones, cuidados y advertencia de que no es recomendación clínica. |
| Bodega | `gestor/bodega.html` | `/gestor/bodega` | Artículos del huerto con cantidad y estado. |
| Artículo de bodega | `gestor/bodega-form.html` | `/gestor/bodega/nuevo` | Alta o edición de un artículo. |

### Administrador del Ministerio de Salud

| Pantalla | Plantilla | Ruta | Contenido |
|---|---|---|---|
| Bandeja de revisión | `revision/bandeja.html` | `/revision` | Envíos de evidencia pendientes de sus comunidades asignadas. |
| Detalle de envío | `revision/detalle.html` | `/revision/envios/{envioId}` | Actividad, participantes que reciben la recompensa, evidencia, historial y decisión con observaciones. |
| Historial de revisión | `revision/historial.html` | `/revision/historial` | Revisiones ya resueltas. |
| Revisión de siembras | `revision/siembras.html` | `/revision/siembras` | Siembras declaradas por los huertos para aprobar o rechazar. |
| Solicitudes de comunidad | `revision/solicitudes-comunidad.html` | `/revision/solicitudes-comunidad` | Solicitudes de creación o eliminación de comunidades. |
| Nueva especie del catálogo | `gestor/especie-form.html` | `/gestor/plantas/catalogo/nueva` | Ficha completa de especie con foto; solo el Ministerio puede crear o editar fichas. |
| Moderación del foro | `foro/bandeja.html` | `/revision/foro` | Reportes del foro para ocultar o mantener publicaciones. |

### Administración técnica y errores

| Pantalla | Plantilla | Ruta | Contenido |
|---|---|---|---|
| Administración técnica | `admin-tecnico/panel.html` | `/admin-tecnico` | Creación de cuentas revisoras, asignaciones de comunidades y reasignación controlada. |
| Acceso denegado | `error/403.html` | cualquier ruta sin permiso | Mensaje y botón para volver al inicio. |
| Página no encontrada | `error/404.html` | ruta o recurso inexistente | Mensaje y botón para volver al inicio. |
| Regla no cumplida | `error/regla.html` | operación rechazada por una regla de negocio | Mensaje concreto de la regla (por ejemplo, búsqueda del foro de más de 200 caracteres). |
| Error interno | `error/500.html` | fallo inesperado del servidor | Mensaje genérico sin detalles técnicos. |

## Componentes de interfaz

Los componentes se describen con detalle en `docs/estilos.md`. En resumen:

- **Banda de encabezado** `.v2-cab`: icono, ceja, título, bajada, etiqueta y acciones.
- **Paneles** `.v2-panel`, con cabecera `.v2-panel-cabeza` y títulos `.v2-h2`.
- **Cifras** `.v2-dato` y `.v2-datos-3` para los indicadores del panel.
- **Tablas** con cabecera beige redondeada y filas separadas por rayas suaves.
- **Estados** como píldoras: verde con ✓ (aprobado), ámbar (pendiente), rojo con ✕ (rechazado), gris (inactivo).
- **Botones** verdes con sombra inferior para la acción principal, claros con borde para las secundarias y rojos para las destructivas.
- **Formularios** con etiquetas en negrita, opciones en fichas seleccionables (`.v2-chips`, `.form-check`) y errores bajo cada campo.
- **Gamificación**: racha, vitrina de insignias, aviso de insignia nueva, ruta de retos y podio (`fragmentos/componentes.html` y `fragmentos/retos.html`).
- **Huerto virtual 3D** (`fragmentos/huerto-virtual.html`) en el panel del gestor, del participante y en la ficha pública.

## Estados de interfaz

- Los formularios muestran un aviso general y el error junto a cada campo inválido.
- Las revisiones distinguen pendiente, aprobada y rechazada; el rechazo exige observaciones.
- La siembra de plantas tiene su propio flujo de revisión.
- Las listas vacías muestran un mensaje centrado (`.v2-vacio`) con la acción siguiente.
- Las rutas privadas comprueban rol y pertenencia; si no corresponde, se muestra la pantalla 403.

## Formularios y validaciones visibles

| Formulario | Datos principales | Validaciones e interacciones |
|---|---|---|
| Registro | Nombre, usuario, correo, teléfono, nacimiento, género, nivel, talentos y claves | Campos requeridos; usuario de 3 a 50 caracteres con letras, números, punto, guion o guion bajo; correo válido; teléfono validado; fecha no futura; talentos opcionales hasta 2000 caracteres; contraseña y confirmación de 8 a 72 caracteres. |
| Solicitud de comunidad y huerto | Comunidad, ubicación y ficha del huerto | Campos requeridos; coordenadas dentro de Ecuador (latitud `-5.1` a `1.8`, longitud `-92.5` a `-75`); área mayor que cero; selección visual de suelo, diseños y cerramientos. |
| Actividad | Tipo, fecha, descripción, participantes y archivo | Fecha actual o anterior; descripción hasta 2000 caracteres; al menos un integrante activo; JPEG/PNG hasta 5 MiB o video MP4 H.264 hasta 50 MiB y 120 segundos. En una misión, el tipo queda fijo. |
| Plantar | Especie y cantidad | Cantidad de 0 a 100 000; se indica si ya está plantada. |
| Tema y respuesta del foro | Título y texto | Título de 10 a 120 caracteres; texto de 20 a 2000; hasta cinco temas por día; búsqueda hasta 200 caracteres. |
| Revisión de evidencia | Decisión y observaciones | Observaciones obligatorias para rechazar; el envío revisado muestra su estado e historial. |
| Corrección y reenvío | Datos de la actividad y nuevo archivo | Solo tras un rechazo; exige nueva evidencia; se conserva el historial. |

## Flujo funcional principal de la interfaz

```mermaid
flowchart TD
  A[Gestor abre Registrar actividad o Hacer misión] --> B[Completa tipo, fecha y descripción]
  B --> C[Selecciona integrantes activos]
  C --> D[Adjunta foto o video]
  D --> E{¿Datos y archivo válidos?}
  E -- No --> F[Mostrar errores y permitir corrección]
  F --> B
  E -- Sí --> G[Actividad pendiente de revisión]
  G --> H[Administrador MSP abre el envío en su bandeja]
  H --> I{Decisión}
  I -- Aprobar --> J[Puntos, progreso de misión e insignias]
  I -- Rechazar --> K[Observaciones obligatorias]
  K --> L[Gestor corrige y reenvía]
  L --> G
```

## Cómo actualizar las capturas

1. Levantar la aplicación con `PERFIL=demo` (Docker Compose o `java -jar` con PostgreSQL 17).
2. Entrar con las cuentas de demostración (`gestor_a`, `participante_a1`, `revisor_a`, `admin_tecnico`; contraseña de `DEMO_CLAVE`) y crear una cuenta nueva para las pantallas sin comunidad.
3. Registrar una actividad, plantar una especie, cumplir una misión y abrir un tema del foro para que las listas no salgan vacías.
4. Capturar cada ruta del inventario a 1280 px, guardar la posición de sus enlaces y reemplazar el tablero correspondiente en la página «Sistema actual V2» del mockup, con una zona enlazada sobre cada enlace.

No incluyan contraseñas, datos personales reales ni evidencias de personas reales.

## Archivos consultados

- `frontend/templates/fragmentos/base.html`: estructura compartida, menú por rol y orden de las hojas de estilo.
- `frontend/templates/**`: 48 plantillas de página y 10 fragmentos.
- `frontend/static/css/v2.css`, `juego.css`, `foro.css`, `fases-lunares.css` y `paleta.css`.
- `src/main/java/**/presentacion/*Controller.java`: rutas y plantillas que devuelve cada una.
