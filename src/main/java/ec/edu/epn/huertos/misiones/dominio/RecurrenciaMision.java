package ec.edu.epn.huertos.misiones.dominio;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;

/**
 * Cada cuánto vuelve a abrirse un reto. El periodo lo identifica su primer día; el día termina a las
 * 23:59 de Ecuador, la semana el domingo y el mes su último día (RN-GAM-03).
 */
public enum RecurrenciaMision {
    UNICA, DIARIA, SEMANAL, MENSUAL;

    /** Periodo fijo de las misiones que se hacen una sola vez. */
    public static final LocalDate PERIODO_UNICO = LocalDate.of(2000, 1, 1);

    public boolean periodica() {
        return this != UNICA;
    }

    /** Primer día del periodo que contiene la fecha. */
    public LocalDate inicioPeriodo(LocalDate fecha) {
        return switch (this) {
            case UNICA -> PERIODO_UNICO;
            case DIARIA -> fecha;
            case SEMANAL -> fecha.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
            case MENSUAL -> fecha.withDayOfMonth(1);
        };
    }

    /** Último día del periodo que contiene la fecha. */
    public LocalDate finPeriodo(LocalDate fecha) {
        return switch (this) {
            case UNICA -> LocalDate.MAX;
            case DIARIA -> fecha;
            case SEMANAL -> fecha.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY));
            case MENSUAL -> fecha.with(TemporalAdjusters.lastDayOfMonth());
        };
    }

    /** Primer día del periodo siguiente al que contiene la fecha. */
    public LocalDate siguientePeriodo(LocalDate fecha) {
        return finPeriodo(fecha).plusDays(1);
    }
}
