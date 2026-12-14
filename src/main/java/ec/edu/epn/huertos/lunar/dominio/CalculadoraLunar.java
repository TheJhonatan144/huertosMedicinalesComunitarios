package ec.edu.epn.huertos.lunar.dominio;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;

/**
 * Calcula la fase lunar dentro de la aplicación, sin servicios externos.
 *
 * <p>Usa el ciclo sinódico medio a partir de una luna nueva de referencia. Es un modelo de fase
 * media: la luna real se adelanta o atrasa hasta unas 14 horas respecto de él, por eso las pruebas
 * admiten un día de diferencia frente al almanaque.
 */
public final class CalculadoraLunar {

    /** Luna nueva de referencia: 6 de enero de 2000, 18:14 UTC. */
    public static final Instant LUNA_NUEVA_REFERENCIA = Instant.parse("2000-01-06T18:14:00Z");

    /** Duración media del ciclo sinódico en días. */
    public static final double CICLO_DIAS = 29.530588853;

    /** Hora de Ecuador continental. */
    public static final ZoneId ZONA_ECUADOR = ZoneId.of("America/Guayaquil");

    private static final double MILIS_POR_DIA = 86_400_000d;
    private static final FaseLunar[] FASES = FaseLunar.values();

    private CalculadoraLunar() {}

    /** Posición en el ciclo, entre 0 (incluido) y 1 (excluido). */
    public static double fraccion(Instant instante) {
        double dias =
                Duration.between(LUNA_NUEVA_REFERENCIA, instante).toMillis() / MILIS_POR_DIA;
        return normalizar(dias / CICLO_DIAS);
    }

    /** Fracción iluminada del disco para una posición del ciclo (0 nueva, 1 llena). */
    public static double iluminacion(double fraccion) {
        return (1 - Math.cos(2 * Math.PI * normalizar(fraccion))) / 2;
    }

    /** Fase más cercana a una posición del ciclo; la usa el control deslizante. */
    public static FaseLunar faseAproximada(double fraccion) {
        return FASES[(int) Math.floor(normalizar(fraccion) * 8 + 0.5) % 8];
    }

    /**
     * Estado de un día. Una fase principal se asigna al día (en hora de Ecuador) en que ocurre su
     * instante, igual que en un almanaque; los demás días reciben la fase intermedia.
     */
    public static EstadoLunar estadoDelDia(LocalDate dia) {
        Instant inicio = dia.atStartOfDay(ZONA_ECUADOR).toInstant();
        Instant fin = dia.plusDays(1).atStartOfDay(ZONA_ECUADOR).toInstant();
        double alMediodia = fraccion(dia.atTime(LocalTime.NOON).atZone(ZONA_ECUADOR).toInstant());
        return new EstadoLunar(
                dia,
                alMediodia,
                alMediodia * CICLO_DIAS,
                iluminacion(alMediodia),
                faseDelIntervalo(inicio, fin, alMediodia));
    }

    /** Instante medio de la primera fase principal indicada que ocurre en o después de {@code desde}. */
    public static Instant proximaFase(FaseLunar principal, Instant desde) {
        double ciclos =
                Duration.between(LUNA_NUEVA_REFERENCIA, desde).toMillis()
                        / MILIS_POR_DIA
                        / CICLO_DIAS;
        double n = Math.ceil(ciclos - principal.posicionEnCiclo());
        double dias = (n + principal.posicionEnCiclo()) * CICLO_DIAS;
        return LUNA_NUEVA_REFERENCIA.plusMillis(Math.round(dias * MILIS_POR_DIA));
    }

    private static FaseLunar faseDelIntervalo(Instant inicio, Instant fin, double alMediodia) {
        double desde = fraccion(inicio);
        double avance = Duration.between(inicio, fin).toMillis() / MILIS_POR_DIA / CICLO_DIAS;
        for (FaseLunar fase : FASES) {
            if (fase.principal() && normalizar(fase.posicionEnCiclo() - desde) < avance) return fase;
        }
        if (alMediodia < 0.25) return FaseLunar.CRECIENTE;
        if (alMediodia < 0.5) return FaseLunar.GIBOSA_CRECIENTE;
        if (alMediodia < 0.75) return FaseLunar.GIBOSA_MENGUANTE;
        return FaseLunar.MENGUANTE;
    }

    private static double normalizar(double valor) {
        double resto = valor - Math.floor(valor);
        return resto >= 1 ? 0 : resto;
    }
}
