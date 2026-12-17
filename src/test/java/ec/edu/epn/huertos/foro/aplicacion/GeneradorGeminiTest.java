package ec.edu.epn.huertos.foro.aplicacion;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/** Lectura de la respuesta de Gemini. No llama a la red ni arranca Spring. */
@Tag("unitaria")
class GeneradorGeminiTest {

    private static Map<String, Object> conPartes(Object... partes) {
        return Map.of("candidates", List.of(Map.of("content", Map.of("parts", List.of(partes)))));
    }

    @Test
    void unePartesDeTextoYLasRecorta() {
        var r = conPartes(Map.of("text", " Riega temprano. "), Map.of("text", "Evita encharcar."));
        assertThat(GeneradorGemini.extraerTexto(r)).isEqualTo("Riega temprano. Evita encharcar.");
    }

    @Test
    void ignoraLasPartesDePensamiento() {
        var r = conPartes(Map.of("text", "razonamiento interno", "thought", true), Map.of("text", "Respuesta final."));
        assertThat(GeneradorGemini.extraerTexto(r)).isEqualTo("Respuesta final.");
    }

    @Test
    void sinCandidatosIndicaElBloqueo() {
        var r = Map.of("promptFeedback", Map.of("blockReason", "SAFETY"));
        assertThatThrownBy(() -> GeneradorGemini.extraerTexto(r))
                .isInstanceOf(GeneracionIaException.class).hasMessageContaining("SAFETY");
    }

    @Test
    void sinTextoIndicaElMotivoDeCierre() {
        var r = Map.of("candidates", List.of(Map.of("finishReason", "MAX_TOKENS", "content", Map.of("parts", List.of()))));
        assertThatThrownBy(() -> GeneradorGemini.extraerTexto(r))
                .isInstanceOf(GeneracionIaException.class).hasMessageContaining("MAX_TOKENS");
    }

    @Test
    void noCopiaMotivosRarosAlMensaje() {
        var r = Map.of("promptFeedback", Map.of("blockReason", "texto libre con datos"));
        assertThatThrownBy(() -> GeneradorGemini.extraerTexto(r))
                .isInstanceOf(GeneracionIaException.class).hasMessageNotContaining("datos");
    }

    @Test
    void unaRespuestaNulaFalla() {
        assertThatThrownBy(() -> GeneradorGemini.extraerTexto(null)).isInstanceOf(GeneracionIaException.class);
    }
}
