package ec.edu.epn.huertos.lunar.aplicacion;

import ec.edu.epn.huertos.lunar.dominio.CalculadoraLunar;
import ec.edu.epn.huertos.lunar.dominio.DibujoLuna;
import ec.edu.epn.huertos.lunar.dominio.EstadoLunar;
import ec.edu.epn.huertos.lunar.dominio.FaseLunar;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Calendario de fases lunares (RF-LUN-01) y detalle de un día (RF-LUN-02). No usa la base de
 * datos: SUPPORTS cumple la regla de servicios transaccionales sin abrir conexiones.
 */
@Service
@Transactional(propagation = Propagation.SUPPORTS, readOnly = true)
public class FasesLunaresServicio {

    public static final int ANIO_MINIMO = 1900;
    public static final int ANIO_MAXIMO = 2100;
    private static final Locale ES = Locale.forLanguageTag("es-EC");

    private final LaboresLunares labores;
    private final VocabularioShuar vocabulario;
    private final Clock reloj;

    public FasesLunaresServicio() {
        this(LaboresLunares.desdeClasspath(), VocabularioShuar.desdeClasspath(),
                Clock.system(CalculadoraLunar.ZONA_ECUADOR));
    }

    FasesLunaresServicio(LaboresLunares labores, Clock reloj) {
        this(labores, VocabularioShuar.desdeClasspath(), reloj);
    }

    FasesLunaresServicio(LaboresLunares labores, VocabularioShuar vocabulario, Clock reloj) {
        this.labores = labores;
        this.vocabulario = vocabulario;
        this.reloj = reloj;
    }

    public record Dia(
            EstadoLunar estado,
            boolean delMes,
            boolean hoy,
            String trazo,
            String fechaTexto,
            String etiqueta,
            String proxima) {}

    /** Una de las ocho fases del ciclo en curso, con el día en que cae. */
    public record FaseCiclo(FaseLunar fase, LocalDate fecha, String fechaTexto, boolean hoy) {}

    public record Calendario(
            YearMonth mes,
            String titulo,
            List<String> diasSemana,
            List<List<Dia>> semanas,
            YearMonth anterior,
            YearMonth siguiente,
            LocalDate hoy) {}

    public LocalDate hoy() {
        return LocalDate.now(reloj.withZone(CalculadoraLunar.ZONA_ECUADOR));
    }

    /** Mes pedido limitado al rango admitido; si falta, el mes en curso. */
    public YearMonth mesValido(YearMonth pedido) {
        if (pedido == null || pedido.getYear() < ANIO_MINIMO || pedido.getYear() > ANIO_MAXIMO)
            return YearMonth.from(hoy());
        return pedido;
    }

    public Calendario calendario(YearMonth pedido) {
        YearMonth mes = mesValido(pedido);
        LocalDate hoy = hoy();
        LocalDate primero = mes.atDay(1);
        LocalDate inicio = primero.minusDays(primero.getDayOfWeek().getValue() - 1L);
        List<List<Dia>> semanas = new ArrayList<>();
        for (LocalDate dia = inicio; !dia.isAfter(mes.atEndOfMonth()) || semanas.isEmpty(); ) {
            List<Dia> semana = new ArrayList<>(7);
            for (int i = 0; i < 7; i++, dia = dia.plusDays(1)) semana.add(dia(dia, mes, hoy));
            semanas.add(semana);
        }
        List<String> diasSemana = new ArrayList<>();
        for (DayOfWeek d : DayOfWeek.values()) diasSemana.add(d.getDisplayName(TextStyle.SHORT, ES));
        String nombreMes = mes.getMonth().getDisplayName(TextStyle.FULL_STANDALONE, ES);
        return new Calendario(
                mes,
                Character.toUpperCase(nombreMes.charAt(0)) + nombreMes.substring(1) + " " + mes.getYear(),
                diasSemana,
                semanas,
                mes.getYear() == ANIO_MINIMO && mes.getMonthValue() == 1 ? null : mes.minusMonths(1),
                mes.getYear() == ANIO_MAXIMO && mes.getMonthValue() == 12 ? null : mes.plusMonths(1),
                hoy);
    }

