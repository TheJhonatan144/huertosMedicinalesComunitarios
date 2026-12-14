package ec.edu.epn.huertos.lunar.dominio;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unitaria")
class DibujoLunaTest {

    @Test
    void enCrecienteSeIluminaElLadoDerecho() {
        // Borde derecho (sweep 1) y terminador hacia la derecha (sweep 0): media luna fina.
        assertThat(DibujoLuna.trazoIluminado(0.1, 50, 40))
                .startsWith("M50.00 10.00 A40.00 40.00 0 0 1 50.00 90.00")
                .contains("0 0 0 50.00 10.00");
    }

    @Test
    void enMenguanteSeIluminaElLadoIzquierdo() {
        assertThat(DibujoLuna.trazoIluminado(0.9, 50, 40))
                .startsWith("M50.00 10.00 A40.00 40.00 0 0 0 50.00 90.00");
    }

    @Test
    void enCuartoElTerminadorEsUnaLineaRecta() {
        assertThat(DibujoLuna.trazoIluminado(0.25, 50, 40)).contains("A0.00 40.00");
    }

    @Test
    void enLunaLlenaElTerminadorCierraElCirculo() {
        assertThat(DibujoLuna.trazoIluminado(0.5, 50, 40))
                .isEqualTo("M50.00 10.00 A40.00 40.00 0 0 0 50.00 90.00 A40.00 40.00 0 0 0 50.00 10.00 Z");
    }
}
