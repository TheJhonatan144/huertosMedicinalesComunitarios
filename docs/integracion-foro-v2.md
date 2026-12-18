# Integración del foro de Allpana V2

El foro integrado reúne HU-045 a HU-049 y RN-FOR-01. Las historias de Ariel resuelven respuestas, moderación, búsqueda y cupo. La integración de Dylan conecta la respuesta de IA al tema ya guardado. [Arquitectura](arquitectura.md#publicación-y-respuesta-automática-del-foro) · [Reprueba local](informe-pruebas-v2.md).

## Probar en la aplicación

- Abrir `/foro` para buscar temas públicos. Una cuenta con sesión puede publicar, responder y reportar temas o respuestas.
- Abrir `/revision/foro` con el rol `ADMIN_MINISTERIO_SALUD` para consultar reportes, ocultar, restaurar y revisar el historial.
- `.\mvnw.cmd "-Dit.test=ForoIT,ForoIaIT,RecorridoPrincipalIT" verify` ejecuta los casos del foro y el recorrido V1, además de la suite rápida. Requiere Docker para Testcontainers o un [PostgreSQL de prueba desechable](../src/test/README.md#integración-aislada). Las mismas opciones funcionan con `./mvnw` fuera de Windows.

## Datos y permisos compartidos

| Elemento | Campos o comportamiento que necesita la integración |
| --- | --- |
| Tema | `foro_tema` guarda identidad, autor de cuenta, título, texto, fecha de creación y visibilidad. El listado normal y el acceso directo aplican visibilidad en el servidor. |
| Respuesta | `foro_respuesta` guarda identidad, tema, fecha, texto, autor cuando es humana, indicador de IA y visibilidad propia. Una respuesta de un tema oculto queda fuera de toda lectura ordinaria. |
| Reporte de Ariel | Referencia a exactamente un tema o una respuesta, motivo, cuenta informante y fecha. Impedir que un visitante o una cuenta ordinaria reporte contenido que ya no puede ver. |
| Decisión de Ariel | Reporte asociado, acción de ocultar o restaurar, fecha y cuenta revisora. Conservar historial y actualizar el estado del contenido en la misma transacción. |
| Autorización | `UsuarioAutenticado` aporta la cuenta desde la sesión. `SeguridadConfig` protege `/revision/**` con `ADMIN_MINISTERIO_SALUD` y el servicio vuelve a comprobar ese rol en la bandeja y al ejecutar decisiones. |

## Comportamiento por historia

- **HU-047.** `ForoServicio.responder` valida entre 2 y 2000 caracteres de texto, sesión y visibilidad del tema. La respuesta humana se añade al hilo y el navegador la muestra como texto.
- **HU-048.** Se puede reportar un tema o una respuesta visible con un motivo de hasta 500 caracteres. Un motivo inválido devuelve el hilo con el formulario correspondiente abierto, su mensaje y el texto ingresado. El revisor ve el contenido y el historial. Ocultar un tema lo retira del detalle, el listado y la búsqueda e impide nuevas respuestas. Restaurarlo conserva el estado de las respuestas. La visibilidad y la decisión se guardan juntas. Repetir una decisión que ya se aplicó no duplica el historial.
- **HU-049.** La búsqueda exige que aparezcan todas las palabras. Admite coincidencias parciales en el título o el cuerpo, ignora mayúsculas y conserva las tildes. Los resultados son visibles, paginados y ordenados por fecha descendente e ID.
- **RN-FOR-01.** `ForoServicio.publicarTema` valida el título y la consulta, bloquea la cuenta en la transacción para serializar publicaciones y permite cinco temas por día, incluidos los ocultos. El día usa `Fechas.ZONA` (`America/Guayaquil`). El método devuelve el ID después del guardado si se llama desde el controlador sin una transacción exterior.

## Contrato del generador integrado

1. Revisar la [migración del foro](../src/main/resources/db/migration/V2026121501__foro_ariel.sql) y reutilizar sus tablas, claves y visibilidad. Si se necesita modificar el esquema después de aplicarla, añadir una migración posterior.
2. `ForoController` invoca a `ForoServicio.publicarTema` para confirmar el guardado y luego llama al generador. Un rechazo por cupo o validación devuelve el formulario y mantiene el proveedor fuera de la operación. En título o consulta inválidos, el aviso se vincula a su campo.
3. `ForoIaServicio` guarda la respuesta automática con `generada_ia = true` y `autor_id = NULL`. Usa el plazo configurado, de 20 s por defecto. Ante fallo o ausencia de proveedor, se conserva el hilo y se muestra el aviso de indisponibilidad. [Configuración del generador](foro-ia-v2.md).
4. El generador recibe solo el título y texto filtrados. El ensayo con un proveedor simulado verifica exclusión del perfil y la limpieza de patrones reconocidos. La validación de RNF-IA-01 con Gemini real queda pendiente.

Para comprobar el módulo integrado, ejecutar los casos FOR del [plan de pruebas](plan-pruebas-v2.md). El corte local registró resultados de `ForoIT`, `ForoIaIT`, búsqueda, moderación y formularios en Chrome. Quedan las [15 preguntas](pruebas-ia-foro-v2.md) en un entorno de evaluación con proveedor activo.

## Orden de migración para V2

En Develop el foro usa `2026121501` y los retos, la racha y las insignias usan `2026121502`. Se conserva esa numeración porque ya está aplicada en las bases que parten de Develop; las versiones deben ser únicas para que Flyway pueda arrancar. Si un entorno de pruebas desechable ejecutó la numeración anterior de esta rama (retos en `2026121501` y foro en `2026121502`), usar un esquema nuevo.
