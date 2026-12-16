package ec.edu.epn.huertos.lunar.aplicacion;

import static org.assertj.core.api.Assertions.assertThat;

import ec.edu.epn.huertos.actividades.dominio.TipoActividad;
import ec.edu.epn.huertos.lunar.dominio.CalculadoraLunar;
import ec.edu.epn.huertos.lunar.dominio.FaseLunar;
import ec.edu.epn.huertos.lunar.dominio.PeriodoLunar;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ByteArrayResource;

import java.nio.charset.StandardCharsets;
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
        assertThat(hoy.fechaTexto()).isEqualTo("Sábado 12 de diciembre");
    }

    @Test
    void lasLaboresSeLeenDelArchivoConSuFuente() {
        LaboresLunares labores = servicio.labores();
        assertThat(labores.aviso()).contains("saber tradicional").contains("No son una");
        assertThat(labores.todas()).extracting(LaboresLunares.Labores::periodo).containsExactly(PeriodoLunar.values());
        assertThat(labores.todas()).allSatisfy(l -> {
            assertThat(l.tieneFuente()).isTrue();
            assertThat(l.labores()).allSatisfy(labor -> assertThat(labor.fuente()).isNotBlank());
        });
        assertThat(labores.de(PeriodoLunar.LLENA).fuentes())
                .anySatisfy(f -> assertThat(f).contains("UNIANDES EPISTEME").contains("p. 40"))
                .anySatisfy(f -> assertThat(f).contains("Reciena").contains("p. 47"));
    }

    @Test
    void cadaLaborSeUneConSuTipoDeActividadCuandoCorresponde() {
        LaboresLunares labores = servicio.labores();
        assertThat(actividades(labores, PeriodoLunar.NUEVA)).contains(TipoActividad.ABONADO_ORGANICO);
        assertThat(actividades(labores, PeriodoLunar.CRECIENTE)).contains(TipoActividad.SIEMBRA);
        assertThat(actividades(labores, PeriodoLunar.LLENA)).contains(TipoActividad.COSECHA);
        assertThat(actividades(labores, PeriodoLunar.MENGUANTE)).contains(TipoActividad.MANTENIMIENTO);
        assertThat(labores.de(PeriodoLunar.LLENA).labores())
                .filteredOn(l -> l.texto().startsWith("Evitar sembrar"))
                .singleElement()
                .satisfies(l -> assertThat(l.tieneActividad()).isFalse());
    }

    @Test
    void menguanteYaTieneLaboresConFuente() {
        var menguante = servicio.labores().de(PeriodoLunar.MENGUANTE);
        assertThat(menguante.tieneFuente()).isTrue();
        assertThat(menguante.labores()).extracting(LaboresLunares.Labor::texto).anyMatch(t -> t.startsWith("Podar"));
        assertThat(menguante.acordado()).isFalse();
    }

    @Test
    void unaLaborSinFuenteValidaNoSePublicaYUnaActividadDesconocidaSeIgnora() {
        String yml = """
                aviso: Prueba
                fuentes:
                  libro: Libro de prueba, p. 3.
                periodos:
                  NUEVA:
                    estado: ACORDADO
                    labores:
                      - texto: Con fuente
                        actividad: SIEMBRA
                        fuente: libro
                      - texto: Fuente que no existe
                        fuente: otra
                      - texto: Sin fuente
                      - texto: Actividad inventada
                        actividad: VOLAR
                        fuente: libro
                """;
        LaboresLunares labores = LaboresLunares.desde(new ByteArrayResource(yml.getBytes(StandardCharsets.UTF_8)));
        var nueva = labores.de(PeriodoLunar.NUEVA);
        assertThat(nueva.acordado()).isTrue();
        assertThat(nueva.labores()).extracting(LaboresLunares.Labor::texto)
                .containsExactly("Con fuente", "Actividad inventada");
        assertThat(nueva.labores().get(0).actividad()).isEqualTo(TipoActividad.SIEMBRA);
        assertThat(nueva.labores().get(1).actividad()).isNull();
        assertThat(nueva.fuentes()).containsExactly("Libro de prueba, p. 3.");
        assertThat(labores.de(PeriodoLunar.LLENA).tieneFuente()).isFalse();
    }

    @Test
    void lasLunasNuevasYLlenasDelMesSonLasDelCalendario() {
        var principales = servicio.lunasNuevasYLlenas(YearMonth.of(2026, 12));
        assertThat(principales).isNotEmpty()
                .allSatisfy(e -> assertThat(e.fase()).isIn(FaseLunar.NUEVA, FaseLunar.LLENA))
                .allSatisfy(e -> assertThat(YearMonth.from(e.fecha())).isEqualTo(YearMonth.of(2026, 12)));
        assertThat(principales).extracting(e -> e.fase()).contains(FaseLunar.NUEVA, FaseLunar.LLENA);
        var delCalendario = dias(servicio.calendario(YearMonth.of(2026, 12))).stream()
                .map(FasesLunaresServicio.Dia::estado)
                .filter(e -> e.fase() == FaseLunar.NUEVA || e.fase() == FaseLunar.LLENA)
                .toList();
        assertThat(principales).isEqualTo(delCalendario);
    }

    @Test
    void exportarMesDaUnArchivoIcsConNombreDelMes() {
        var archivo = servicio.exportarMes(YearMonth.of(2026, 12));
        assertThat(archivo.nombreArchivo()).isEqualTo("fases-lunares-2026-12.ics");
        assertThat(archivo.contenido()).startsWith("BEGIN:VCALENDAR\r\n").contains("SUMMARY:Luna llena");
    }

    private static List<TipoActividad> actividades(LaboresLunares labores, PeriodoLunar periodo) {
        return labores.de(periodo).labores().stream()
                .map(LaboresLunares.Labor::actividad)
                .filter(Objects::nonNull)
                .toList();
    }

    private static List<FasesLunaresServicio.Dia> dias(FasesLunaresServicio.Calendario calendario) {
        return calendario.semanas().stream()
                .flatMap(List::stream)
                .filter(FasesLunaresServicio.Dia::delMes)
                .filter(Objects::nonNull)
                .toList();
    }

    private static FasesLunaresServicio el(String fecha) {
        return new FasesLunaresServicio(
                LaboresLunares.desdeClasspath(),
                Clock.fixed(Instant.parse(fecha + "T17:00:00Z"), java.time.ZoneOffset.UTC));
    }

    @Test
    void elCicloDeHoyTieneLasOchoFasesEnOrdenConLaFechaDeHoyEnLaActual() {
        for (String dia : new String[] {"2026-12-09", "2026-12-16", "2026-12-24", "2027-01-04", "2027-01-07"}) {
            var ciclo = el(dia).cicloDeHoy();
            assertThat(ciclo).as(dia).hasSize(8);
            assertThat(ciclo).extracting(FasesLunaresServicio.FaseCiclo::fecha).as(dia).isSorted();
            assertThat(ciclo).filteredOn(FasesLunaresServicio.FaseCiclo::hoy).singleElement()
                    .satisfies(f -> assertThat(f.fecha()).isEqualTo(LocalDate.parse(dia)));
        }
    }

    @Test
    void anunciaLaProximaLunaLlenaYLaProximaFase() {
        var servicio = el("2026-12-16");
        assertThat(servicio.proximaLlena().fecha()).isEqualTo(LocalDate.of(2026, 12, 24));
        assertThat(servicio.faltaParaLlena()).isEqualTo("faltan 8 días");
        assertThat(servicio.textoProximaPrincipal(LocalDate.of(2026, 12, 16)))
                .isEqualTo("Luna llena, 24 de diciembre");
        assertThat(el("2026-12-24").faltaParaLlena()).isEqualTo("es hoy");
        assertThat(el("2026-12-15").resumenDeHoy())
                .contains("periodo creciente · mañana, cuarto creciente · luna llena el 24 de diciembre");
    }

    @Test
    void laLaborDeHoyEsLaQueSeRegistraComoActividad() {
        assertThat(el("2026-12-16").laborDeHoy().texto()).startsWith("Sembrar");
        assertThat(LaboresLunares.desdeClasspath().fuentes()).hasSize(2);
    }
}