    /** Detalle del día elegido; si no se eligió ninguno, hoy cuando cae en el mes visible. */
    public EstadoLunar detalle(LocalDate elegido, YearMonth mes) {
        LocalDate dia = elegido;
        if (dia == null || dia.getYear() < ANIO_MINIMO || dia.getYear() > ANIO_MAXIMO) {
            LocalDate hoy = hoy();
            dia = YearMonth.from(hoy).equals(mes) ? hoy : mes.atDay(1);
        }
        return CalculadoraLunar.estadoDelDia(dia);
    }

    /** Fecha larga en español, por ejemplo «24 de diciembre de 2026». */
    public static String fechaLarga(LocalDate fecha) {
        return fecha.getDayOfMonth() + " de " + fecha.getMonth().getDisplayName(TextStyle.FULL, ES)
                + " de " + fecha.getYear();
    }

    /** Fecha con su día, por ejemplo «Jueves 24 de diciembre». */
    public static String fechaConDia(LocalDate fecha) {
        String dia = fecha.getDayOfWeek().getDisplayName(TextStyle.FULL, ES);
        return Character.toUpperCase(dia.charAt(0)) + dia.substring(1) + " " + diaYMes(fecha);
    }

    /** Día y mes, por ejemplo «24 de diciembre». */
    public static String diaYMes(LocalDate fecha) {
        return fecha.getDayOfMonth() + " de " + fecha.getMonth().getDisplayName(TextStyle.FULL, ES);
    }

    /** Las ocho fases del ciclo en curso. La fase de hoy lleva la fecha de hoy. */
    public List<FaseCiclo> cicloDeHoy() {
        LocalDate hoy = hoy();
        FaseLunar faseDeHoy = estadoDeHoy().fase();
        Instant finDeHoy = hoy.plusDays(1).atStartOfDay(CalculadoraLunar.ZONA_ECUADOR).toInstant();
        Duration ciclo = Duration.ofMillis(Math.round(CalculadoraLunar.CICLO_DIAS * 86_400_000d));
        Instant nueva = CalculadoraLunar.proximaFase(FaseLunar.NUEVA, finDeHoy.minus(ciclo));
        List<FaseCiclo> fases = new ArrayList<>();
        for (FaseLunar fase : FaseLunar.values()) {
            boolean esHoy = fase == faseDeHoy;
            LocalDate fecha = esHoy
                    ? hoy
                    : LocalDate.ofInstant(nueva.plus(ciclo.multipliedBy(fase.ordinal()).dividedBy(8)),
                            CalculadoraLunar.ZONA_ECUADOR);
            String mes = fecha.getMonth().getDisplayName(TextStyle.SHORT, ES).replace(".", "");
            fases.add(new FaseCiclo(
                    fase, fecha, (esHoy ? "hoy, " : "") + fecha.getDayOfMonth() + " " + mes, esHoy));
        }
        return fases;
    }

    /** Primera luna llena desde hoy, incluido hoy. */
    public EstadoLunar proximaLlena() {
        EstadoLunar estado = estadoDeHoy();
        while (estado.fase() != FaseLunar.LLENA)
            estado = CalculadoraLunar.estadoDelDia(estado.fecha().plusDays(1));
        return estado;
    }

    /** Cuánto falta para la próxima luna llena: «es hoy», «es mañana» o «faltan 8 días». */
    public String faltaParaLlena() {
        long dias = ChronoUnit.DAYS.between(hoy(), proximaLlena().fecha());
        return dias == 0 ? "es hoy" : dias == 1 ? "es mañana" : "faltan " + dias + " días";
    }

    /** Primera fase principal después del día indicado. */
    public EstadoLunar proximaPrincipal(LocalDate dia) {
        EstadoLunar estado = CalculadoraLunar.estadoDelDia(dia.plusDays(1));
        while (!estado.fase().principal())
            estado = CalculadoraLunar.estadoDelDia(estado.fecha().plusDays(1));
        return estado;
    }

    /** Próxima fase principal con su fecha, por ejemplo «Luna llena, 24 de diciembre». */
    public String textoProximaPrincipal(LocalDate dia) {
        EstadoLunar proxima = proximaPrincipal(dia);
        return proxima.fase().nombre() + ", " + cuando(proxima.fecha());
    }

