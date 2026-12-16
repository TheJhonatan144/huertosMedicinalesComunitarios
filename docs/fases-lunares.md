# Fases lunares interactivas (V2)

Responsable: Jhonatan Torres. Cubre HU-043, HU-044, RF-LUN-01 y RF-LUN-02.

## Qué hace

- Página pública `/fases-lunares`, enlazada desde el menú y el pie de página.
- Calendario mensual con el ícono de la fase de cada día, el día de hoy resaltado y flechas para cambiar de mes.
- Al elegir un día se muestra su detalle: la luna dibujada, el nombre de la fase, el porcentaje iluminado, la edad lunar y la próxima fase. Se resaltan las labores tradicionales de ese periodo.
- Un deslizador recorre el ciclo completo y anima la sombra; el botón «Reproducir ciclo» lo recorre solo.

## Cómo se calcula

El cálculo se hace dentro de la aplicación, sin servicios externos (`lunar.dominio.CalculadoraLunar`):

- Luna nueva de referencia: 6 de enero de 2000, 18:14 UTC.
- Ciclo sinódico medio: 29,530588853 días.
- Fracción del ciclo = (instante − referencia) / ciclo, reducida a [0, 1).
- Porcentaje iluminado = (1 − cos 2πf) / 2.
- Las cuatro fases principales (nueva, cuarto creciente, llena, cuarto menguante) se marcan en el único día de Ecuador (America/Guayaquil) que contiene su instante medio; los demás días muestran la fase intermedia según la fracción al mediodía.

Como es el ciclo medio, la fecha puede diferir hasta en un día de la fase real. Las pruebas lo verifican contra el almanaque del USNO (ver más abajo).

## Labores tradicionales

- Los textos están en `src/main/resources/lunar/labores-lunares.yml`, nunca en la plantilla.
- Cada labor lleva su propia fuente (autor, año y página) y, si corresponde, el tipo de actividad del huerto con el que se registra (`TipoActividad`: abonado orgánico, siembra, cosecha o mantenimiento). Una labor sin fuente válida no se muestra.
- Cada periodo tiene un estado. Todos están en `PENDIENTE` hasta acordarlos con Camila.
- La página los presenta como saber tradicional, no como recomendación técnica comprobada.
- Fuentes: Mera Andrade et al. (2017), UNIANDES EPISTEME 4(1), p. 40, y Guerrero Portillo y Meneses Quelal (2024), Reciena 4(3), tabla 1, p. 47. No se encontró una publicación del MAG ni del INIAP sobre labores según la luna.
- Las tradiciones cambian según la región; por ejemplo, en Santa Elena se recoge la siembra en menguante (Balmaseda Espinosa et al., 2019).

## Exportar al calendario

- El botón «Agregar a mi calendario» descarga un archivo `.ics` con las lunas nuevas y llenas del mes visible, como eventos de día completo. Lo abren Google Calendar, Outlook y el calendario del celular.
- Cada evento trae en su descripción las labores tradicionales del periodo, el aviso y las fuentes.
- Usa la misma ruta pública con un parámetro: `/fases-lunares?mes=2026-12&formato=ics`. Así no hubo que tocar la configuración de seguridad.

## Accesibilidad

- Teclado en el calendario: flechas (±1 día, ±1 semana), Inicio/Fin dentro de la semana, Enter o Espacio para elegir. Al salir del mes se carga el mes vecino con el foco en el día.
- Panel con región `aria-live` que anuncia la fase y el porcentaje.
- Con `prefers-reduced-motion` no hay transiciones ni animación de la sombra, y el botón «Reproducir ciclo» se oculta.
- Funciona sin JavaScript: cada día es un enlace normal.

## Vocabulario shuar (observación de la docente)

- Solo dentro de esta página: la fase de hoy lleva «nantu» (luna) y, al final, el bloque «Palabras shuar del cielo y del huerto» muestra 14 palabras con su página.
- Las palabras están en `src/main/resources/lunar/vocabulario-shuar.yml`, no en la plantilla. Cada una lleva clave, español, categoría y página impresa del *Chicham nekátai – Diccionario ilustrado shuar* (UNICEF, DINEIB, EIBAMAZ, 2008). Páginas revisadas a mano el 12/12/2026.
- Sin página o sin fuente, el término no se muestra (misma regla que RN-IDI-01). Si falta la palabra de una clave, la página muestra solo el español.
- Cada palabra shuar va con `lang="jiv"` para que los lectores de pantalla la identifiquen.
- El menú, los títulos generales y el glosario son de Camila (HU-041, HU-042). Cuando exista su catálogo, estas entradas pueden pasar tal cual a su archivo; la página solo pide términos por clave.
- El diccionario no trae saberes sobre la luna ni calendarios de siembra, así que no sirve como fuente de labores.

