# Fases lunares interactivas (V2)

Responsable: Jhonatan Torres. Cubre HU-043, HU-044, RF-LUN-01 y RF-LUN-02.

## Qué hace

- Página pública `/fases-lunares`, enlazada desde el menú y el pie de página.
- Calendario mensual con el ícono de la fase de cada día, el día de hoy resaltado y flechas para cambiar de mes.
- Al elegir un día se abre un panel con la luna dibujada, el nombre de la fase, el porcentaje iluminado, la edad lunar y las labores sugeridas por el saber tradicional.
- Un deslizador recorre el ciclo completo y anima la sombra; el botón «Reproducir» lo recorre solo.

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
- Cada periodo lleva su fuente y un estado. Todos están en `PENDIENTE` hasta acordarlos con Camila.
- La página los presenta como saber tradicional, no como recomendación técnica comprobada.
- Menguante no tiene labores todavía: no se encontró una fuente citable. La página lo dice en lugar de inventar un texto.

## Accesibilidad

- Teclado en el calendario: flechas (±1 día, ±1 semana), Inicio/Fin dentro de la semana, Enter o Espacio para elegir. Al salir del mes se carga el mes vecino con el foco en el día.
- Panel con región `aria-live` que anuncia la fase y el porcentaje.
- Con `prefers-reduced-motion` no hay transiciones ni animación de la sombra, y el botón «Reproducir» se oculta.
- Funciona sin JavaScript: cada día es un enlace normal.

## Pruebas

- `CalculadoraLunarTest`: 14 fechas del almanaque del USNO («Dates of Primary Phases of the Moon», 2026 y 2027), con margen de ±1 día, más casos de borde del cálculo.
- `DibujoLunaTest`: trazado SVG de la parte iluminada.
- `FasesLunaresServicioTest`: armado del calendario, día de hoy, límites de meses y lectura de labores.
- `FasesLunaresPaginaTest`: la página es pública, renderiza el calendario, el panel, el deslizador, la fuente y el enlace del menú, y tolera parámetros inválidos.

## Guion de demostración (fases lunares)

1. Sin iniciar sesión, abrir el menú y pulsar «Fases lunares». Se ve el mes actual con el día de hoy marcado y el panel abierto en hoy.
2. Pulsar la flecha «Mes siguiente» y luego «Ir a hoy» para mostrar la navegación.
3. Volver a diciembre de 2026 y elegir el 24. El panel muestra «Luna llena» y 100 % iluminada. Comparar con el almanaque: luna llena el 24 de diciembre de 2026, 01:28 UTC.
4. Elegir el 9 de diciembre: «Luna nueva», 0 % iluminada (almanaque: 9 de diciembre, 00:52 UTC).
5. Mover el deslizador de un extremo a otro: la sombra avanza, cambian el nombre y el porcentaje, y aparece «Volver al día elegido».
6. Pulsar «Reproducir» para recorrer el ciclo y luego pausar.
7. Solo con teclado: Tab hasta el calendario, mover con las flechas y elegir con Enter. Pasar del último día del mes con la flecha derecha para mostrar que carga el mes siguiente.
8. Mostrar la sección de labores: el aviso de saber tradicional, la fuente citada y la marca «Texto en revisión por el equipo». En menguante se ve el mensaje de que aún no hay labores con fuente.
9. Opcional: activar «Reducir movimiento» en el sistema y recargar. Ya no hay animación y el botón «Reproducir» desaparece.