    /** Resumen de una línea de la luna de hoy. */
    public String resumenDeHoy() {
        EstadoLunar hoy = estadoDeHoy();
        EstadoLunar proxima = proximaPrincipal(hoy.fecha());
        EstadoLunar llena = proximaLlena();
        StringBuilder texto = new StringBuilder()
                .append(hoy.porcentajeIluminado()).append(" % iluminada · periodo ")
                .append(hoy.fase().periodo().name().toLowerCase(Locale.ROOT));
        if (proxima.fase() != FaseLunar.LLENA)
            texto.append(" · ").append(conArticulo(proxima.fecha())).append(", ")
                    .append(proxima.fase().nombre().toLowerCase(ES));
        return texto.append(" · luna llena ").append(conArticulo(llena.fecha())).toString();
    }

    private String conArticulo(LocalDate fecha) {
        String cuando = cuando(fecha);
        return Character.isDigit(cuando.charAt(0)) ? "el " + cuando : cuando;
    }

    private String cuando(LocalDate fecha) {
        long dias = ChronoUnit.DAYS.between(hoy(), fecha);
        return dias == 0 ? "hoy" : dias == 1 ? "mañana" : diaYMes(fecha);
    }

    /** Labor del periodo de hoy, con preferencia por la que se registra como actividad; null si no hay. */
    public LaboresLunares.Labor laborDeHoy() {
        List<LaboresLunares.Labor> delPeriodo = labores.de(estadoDeHoy().fase().periodo()).labores();
        return delPeriodo.stream().filter(LaboresLunares.Labor::tieneActividad).findFirst()
                .orElse(delPeriodo.isEmpty() ? null : delPeriodo.getFirst());
    }

    public LaboresLunares labores() {
        return labores;
    }

    /** Términos shuar de esta página, con su página del diccionario. */
    public VocabularioShuar vocabulario() {
        return vocabulario;
    }

    /** Archivo para descargar: nombre y contenido iCalendar. */
    public record Exportacion(String nombreArchivo, String contenido) {}

    /** Lunas nuevas y llenas del mes, en el día que les asigna el calendario. */
    public List<EstadoLunar> lunasNuevasYLlenas(YearMonth pedido) {
        YearMonth mes = mesValido(pedido);
        List<EstadoLunar> resultado = new ArrayList<>();
        for (LocalDate dia = mes.atDay(1); !dia.isAfter(mes.atEndOfMonth()); dia = dia.plusDays(1)) {
            EstadoLunar estado = CalculadoraLunar.estadoDelDia(dia);
            if (estado.fase() == FaseLunar.NUEVA || estado.fase() == FaseLunar.LLENA) resultado.add(estado);
        }
        return resultado;
    }

    /** Lunas nuevas y llenas del mes como archivo .ics para cualquier calendario. */
    public Exportacion exportarMes(YearMonth pedido) {
        YearMonth mes = mesValido(pedido);
        String contenido = CalendarioIcs.generar(
                calendario(mes).titulo(), lunasNuevasYLlenas(mes), labores, reloj.instant());
        return new Exportacion("fases-lunares-" + mes + ".ics", contenido);
    }

    /** Estado de la luna hoy en Ecuador, para la cabecera de la página. */
    public EstadoLunar estadoDeHoy() {
        return CalculadoraLunar.estadoDelDia(hoy());
    }

    private Dia dia(LocalDate fecha, YearMonth mes, LocalDate hoy) {
        EstadoLunar estado = CalculadoraLunar.estadoDelDia(fecha);
        String etiqueta =
                fecha.getDayOfMonth() + " de " + fecha.getMonth().getDisplayName(TextStyle.FULL, ES)
                        + ", " + estado.fase().nombre() + ", " + estado.porcentajeIluminado() + " % iluminada"
                        + (fecha.equals(hoy) ? " (hoy)" : "");
        return new Dia(
                estado,
                YearMonth.from(fecha).equals(mes),
                fecha.equals(hoy),
                DibujoLuna.trazoIluminado(estado.fraccion(), 12, 10),
                fechaConDia(fecha),
                etiqueta,
                textoProximaPrincipal(fecha));
    }
}