## Diseño y animación

Desde el 16/12/2026 la página sigue la lámina «Calendario lunar» de «ALLPANA: propuesta visual profesional».

- Franja verde con la luna de hoy, el título «Calendario lunar» y la tarjeta «Próxima luna llena» con los días que faltan.
- Tarjeta nocturna con la fase de hoy, la labor tradicional de hoy y las ocho fases del ciclo en curso, cada una con su fecha y su periodo.
- «Registrar …» abre `/gestor/actividades/nueva`. Lo ven las visitas (se les pide iniciar sesión) y el gestor de huerto, no los demás roles. El formulario no llega con el tipo ya elegido.
- Calendario en tarjeta crema: hoy en verde y las fases principales en amarillo, con su nombre corto.
- Detalle del día con iluminación, edad de la luna, próxima fase principal, deslizador y «Reproducir ciclo».
- Labores de los cuatro periodos siempre visibles, con las fuentes numeradas al final. Se resalta el periodo del día elegido.
- Palabras shuar en cuadrícula, con la página del diccionario.
- La fase de hoy lleva la fecha de hoy en la franja de fases; las demás, el día en que les toca según el ciclo medio.
- Tipografías Lilita One y Nunito, y el adorno `img/juego/hojas.svg`: son los mismos archivos del tema general de la rama de Mayerli. La barra de madera, el fondo y el pie los pone ese tema, no esta página.
- Con `prefers-reduced-motion` se apagan todas las animaciones y transiciones de la página.

## Pruebas

- `CalculadoraLunarTest`: 14 fechas del almanaque del USNO («Dates of Primary Phases of the Moon», 2026 y 2027), con margen de ±1 día, más casos de borde del cálculo.
- `DibujoLunaTest`: trazado SVG de la parte iluminada.
- `FasesLunaresServicioTest`: armado del calendario, día de hoy, límites de meses, lectura de labores con fuente y tipo de actividad, lunas nuevas y llenas del mes, ciclo de hoy, próxima luna llena y labor de hoy.
- `CalendarioIcsTest`: eventos de día completo, labores y fuentes en la descripción, líneas de máximo 75 octetos y escape de caracteres.
- `FasesLunaresPaginaTest`: la página es pública, renderiza el calendario, el panel, el deslizador, la fuente y el enlace del menú, y tolera parámetros inválidos.

## Guion de demostración (fases lunares)

1. Sin iniciar sesión, abrir el menú y pulsar «Fases lunares». Se ve el mes actual con el día de hoy marcado y el panel abierto en hoy.
1b. Mostrar la próxima luna llena, la labor de hoy y las ocho fases del ciclo con sus fechas.
2. Pulsar la flecha «Mes siguiente» y luego «Ir a hoy» para mostrar la navegación.
3. Volver a diciembre de 2026 y elegir el 24. El panel muestra «Luna llena» y 100 % iluminada. Comparar con el almanaque: luna llena el 24 de diciembre de 2026, 01:28 UTC.
4. Elegir el 9 de diciembre: «Luna nueva», 0 % iluminada (almanaque: 9 de diciembre, 00:52 UTC).
5. Mover el deslizador de un extremo a otro: la sombra avanza, cambian el nombre y el porcentaje, y aparece «Volver al día elegido».
6. Pulsar «Reproducir ciclo» para recorrer el ciclo y luego pausar.
7. Solo con teclado: Tab hasta el calendario, mover con las flechas y elegir con Enter. Pasar del último día del mes con la flecha derecha para mostrar que carga el mes siguiente.
8. Mostrar la sección de labores: el aviso de saber tradicional, las fuentes numeradas, la etiqueta «Se registra como …» y la marca «Texto en revisión por el equipo». Ahora menguante también tiene labores.
8b. Pulsar «Agregar a mi calendario» y abrir el archivo en el calendario del celular o de Google.
9. Opcional: activar «Reducir movimiento» en el sistema y recargar. Ya no hay animación y el botón «Reproducir ciclo» desaparece.
