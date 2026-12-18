# Cómo activar la IA del foro en tu computadora

## Antes de empezar

- Tener instalados Git y Docker Desktop (abierto y encendido).
- Tener el proyecto clonado.
- Usar una cuenta de Google para crear la clave.

## 1. Actualiza el proyecto

Abre PowerShell dentro de la carpeta del proyecto:

```powershell
git checkout Develop
git pull
```

## 2. Crea tu clave de Gemini

1. Entra a <https://aistudio.google.com/apikey>.
2. Crea una clave de API y cópiala.
3. No actives la facturación, para quedarte en el plan gratuito.

## 3. Configura el archivo `.env`

```powershell
if (-not (Test-Path .env)) { Copy-Item .env.example .env }
notepad .env
```

En el **Bloc de notas** (no en PowerShell), completa estas líneas. Si no existen, agrégalas al final:

```
FORO_IA_CLAVE=AQ.Ab8RN6I8HGDJ0jdpiNliXELtq9HkYU2QHyEfEzNgxpMNL9U-Mw
FORO_IA_MODELO=gemini-3.5-flash-lite
```

Sin comillas. Guarda con `Ctrl + S`.

## 4. Inicia la aplicación

```powershell
docker compose up -d --build
```

Abre <http://localhost:8081> (o el `APP_PUERTO` que tengas en `.env`) y publica un **tema nuevo** en el foro.

## Si la IA no responde

Revisa los mensajes de la aplicación:

```powershell
docker compose logs app
```

| Mensaje | Qué revisar |
| --- | --- |
| No hay un proveedor de IA | La clave no está en `.env` |
| Falta configurar FORO_IA_MODELO | El modelo está vacío o mal escrito |
| Código 400 o 403 | La clave es inválida o no tiene permiso |
| Código 404 | El nombre del modelo no existe |
| Código 429 | Se alcanzó el límite gratuito |

Si cambias el `.env`, vuelve a ejecutar `docker compose up -d`.

## Cuidado

- No subas el `.env` a Git ni compartas tu clave en chats o capturas.
- No escribas datos personales en el foro: en el plan gratuito Google puede usar el contenido para mejorar sus productos.
