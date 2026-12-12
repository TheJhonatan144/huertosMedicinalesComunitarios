package ec.edu.epn.huertos.lunar.aplicacion;

import static org.assertj.core.api.Assertions.assertThat;

import ec.edu.epn.huertos.lunar.dominio.CalculadoraLunar;
import ec.edu.epn.huertos.lunar.dominio.FaseLunar;
import ec.edu.epn.huertos.lunar.dominio.PeriodoLunar;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Objects;

/** Calendario mensual (HU-043) y labores desde configuración (HU-044). Reloj fijo: 12 dic 2026 en Ecuador. */
@Tag("unitaria")
class FasesLunaresServicioTest {

    private FasesLunaresServicio servicio;

    @BeforeEach
    void preparar() {
        Clock reloj = Clock.fixed(Instant.parse("2026-12-12T17:00:00Z"), CalculadoraLunar.ZONA_ECUADOR);
        servicio = new FasesLunaresServicio(LaboresLunares.desdeClasspath(), reloj);
    }

    @Test
    void mesActualMuestraElMesEnCursoConHoyResaltado() {
        var calendario = servicio.calendario(null);

        assertThat(calendario.mes()).isEqualTo(YearMonth.of(2026, 12));
        assertThat(calendario.titulo()).isEqualTo("Diciembre 2026");
        List<FasesLunaresServicio.Dia> delMes = dias(calendario);
        assertThat(delMes).hasSize(31);
        assertThat(delMes).filteredOn(FasesLunaresServicio.Dia::hoy)
                .singleElement()
                .satisfies(d -> assertThat(d.estado().fecha()).isEqualTo(LocalDate.of(2026, 12, 12)));
        assertThat(delMes).allSatisfy(d -> assertThat(d.trazo()).startsWith("M12.00 2.00"));
    }

    @Test
    void lasSemanasEmpiezanEnLunesYCompletanSieteDias() {
        var calendario = servicio.calendario(YearMonth.of(2026, 12));
        assertThat(calendario.diasSemana()).hasSize(7);
        assertThat(calendario.semanas()).allSatisfy(s -> assertThat(s).hasSize(7));
        // El 1 de diciembre de 2026 es martes: la primera celda es el lunes 30 de noviembre, fuera del mes.
        var primera = calendario.semanas().getFirst().getFirst();
        assertThat(primera.estado().fecha()).isEqualTo(LocalDate.of(2026, 11, 30));
        assertThat(primera.delMes()).isFalse();
    }

    @Test
    void cambioDeMesMuestraElSiguienteConSusFases() {
        var diciembre = servicio.calendario(YearMonth.of(2026, 12));
        var enero = servicio.calendario(diciembre.siguiente());

        assertThat(enero.mes()).isEqualTo(YearMonth.of(2027, 1));
        assertThat(enero.anterior()).isEqualTo(YearMonth.of(2026, 12));
        assertThat(dias(enero)).hasSize(31).noneMatch(FasesLunaresServicio.Dia::hoy);
        // Luna llena del almanaque USNO: 22 ene 2027 12:17 UT (07:17 en Ecuador).
        assertThat(dias(enero))
                .filteredOn(d -> d.estado().fase() == FaseLunar.LLENA)
                .singleElement()
                .satisfies(d -> assertThat(d.estado().fecha()).isBetween(LocalDate.of(2027, 1, 21), LocalDate.of(2027, 1, 23)));
    }

    @Test
    void unMesFueraDeRangoVuelveAlMesEnCurso() {
        assertThat(servicio.mesValido(YearMonth.of(1500, 3))).isEqualTo(YearMonth.of(2026, 12));
        assertThat(servicio.calendario(YearMonth.of(2100, 12)).siguiente()).isNull();
    }

    @Test
    void elDetalleSinDiaElegidoEsHoyEnElMesActualOElPrimeroEnOtro() {
        assertThat(servicio.detalle(null, YearMonth.of(2026, 12)).fecha()).isEqualTo(LocalDate.of(2026, 12, 12));
        assertThat(servicio.detalle(null, YearMonth.of(2027, 2)).fecha()).isEqualTo(LocalDate.of(2027, 2, 1));
    }

    @Test
    void laEtiquetaAccesibleNombraFechaFaseEIluminacion() {
        var hoy = dias(servicio.calendario(null)).stream().filter(FasesLunaresServicio.Dia::hoy).findFirst().orElseThrow();
        assertThat(hoy.etiqueta()).startsWith("12 de diciembre, ").contains("% iluminada").endsWith("(hoy)");
        assertThat(hoy.fechaTexto()).isEqualTo("12 de diciembre de 2026");
    }

    @Test
    void lasLaboresSeLeenDelArchivoConSuFuente() {
        LaboresLunares labores = servicio.labores();
        assertThat(labores.aviso()).contains("saber tradicional").contains("No son una");
        assertThat(labores.todas()).extracting(LaboresLunares.Labores::periodo).containsExactly(PeriodoLunar.values());
        assertThat(labores.de(PeriodoLunar.LLENA).tieneFuente()).isTrue();
        assertThat(labores.de(PeriodoLunar.LLENA).fuente()).contains("UNIANDES EPISTEME");
        assertThat(labores.todas())
                .filteredOn(LaboresLunares.Labores::tieneFuente)
                .allSatisfy(l -> assertThat(l.fuente()).isNotBlank());
    }

    @Test
    void unPeriodoSinFuenteNoSeMuestraComoLabor() {
        assertThat(servicio.labores().de(PeriodoLunar.MENGUANTE).tieneFuente()).isFalse();
    }

    private static List<FasesLunaresServicio.Dia> dias(FasesLunaresServicio.Calendario calendario) {
        return calendario.semanas().stream()
                .flatMap(List::stream)
                .filter(FasesLunaresServicio.Dia::delMes)
                .filter(Objects::nonNull)
                .toList();
    }
}
