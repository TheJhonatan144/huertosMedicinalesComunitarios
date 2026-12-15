package ec.edu.epn.huertos.gamificacion.dominio;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

/**
 * Días consecutivos con un riego aprobado (RN-GAM-04). Se cuenta con la fecha de la actividad, no con la de la
 * aprobación, y un día sin riego aprobado reinicia la cuenta. La racha actual sigue viva si el último riego fue
 * hoy o ayer: hoy todavía puede registrarse y aprobarse.
 */
public record Racha(int actual, int mejor) {

    /** Días seguidos que activan el bono propuesto en RF-GAM-10. */
    public static final int DIAS_PARA_BONO = 7;
    /** Puntos comunitarios del bono (valor propuesto, una sola vez por comunidad). */
    public static final int BONO_PUNTOS = 15;

    public static Racha calcular(Collection<LocalDate> diasConRiego, LocalDate hoy) {
        List<LocalDate> dias = diasConRiego.stream().distinct().sorted().toList();
        int mejor = 0;
        int seguidos = 0;
        LocalDate anterior = null;
        for (LocalDate dia : dias) {
            seguidos = anterior != null && anterior.plusDays(1).equals(dia) ? seguidos + 1 : 1;
            mejor = Math.max(mejor, seguidos);
            anterior = dia;
        }
        boolean viva = anterior != null && !anterior.isBefore(hoy.minusDays(1));
        return new Racha(viva ? seguidos : 0, mejor);
    }

    public boolean mereceBono() {
        return mejor >= DIAS_PARA_BONO;
    }

    /** Días que faltan para completar la racha del bono; cero si ya alcanzó el máximo. */
    public int faltanParaBono() {
        return Math.max(0, DIAS_PARA_BONO - actual);
    }
}
