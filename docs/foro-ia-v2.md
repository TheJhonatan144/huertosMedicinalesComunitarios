# Respuestas automáticas de IA en el foro (HU-045, HU-046)

**Responsable:** Dylan. **Requisitos:** RF-FOR-02, RNF-IA-01.

## Cómo funciona

1. `ForoController.publicar` llama a `ForoServicio.publicarTema` (de Ariel). Cuando ese método confirma el guardado, llama a `ForoIaServicio.responderAutomaticamente(temaId)`.
2. `ForoIaServicio` lee el tema guardado, quita correos y números largos (`LimpiezaConsulta`) y envía **solo el título y el texto** a un `GeneradorRespuesta`. Nunca se envía el autor.
3. La espera máxima es `app.foro.ia.plazo-segundos` (20 por defecto). La espera no mantiene una transacción abierta.
4. Si responde, se guarda con `generada_ia = true` y `autor_id = NULL` (`ForoIaRepository`). Si falla, no hay proveedor o se pasa del plazo, el tema queda publicado y la pantalla muestra el aviso «La respuesta automática no está disponible».
5. Un tema rechazado por validación o por el cupo de 5 diarios no llega a la IA, porque `publicarTema` lanza la excepción antes.

## Configuración

| Variable | Uso |
| --- | --- |
| `FORO_IA_CLAVE` | Clave del proveedor. En Render se define en el panel del servicio (`render.yaml` la declara con `sync: false`). Nunca se sube al repositorio. |
| `FORO_IA_MODELO` | Modelo de Gemini. Docker Compose, el arranque local de PowerShell y el Blueprint de Render usan `gemini-3.5-flash-lite` por defecto. |
| `app.foro.ia.plazo-segundos` | Plazo máximo de espera (20). |

## Proveedor: Gemini (Google AI Studio)

`GeneradorGemini` se activa solo si existe `FORO_IA_CLAVE`. Sin clave el foro funciona y muestra «respuesta no disponible».

1. En Google AI Studio (aistudio.google.com) crear una clave de API (plan gratuito).
2. En local, guardar `FORO_IA_CLAVE` en `.env` y aplicar el cambio con `docker compose up -d`. Para elegir otro modelo, cambiar `FORO_IA_MODELO` en ese mismo archivo.
3. En un servicio existente de Render, agregar la clave desde **Environment** del servicio web y desplegar. El Blueprint configura el modelo y solo solicita la clave durante la creación inicial.
4. Publicar un tema nuevo para verificar la respuesta automática y ejecutar las 15 preguntas de [pruebas-ia-foro-v2.md](pruebas-ia-foro-v2.md) para registrar cómo responde.

Notas:

- El plan gratuito tiene límites de peticiones por minuto y por día (se ven en AI Studio). Si se superan, Gemini responde 429 y el foro muestra el aviso de «no disponible».
- Revisar los términos de Google para el plan gratuito: normalmente el contenido enviado puede usarse para mejorar sus productos. Por eso solo se envían título y texto, ya sin correos ni teléfonos, y no se debe pedir a las personas que escriban datos personales en el foro.
- Para cambiar de proveedor, crear otra clase que implemente `GeneradorRespuesta` y quitar la clave de este.

## Pruebas

- `LimpiezaConsultaTest` y `GeneradorGeminiTest` (unitarias).
- `ForoIaIT`, con `GeneradorRespuestaFalso`: respuesta guardada y etiquetada, fallo, demora, respuesta vacía, recorte a 2000 caracteres, datos personales, cupo y duplicados.
- `./mvnw -Dit.test=ForoIT,ForoIaIT verify`
