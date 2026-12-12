package ec.edu.epn.huertos.lunar.dominio;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/**
 * Pruebas del cálculo de fases (HU-043, RF-LUN-01).
 *
 * <p>Fechas de referencia: U.S. Naval Observatory, Astronomical Applications Department, «Dates of
 * Primary Phases of the Moon», años 2026 y 2027, en tiempo universal (UT). Consultado el 12 de
 * diciembre de 2026 en https://aa.usno.navy.mil/calculated/moon/phases?year=2026 y ?year=2027.
 * Cada instante se convierte a la hora de Ecuador (UTC-5) antes de comparar, y se admite un día de
 * diferencia porque la aplicación usa el ciclo medio.
 */
@Tag("unitaria")
class CalculadoraLunarTest {

    @ParameterizedTest(name = "{1} del almanaque: {0} UT")
    @DisplayName("Fecha conocida: el calendario marca la fase principal con un día de margen")
    @CsvSource({
        "2026-01-18T19:52:00Z, NUEVA",
        "2026-03-19T01:23:00Z, NUEVA",
        "2026-06-15T02:54:00Z, NUEVA",
        "2026-09-11T03:27:00Z, NUEVA",
        "2026-12-09T00:52:00Z, NUEVA",
        "2027-03-08T09:29:00Z, NUEVA",
        "2026-01-03T10:03:00Z, LLENA",
        "2026-04-02T02:12:00Z, LLENA",
        "2026-05-31T08:45:00Z, LLENA",
        "2026-08-28T04:18:00Z, LLENA",
        "2026-12-24T01:28:00Z, LLENA",
        "2027-06-19T00:44:00Z, LLENA",
        "2026-01-26T04:47:00Z, CUARTO_CRECIENTE",
        "2026-12-30T18:59:00Z, CUARTO_MENGUANTE"
    })
    void marcaLaFasePrincipalCercaDeLaFechaDelAlmanaque(String instanteUt, FaseLunar fase) {
        LocalDate almanaque =
                Instant.parse(instanteUt).atZone(CalculadoraLunar.ZONA_ECUADOR).toLocalDate();

        long diasMarcados = 0;
        for (LocalDate dia = almanaque.minusDays(1); !dia.isAfter(almanaque.plusDays(1)); dia = dia.plusDays(1)) {
            if (CalculadoraLunar.estadoDelDia(dia).fase() == fase) diasMarcados++;
        }

        assertThat(diasMarcados).as("días marcados como %s cerca de %s", fase, almanaque).isEqualTo(1);
        Instant calculado = CalculadoraLunar.proximaFase(fase, Instant.parse(instanteUt).minus(5, ChronoUnit.DAYS));
        assertThat(Math.abs(ChronoUnit.MINUTES.between(calculado, Instant.parse(instanteUt))))
                .as("diferencia con el almanaque en minutos")
                .isLessThanOrEqualTo(24 * 60);
    }

    @Test
    void laReferenciaEsLunaNuevaYSinLuz() {
        assertThat(CalculadoraLunar.fraccion(CalculadoraLunar.LUNA_NUEVA_REFERENCIA)).isEqualTo(0);
        assertThat(CalculadoraLunar.iluminacion(0)).isEqualTo(0);
    }

    @Test
    void mitadDelCicloEsLunaLlenaCompletamenteIluminada() {
        Instant mitad =
                CalculadoraLunar.LUNA_NUEVA_REFERENCIA.plusMillis(
                        Math.round(CalculadoraLunar.CICLO_DIAS / 2 * 86_400_000));
        assertThat(CalculadoraLunar.fraccion(mitad)).isCloseTo(0.5, within(1e-6));
        assertThat(CalculadoraLunar.iluminacion(0.5)).isCloseTo(1, within(1e-9));
        assertThat(CalculadoraLunar.iluminacion(0.25)).isCloseTo(0.5, within(1e-9));
    }

    @Test
    void laFraccionSiempreQuedaEntreCeroYUnoAunAntesDeLaReferencia() {
        double antes = CalculadoraLunar.fraccion(Instant.parse("1990-05-01T00:00:00Z"));
        assertThat(antes).isGreaterThanOrEqualTo(0).isLessThan(1);
    }

    @ParameterizedTest
    @CsvSource({
        "0.00, NUEVA", "0.97, NUEVA", "0.12, CRECIENTE", "0.25, CUARTO_CRECIENTE",
        "0.40, GIBOSA_CRECIENTE", "0.50, LLENA", "0.62, GIBOSA_MENGUANTE",
        "0.75, CUARTO_MENGUANTE", "0.88, MENGUANTE"
    })
    void elDeslizadorUsaLaFaseMasCercana(double fraccion, FaseLunar esperada) {
        assertThat(CalculadoraLunar.faseAproximada(fraccion)).isEqualTo(esperada);
    }

    @Test
    void cadaLunacionTieneUnSoloDiaPorFasePrincipal() {
        LocalDate desde = LocalDate.of(2026, 1, 1);
        int[] conteo = new int[FaseLunar.values().length];
        for (int i = 0; i < 365; i++) conteo[CalculadoraLunar.estadoDelDia(desde.plusDays(i)).fase().ordinal()]++;
        // En 2026 hay 12 o 13 de cada fase principal (12,37 lunaciones por año).
        for (FaseLunar fase : FaseLunar.values())
            if (fase.principal()) assertThat(conteo[fase.ordinal()]).as(fase.name()).isBetween(12, 13);
    }

    @Test
    void elDiaDeCadaFasePrincipalSeCuentaEnHoraDeEcuador() {
        Instant cursor = Instant.parse("2026-01-01T05:00:00Z");
        int entreMedianocheYCinco = 0;
        for (int i = 0; i < 50; i++) {
            Instant llena = CalculadoraLunar.proximaFase(FaseLunar.LLENA, cursor);
            LocalDate diaEcuador = llena.atZone(CalculadoraLunar.ZONA_ECUADOR).toLocalDate();
            assertThat(CalculadoraLunar.estadoDelDia(diaEcuador).fase()).as(llena.toString()).isEqualTo(FaseLunar.LLENA);
            if (!diaEcuador.equals(llena.atZone(java.time.ZoneOffset.UTC).toLocalDate())) entreMedianocheYCinco++;
            cursor = llena.plus(1, ChronoUnit.DAYS);
        }
        // Algunas lunas llenas caen entre las 00:00 y las 05:00 UT: en Ecuador todavía es el día anterior.
        assertThat(entreMedianocheYCinco).isPositive();
    }

    @Test
    void elPorcentajeIluminadoDeUnaLunaLlenaEsCasiCompleto() {
        assertThat(CalculadoraLunar.estadoDelDia(LocalDate.of(2026, 12, 24)).porcentajeIluminado()).isGreaterThanOrEqualTo(98);
        assertThat(CalculadoraLunar.estadoDelDia(LocalDate.of(2026, 12, 9)).porcentajeIluminado()).isLessThanOrEqualTo(2);
    }
}
