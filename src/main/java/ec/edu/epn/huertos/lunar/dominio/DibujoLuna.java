package ec.edu.epn.huertos.lunar.dominio;

import java.util.Locale;

/**
 * Trazo SVG de la parte iluminada de la luna. El disco oscuro se dibuja aparte y este trazo lo
 * cubre: el borde exterior es medio círculo y la línea de sombra (terminador) es media elipse.
 *
 * <p>Se usa la vista habitual en los calendarios: en creciente se ilumina el lado derecho. El
 * archivo js/fases-lunares.js repite esta misma fórmula para animar el control deslizante.
 */
public final class DibujoLuna {

    private DibujoLuna() {}

    public static String trazoIluminado(double fraccion, double centro, double radio) {
        double f = fraccion - Math.floor(fraccion);
        boolean creciente = f < 0.5;
        double k = Math.cos(2 * Math.PI * f);
        double rx = Math.abs(k) * radio;
        int bordeSweep = creciente ? 1 : 0;
        int sombraSweep = (creciente == (k <= 0)) ? 1 : 0;
        return String.format(
                Locale.ROOT,
                "M%.2f %.2f A%.2f %.2f 0 0 %d %.2f %.2f A%.2f %.2f 0 0 %d %.2f %.2f Z",
                centro, centro - radio,
                radio, radio, bordeSweep, centro, centro + radio,
                rx, radio, sombraSweep, centro, centro - radio);
    }
}
