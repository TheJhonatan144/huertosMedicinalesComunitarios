package ec.edu.epn.huertos.lunar.dominio;

import java.time.LocalDate;

/**
 * Situación de la luna en un día del calendario (hora de Ecuador).
 *
 * @param fecha día consultado
 * @param fraccion posición en el ciclo al mediodía: 0 luna nueva, 0.5 luna llena
 * @param edadDias días transcurridos desde la última luna nueva media
 * @param iluminacion fracción iluminada del disco, entre 0 y 1
 * @param fase fase que se muestra ese día
 */
public record EstadoLunar(
        LocalDate fecha, double fraccion, double edadDias, double iluminacion, FaseLunar fase) {

    public int porcentajeIluminado() {
        return (int) Math.round(iluminacion * 100);
    }
}
