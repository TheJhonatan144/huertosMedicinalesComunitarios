package ec.edu.epn.huertos.gamificacion.dominio;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/** RN-GAM-04: la racha cuenta días seguidos con riego aprobado, por la fecha de la actividad. */
@Tag("unitaria")
class RachaTest {

    private static final LocalDate HOY = LocalDate.of(2026, 12, 15);

    private static List<LocalDate> dias(int... atras) {
        return java.util.Arrays.stream(atras).mapToObj(HOY::minusDays).toList();
    }

    @Test
    void sinRiegosLaRachaEsCero() {
        assertThat(Racha.calcular(List.of(), HOY)).isEqualTo(new Racha(0, 0));
    }

    @Test
    void tresDiasSeguidosHastaHoyDanTres() {
        assertThat(Racha.calcular(dias(0, 1, 2), HOY)).isEqualTo(new Racha(3, 3));
    }

    @Test
    void unDiaSinRiegoReiniciaLaRachaPeroConservaLaMejor() {
        Racha racha = Racha.calcular(dias(0, 1, 5, 6, 7, 8), HOY);
        assertThat(racha.actual()).isEqualTo(2);
        assertThat(racha.mejor()).isEqualTo(4);
    }

    @Test
    void siElUltimoRiegoFueAyerLaRachaSigueViva() {
        assertThat(Racha.calcular(dias(1, 2), HOY).actual()).isEqualTo(2);
    }

    @Test
    void siElUltimoRiegoFueAnteayerLaRachaSeApaga() {
        Racha racha = Racha.calcular(dias(2, 3, 4), HOY);
        assertThat(racha.actual()).isZero();
        assertThat(racha.mejor()).isEqualTo(3);
    }

    @Test
    void variosRiegosElMismoDiaCuentanComoUno() {
        assertThat(Racha.calcular(List.of(HOY, HOY, HOY.minusDays(1)), HOY).actual()).isEqualTo(2);
    }

    @Test
    void unaAprobacionTardiaCompletaLaRachaConLaFechaDeLaActividad() {
        // Faltaba el día 3; se aprueba hoy un riego hecho hace tres días: la racha queda unida.
        assertThat(Racha.calcular(dias(0, 1, 2, 4), HOY).actual()).isEqualTo(3);
        assertThat(Racha.calcular(dias(0, 1, 2, 3, 4), HOY).actual()).isEqualTo(5);
    }

    @Test
    void sieteDiasSeguidosMerecenElBono() {
        assertThat(Racha.calcular(dias(0, 1, 2, 3, 4, 5, 6), HOY).mereceBono()).isTrue();
        assertThat(Racha.calcular(dias(0, 1, 2, 3, 4, 5), HOY).mereceBono()).isFalse();
    }

    @Test
    void elBonoSeConservaAunqueLaRachaActualSeApague() {
        Racha racha = Racha.calcular(dias(10, 11, 12, 13, 14, 15, 16), HOY);
        assertThat(racha.actual()).isZero();
        assertThat(racha.mereceBono()).isTrue();
    }

    @Test
    void faltanParaElBonoSeAjustaAlMinimoDeCero() {
        assertThat(new Racha(3, 3).faltanParaBono()).isEqualTo(4);
        assertThat(new Racha(9, 9).faltanParaBono()).isZero();
    }
}
