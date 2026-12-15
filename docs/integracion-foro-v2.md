# Integración de las historias de Ariel en el foro

**Alcance:** HU-047, HU-048, HU-049 y RN-FOR-01. Propuesta para acordar con Dylan antes de fijar tablas y rutas.

## Datos y permisos compartidos

| Elemento | Campos o comportamiento que necesita la integración |
| --- | --- |
| Tema de Dylan | Identidad, autor de cuenta, título, texto, fecha de creación y visibilidad. El listado normal y el acceso directo aplican visibilidad también en el servidor. |
| Respuesta de Dylan | Identidad, tema, fecha, texto, autor cuando es humana, indicador de IA y visibilidad propia. Una respuesta de un tema oculto queda fuera de toda lectura ordinaria. |
| Reporte de Ariel | Referencia a exactamente un tema o una respuesta, motivo, cuenta informante y fecha. Impedir que un visitante o una cuenta ordinaria reporte contenido que ya no puede ver. |
| Decisión de Ariel | Reporte asociado, acción de ocultar o restaurar, fecha y cuenta revisora. Conservar historial y actualizar el estado del contenido en la misma transacción. |
| Autorización | Reutilizar `UsuarioAutenticado` para obtener la cuenta de la sesión. `SeguridadConfig` ya exige `ADMIN_MINISTERIO_SALUD` en `/revision/**`. La propuesta es ubicar allí la bandeja y aplicar ese permiso también al ejecutar cada decisión. Confirmar con Dylan ese acceso a contenido oculto. |

## Comportamiento por historia

- **HU-047.** Añadir el formulario al detalle que entrega Dylan. Validar entre 2 y 2000 caracteres y rechazar entradas en blanco. En el servidor, verificar sesión y visibilidad del tema antes de persistir. Mostrar la respuesta al final del hilo y guardar la salida del usuario como texto.
- **HU-048.** Añadir «Reportar» a temas y respuestas visibles. La bandeja muestra el contenido, el motivo, cuándo se reportó y las decisiones registradas. Ocultar un tema lo retira de detalle, listado y búsqueda y también impide nuevas respuestas. Restaurarlo conserva el estado previo de cada respuesta. Registrar la decisión en el mismo guardado que el cambio de estado.
- **HU-049.** Incorporar la consulta al listado público. Aplicar la visibilidad antes de buscar sobre título y cuerpo con parámetros de consulta, ordenar por fecha descendente y usar ID como desempate. Mantener el término en el formulario y dar una salida explícita si no hay coincidencias. Confirmar el tratamiento de mayúsculas, tildes y múltiples palabras con el analista.
- **RN-FOR-01.** Validar los campos antes de contar el cupo. Dentro de la transacción de creación, serializar las publicaciones por autor, contar los temas publicados en su día e impedir el guardado a partir del sexto. Contar también los que fueron ocultados. Invocar al generador después de confirmar el guardado. La propuesta es reutilizar `Fechas.ZONA` (`America/Guayaquil`) en la consulta, el límite y las pruebas. La zona del foro queda por acordar.

## Puntos de integración con Dylan

Cerrar primero nombres y claves de tablas, representación de visibilidad, permiso del revisor, rutas y nombres del siguiente conjunto de migraciones. Acordar dónde se integra la validación del cupo y dónde se invoca el generador después del guardado. Antes de habilitar el proveedor, verificar con datos sintéticos que los datos del perfil y los datos personales escritos en la pregunta no salen de la aplicación, como exige RNF-IA-01.

Para comprobar el módulo integrado, ejecutar FOR-01 a FOR-10 del [plan de pruebas](plan-pruebas-v2.md), comparar el comportamiento de los accesos directos con el listado y la búsqueda y ejecutar la carrera de dos publicaciones cuando queda un solo cupo. Cuando estén listos el proveedor, su advertencia y la identificación visual de respuestas generadas, ejecutar las [15 preguntas](pruebas-ia-foro-v2.md).
