# Huertos Medicinales Comunitarios — prototipo funcional

Proyecto universitario de **Calidad de Software** (Escuela Politécnica Nacional, Quito). Aplicación web educativa y gamificada para
apoyar la gestión de huertos medicinales comunitarios del Ecuador.

**Recorrido principal:** mapa público → comunidad y huerto → actividad con participantes → fotografía como evidencia →
revisión humana autorizada → aprobación o rechazo (con observaciones y reenvío) → puntos y progreso → ranking e historial.

> El riego es una **actividad manual**; no hay sensores ni automatización. Los datos son **sintéticos** y los textos de plantas son
> **ilustrativos**, sin recomendaciones clínicas.

## Tecnología

Java 21 · Spring Boot 4.1.2 · Maven Wrapper · Thymeleaf + Bootstrap 5 + JavaScript · Spring Security · PostgreSQL 17 ·
Spring Data JPA/Hibernate + Flyway · Docker Compose · JUnit Jupiter + Testcontainers · Leaflet + OpenStreetMap.
Versiones configuradas y herramientas de la reprueba en el [inventario tecnológico V2](docs/decisiones.md#inventario-tecnológico-v2).

## Requisitos

- JDK 21 (para compilar y ejecutar fuera de Docker; el proyecto compila con `--release 21`).
- Docker Desktop en ejecución (base de datos, despliegue y pruebas de integración con Testcontainers).

## Iniciar con Docker Compose (aplicación + base de datos)

```powershell
Copy-Item .env.example .env        # ajusta DB_CLAVE y, si hay conflictos, DB_PUERTO / APP_PUERTO
docker compose up -d --build
```

Abre <http://localhost:8081> (o el `APP_PUERTO` que definas). Con `PERFIL=demo` se cargan datos sintéticos **solo si la base está vacía**.
Los datos viven en los volúmenes `huertos_datos-postgres` (base) y `huertos_evidencias` (fotografías) y **sobreviven a los reinicios**.

## Iniciar en el equipo (solo la base en Docker)

```powershell
Copy-Item .env.example .env
.\scripts\iniciar-local.ps1        # levanta la base con compose y ejecuta la aplicación con Maven
```

Las fotografías se guardan en `./datos/evidencias` (ignorado por Git) o en la ruta de `EVIDENCIAS_DIR`.

> Si el puerto 5432 o 8081 ya está ocupado en tu equipo (por ejemplo, por otros contenedores), cambia `DB_PUERTO` y `APP_PUERTO` en `.env`.

## Publicar en internet (Render)

La aplicación completa (vistas incluidas) se despliega en Render con el Blueprint `render.yaml`, que crea el servicio web y la base PostgreSQL. Guía paso a paso y limitaciones del plan gratuito: [docs/despliegue.md](docs/despliegue.md).

## Ejecutar las pruebas

```powershell
.\mvnw.cmd test        # unitarias, contratos y slice web; sin Docker ni PostgreSQL
.\mvnw.cmd verify      # añade integración; PostgreSQL real con Testcontainers por defecto
```

Organización y ciclos de vida: [guía de pruebas](src/test/README.md).
Resultados y alcance: [calidad de pruebas](docs/calidad-pruebas.md) y [registro](docs/pruebas.md).

### Foro y pruebas de V2

El foro público está en `/foro`. Con una cuenta activa se puede publicar, responder y reportar. Los revisores del Ministerio gestionan los reportes en `/revision/foro`.

Para activar Gemini en local, copia `.env.example` a `.env` si aún no existe y completa `FORO_IA_CLAVE` en ese archivo privado. El modelo predeterminado es `gemini-3.5-flash-lite`. Aplica los cambios con `docker compose up -d` y publica un tema nuevo para comprobar la respuesta automática.

En Render, guarda `FORO_IA_CLAVE` en **Environment** del servicio web `allpana`. El Blueprint configura `FORO_IA_MODELO` con el mismo modelo. Consulta la [guía de configuración de la IA](docs/foro-ia-v2.md).

```powershell
.\mvnw.cmd "-Dit.test=ForoIT,RecorridoPrincipalIT" verify
```

Consulta el [plan V2](docs/plan-pruebas-v2.md), el [informe de resultados](docs/informe-pruebas-v2.md), la [matriz de calidad ISO/IEC 25010:2023](docs/matriz-iso-25010-v2.md) y el [contrato del foro](docs/integracion-foro-v2.md) para la integración con IA y el orden de las migraciones.

## Cuentas de demostración (solo perfil `demo`)

Contraseña de todas: `Demo-2026!` (configurable con `DEMO_CLAVE`). **Son credenciales conocidas: no usar fuera de la demostración.**

| Usuario | Rol funcional (constante técnica) | Comunidad |
|---|---|---|
| `gestor_a` | Gestor de huerto (`GESTOR_HUERTO`) | Sumak Allpa (A) |
| `participante_a1`, `a2`, `a3` | Participante (`PARTICIPANTE`) | A |
| `participante_a4` | Participante **de baja** (no seleccionable) | A |
| `revisor_a` | Administrador del Ministerio de Salud (`ADMIN_MINISTERIO_SALUD`) | revisa solo A y gestiona solicitudes comunitarias |
| `gestor_b` | Gestor de huerto | Pachamama Wasi (B) |
| `participante_b1`, `b2` | Participante | B |
| `revisor_b` | Administrador del Ministerio de Salud | revisa solo B y gestiona solicitudes comunitarias |
| `admin_tecnico` | Administrador técnico | crea cuentas MSP y controla reasignaciones excepcionales |

Las cuentas demo las crea el cargador sintético ([DatosDemo](src/main/java/ec/edu/epn/huertos/demo/aplicacion/DatosDemo.java)). También se puede crear una cuenta personal desde la portada; esta empieza sin comunidad. Crear una comunidad y su primer huerto genera una solicitud que el Administrador del Ministerio de Salud debe aprobar. Para integrarse a otra comunidad, el gestor envía una invitación que la persona acepta desde Mi cuenta.

En un despliegue, el primer administrador técnico se puede provisionar una sola vez definiendo `ADMIN_TECNICO_USUARIO`, `ADMIN_TECNICO_NOMBRE` y `ADMIN_TECNICO_CLAVE` en el entorno; la clave debe tener al menos 12 caracteres. En una base demo vacía se crea además la cuenta `admin_tecnico` con la contraseña demo. Retira las variables de bootstrap tras usarlas. El administrador técnico crea usuarios MSP con una clave inicial y reasigna comunidades solo como excepción, indicando motivo.

Los huertos pueden registrar varios espacios/diseños dentro del área total. Las evidencias admiten JPEG/PNG hasta 5 MB o MP4 H.264 hasta 120 segundos y 50 MB. Docker instala `ffprobe` para validar duración; en ejecución local se requiere FFmpeg/ffprobe disponible en el `PATH`.

### Alta autorizada de comunidades

Una cuenta sin comunidad abre `/cuenta/comunidad/nueva` para registrar comunidad, ubicación, contacto del responsable y ficha completa del primer huerto. La solicitud pasa a revisión ministerial; al aprobarse, se crean la comunidad y el huerto, y quien solicitó queda como gestor. El gestor puede archivar su comunidad o solicitar su eliminación permanente, que requiere aprobación ministerial. Solo se puede tener una comunidad activa a la vez. Los cupos incluyen al gestor: persona 1, familia 10, condominio 20 y barrio 25 integrantes activos. Las cuentas del Ministerio no se registran públicamente y requieren provisión institucional.

## Guion corto de demostración

Guion completo en [docs/guion-demostracion.md](docs/guion-demostracion.md). Resumen:

1. Como visitante: `/mapa` → comunidad A → `/ranking`.
2. `gestor_a`: **Registrar actividad** (selecciona participantes activos y sube una foto JPEG/PNG).
3. `revisor_a`: Bandeja → **Rechazar** (observaciones obligatorias).
4. `gestor_a`: abre la actividad, lee las observaciones y **Reenvía** con otra foto.
5. `revisor_a`: **Aprobar** → puntos y progreso se asignan una sola vez.
6. `participante_a1` (10 puntos, nivel Aprendiz), `/ranking` (comunidad A con 20 puntos) y el historial del gestor.
7. Denegaciones: `gestor_b` o `revisor_b` intentan abrir la actividad o su foto → 403.

## Reiniciar los datos de demostración (manual; el sistema nunca borra datos por sí solo)

```powershell
docker compose down -v                 # BORRA la base y las fotos de los volúmenes Docker de este proyecto
Remove-Item -Recurse .\datos           # solo si ejecutaste la aplicación fuera de Docker
docker compose up -d --build           # se vuelve a cargar la demo
```

## Estructura

```
src/main/java/ec/edu/epn/huertos/   módulos con presentacion/aplicacion/dominio/persistencia/configuracion
  autenticacion/  usuarios, roles, inicio de sesión, autorización por rol en servicios
  comunidades/    comunidades, integrantes (cupo según tipo), asignación de revisores, panel del gestor
  huertos/        huerto y plantas
  actividades/    actividades, participantes fijados, formularios, panel del participante
  evidencias/     fotografías (validación y almacenamiento), envíos, revisiones
  gamificacion/   recompensas, niveles, progreso del huerto, ranking
  foro/           temas, respuestas, búsqueda y moderación
  publico/        mapa, ficha pública y API pública
  demo/           datos sintéticos (perfil demo)
  compartido/     seguridad, errores, utilidades
src/main/resources/                configuración (application*.yml) y migraciones Flyway (db/migration)
frontend/templates/                vistas Thymeleaf (ver frontend/README.md)
frontend/static/                   CSS, JavaScript, imágenes y librerías locales
docs/                              documentación académica y técnica
```

## Documentación de V2

- [Plan de trabajo, historias y criterios de aceptación](entrega_desarrollo_allpana_v2/Plan_trabajo_V2_Allpana.docx).
- [Arquitectura vigente](docs/arquitectura.md) y [paquete de diseño V2](entrega_desarrollo_allpana_v2/LEEME.md).
- [Matriz ISO/IEC 25010:2023](docs/matriz-iso-25010-v2.md) y [trazabilidad de las historias V2](docs/trazabilidad-v2.md).
- [Plan de pruebas](docs/plan-pruebas-v2.md), [informe de QA V2](docs/informes/Informe_QA_Allpana_V2.pdf) y [casos ejecutados y evidencias](docs/informes/Evidencias_QA_Allpana_V2.zip).

### Referencias históricas

- [Diseño técnico e interfaces](docs/informes_finales/informes_V1/Informe_diseno_Allpana.pdf).
- [Requisitos e historias de V1](docs/informes_finales/informes_V1/01_Requisitos_Historias_V1.pdf).
- [Casos de prueba de V1](docs/informes_finales/informes_V1/05_Pruebas_V1.pdf).

La documentación técnica vigente está en [arquitectura](docs/arquitectura.md), [decisiones](docs/decisiones.md),
[integración de Develop](docs/integracion-develop.md), [pruebas](docs/pruebas.md), [calidad de pruebas](docs/calidad-pruebas.md),
[mapa de pruebas](docs/mapa-pruebas.md) y [guion de demostración](docs/guion-demostracion.md). Los documentos de etapas anteriores
se conservan en [`docs/historico/`](docs/historico/).

Atribución del mapa: © colaboradores de [OpenStreetMap](https://www.openstreetmap.org/copyright), visible en el propio mapa.

## Reglas de arquitectura

Las capas y sus límites se comprueban con `mvnw.cmd -Dtest=ArquitecturaTest test` (sin Docker).
Consulta [arquitectura vigente](docs/arquitectura.md) y [detalle de la reorganización](docs/cambios-arquitectura.md).
Las pantallas siguen en `frontend/templates` y `frontend/static`; se empaquetan con el servidor.

## Informe técnico y calidad de pruebas

- [Informe histórico de arquitectura y diseño técnico V1 (PDF)](docs/informes/02_Arquitectura_V1.pdf).
- [Diagrama de clases: tres vistas UML (PDF)](docs/informes/Diagrama_clases.pdf), con versiones SVG y PNG en la misma carpeta.
- [Contenido editable y generador del informe](docs/informes/fuentes/LEEME.md).
- [Calidad y refactorización de pruebas](docs/calidad-pruebas.md) y [guía de ejecución](src/test/README.md).
- [Auditoría inicial de Develop](docs/auditoria/ANALISIS_INTEGRAL_Develop_9a7bd05.md) e [inventario del estado anterior](docs/auditoria/INVENTARIO_Develop_9a7bd05.md).

La auditoría inicial describe Develop antes de refactorizar. El informe y la evidencia de verificación conservan el corte local anterior a su publicación; sus menciones a cambios sin commit ni push son históricas. La arquitectura vigente se describe en `docs/arquitectura.md`.

La integración posterior de las nuevas funcionalidades de Develop se documenta en [integracion-develop.md](docs/integracion-develop.md). El PDF V1 conserva el corte anterior a esa integración.
