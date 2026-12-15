package ec.edu.epn.huertos.misiones.dominio;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/** RN-GAM-03: el día termina a las 23:59, la semana el domingo y el mes su último día. */
@Tag("unitaria")
class RecurrenciaMisionTest {

    private static final LocalDate MIERCOLES = LocalDate.of(2026, 12, 16);

    @Test
    void elRetoDiarioDuraSoloEseDia() {
        assertThat(RecurrenciaMision.DIARIA.inicioPeriodo(MIERCOLES)).isEqualTo(MIERCOLES);
        assertThat(RecurrenciaMision.DIARIA.finPeriodo(MIERCOLES)).isEqualTo(MIERCOLES);
        assertThat(RecurrenciaMision.DIARIA.siguientePeriodo(MIERCOLES)).isEqualTo(MIERCOLES.plusDays(1));
    }

    @Test
    void laSemanaVaDeLunesADomingo() {
        assertThat(RecurrenciaMision.SEMANAL.inicioPeriodo(MIERCOLES)).isEqualTo(LocalDate.of(2026, 12, 14));
        assertThat(RecurrenciaMision.SEMANAL.finPeriodo(MIERCOLES)).isEqualTo(LocalDate.of(2026, 12, 20));
        assertThat(RecurrenciaMision.SEMANAL.siguientePeriodo(MIERCOLES)).isEqualTo(LocalDate.of(2026, 12, 21));
    }

    @Test
    void elDomingoPerteneceALaSemanaQueTermina() {
        LocalDate domingo = LocalDate.of(2026, 12, 20);
        assertThat(RecurrenciaMision.SEMANAL.inicioPeriodo(domingo)).isEqualTo(LocalDate.of(2026, 12, 14));
    }

    @Test
    void elMesVaDelUnoAlUltimoDia() {
        assertThat(RecurrenciaMision.MENSUAL.inicioPeriodo(MIERCOLES)).isEqualTo(LocalDate.of(2026, 12, 1));
        assertThat(RecurrenciaMision.MENSUAL.finPeriodo(MIERCOLES)).isEqualTo(LocalDate.of(2026, 12, 31));
        assertThat(RecurrenciaMision.MENSUAL.siguientePeriodo(MIERCOLES)).isEqualTo(LocalDate.of(2027, 1, 1));
    }

    @Test
    void soloDiariaSemanalYMensualSonPeriodicas() {
        assertThat(RecurrenciaMision.UNICA.periodica()).isFalse();
        assertThat(RecurrenciaMision.DIARIA.periodica()).isTrue();
        assertThat(RecurrenciaMision.MENSUAL.periodica()).isTrue();
    }
}
