package ec.edu.epn.huertos.lunar.aplicacion;

import static org.assertj.core.api.Assertions.assertThat;

import ec.edu.epn.huertos.lunar.dominio.CalculadoraLunar;
import ec.edu.epn.huertos.lunar.dominio.EstadoLunar;
import ec.edu.epn.huertos.lunar.dominio.FaseLunar;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

/** Archivo iCalendar de lunas nuevas y llenas (RFC 5545). */
@Tag("unitaria")
class CalendarioIcsTest {

    private static final Instant AHORA = Instant.parse("2026-12-12T17:00:00Z");

    private final LaboresLunares labores = LaboresLunares.desdeClasspath();

    @Test
    void cadaLunaEsUnEventoDeDiaCompletoConSusLaboresYFuentes() {
        EstadoLunar llena = estadoCon(FaseLunar.LLENA, LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31));
        String ics = CalendarioIcs.generar("Diciembre 2026", List.of(llena), labores, AHORA);
        String fecha = llena.fecha().toString().replace("-", "");
        String desplegado = ics.replace("\r\n ", "");

        assertThat(ics).startsWith("BEGIN:VCALENDAR\r\nVERSION:2.0\r\n").endsWith("END:VCALENDAR\r\n");
        assertThat(ics).contains("PRODID:").contains("DTSTAMP:20261212T170000Z\r\n");
        assertThat(ics).contains("DTSTART;VALUE=DATE:" + fecha + "\r\n");
        assertThat(ics).contains("DTEND;VALUE=DATE:" + llena.fecha().plusDays(1).toString().replace("-", "") + "\r\n");
        assertThat(ics).contains("UID:llena-" + fecha + "@fases-lunares.allpana");
        assertThat(desplegado).contains("SUMMARY:Luna llena")
                .contains("Cosechar y aporcar los cultivos. (se registra como Cosecha)")
                .contains("Reciena\\, 4(3)\\, p. 47")
                .contains("UNIANDES EPISTEME\\, 4(1)\\, p. 40")
                .contains("No son una recomendación técnica comprobada");
    }

    @Test
    void ningunaLineaPasaDe75OctetosYTodasTerminanEnCrlf() {
        String ics = CalendarioIcs.generar("Diciembre 2026",
                List.of(CalculadoraLunar.estadoDelDia(LocalDate.of(2026, 12, 9))), labores, AHORA);
        assertThat(ics.replace("\r\n", "")).doesNotContain("\n").doesNotContain("\r");
        assertThat(Arrays.stream(ics.split("\r\n")))
                .allSatisfy(l -> assertThat(l.getBytes(StandardCharsets.UTF_8).length).isLessThanOrEqualTo(75));
    }

    @Test
    void escapaLosCaracteresEspecialesDelTexto() {
        assertThat(CalendarioIcs.escapar("a,b;c\\d\ne")).isEqualTo("a\\,b\\;c\\\\d\\ne");
    }

    private static EstadoLunar estadoCon(FaseLunar fase, LocalDate desde, LocalDate hasta) {
        for (LocalDate d = desde; !d.isAfter(hasta); d = d.plusDays(1)) {
            EstadoLunar e = CalculadoraLunar.estadoDelDia(d);
            if (e.fase() == fase) return e;
        }
        throw new AssertionError("No hay " + fase + " en el rango");
    }
}
