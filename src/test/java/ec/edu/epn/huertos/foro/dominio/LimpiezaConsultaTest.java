package ec.edu.epn.huertos.foro.dominio;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unitaria")
class LimpiezaConsultaTest {

    @Test
    void quitaCorreosYNumerosLargos() {
        String limpio = LimpiezaConsulta.limpiar(
                "Escríbeme a maria.lopez@correo.com o llama al 099 123 4567, cédula 1712345678 o +593 99 123 4567.");
        assertThat(limpio).doesNotContain("@", "099", "1712345678", "593", "4567");
        assertThat(limpio).contains("[correo omitido]", "[número omitido]");
    }

    @Test
    void conservaTextoYCantidadesDelHuerto() {
        String texto = "Planté 50 semillas de albahaca y las riego 2 veces por semana, a 100 200 cm.";
        assertThat(LimpiezaConsulta.limpiar(texto)).isEqualTo(texto);
    }

    @Test
    void aceptaNulo() {
        assertThat(LimpiezaConsulta.limpiar(null)).isEmpty();
    }
}
