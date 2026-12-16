# Integración de las historias de Ariel en el foro

**Alcance:** HU-047, HU-048, HU-049 y RN-FOR-01. La rama de Ariel trae un foro funcional con una publicación mínima de temas. Las tablas y rutas sirven como propuesta de integración para Dylan.

## Probar en la aplicación

- Abrir `/foro` para buscar temas públicos. Una cuenta con sesión puede publicar, responder y reportar temas o respuestas.
- Abrir `/revision/foro` con el rol `ADMIN_MINISTERIO_SALUD` para consultar reportes, ocultar, restaurar y revisar el historial.
- `mvnw.cmd -Dit.test=ForoIT,RecorridoPrincipalIT verify` ejecuta los casos del foro y el recorrido V1, además de la suite rápida. Requiere Docker para Testcontainers o un [PostgreSQL de prueba desechable](../src/test/README.md#integración-aislada). Las mismas opciones funcionan con `./mvnw` fuera de Windows.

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

## Puntos de integración con Dylan

1. Revisar la [migración del foro](../src/main/resources/db/migration/V2026121502__foro_ariel.sql) y reutilizar sus tablas, claves y visibilidad. Si se necesita modificar el esquema después de aplicarla, añadir una migración posterior.
2. Conservar `ForoServicio.publicarTema` como entrada de escritura. Invocar el generador después de que confirme el guardado. Si el método se llama dentro de otra transacción, diferir el llamado hasta que esa transacción confirme. Un rechazo por cupo o validación no debe iniciar una consulta a la IA.
3. Persistir la respuesta automática con `generada_ia = true` y `autor_id = NULL`. El hilo ya distingue esas filas y coloca la respuesta automática antes de las humanas. Queda por conectar el generador, gestionar el plazo de 20 segundos y mostrar el aviso si falla.
4. Antes de habilitar el proveedor, verificar con datos sintéticos que los datos del perfil y los datos personales escritos en la consulta no salen de la aplicación, como exige RNF-IA-01.

Para comprobar el módulo integrado, ejecutar FOR-01 a FOR-10 del [plan de pruebas](plan-pruebas-v2.md), comparar el comportamiento de los accesos directos con el listado y la búsqueda y ejecutar la carrera de dos publicaciones cuando queda un solo cupo. Cuando estén listos el proveedor, su advertencia y la identificación visual de respuestas generadas, ejecutar las [15 preguntas](pruebas-ia-foro-v2.md).

## Orden de migración para V2

Eliana usa `2026121501` para retos, racha e insignias. El foro pasa a `2026121502` antes del primer despliegue conjunto. Para un entorno que parte de Develop, aplicar la migración de Eliana antes que la del foro o desplegar ambas en la misma versión. Si un entorno de pruebas desechable ya ejecutó la antigua `2026121501__foro_ariel.sql`, usar un esquema nuevo. Si hay un entorno persistente con esa versión aplicada, acordar la transición con Dylan antes de desplegar.
