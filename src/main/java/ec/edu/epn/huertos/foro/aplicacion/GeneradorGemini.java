package ec.edu.epn.huertos.foro.aplicacion;

import ec.edu.epn.huertos.foro.configuracion.PropiedadesForoIa;
import ec.edu.epn.huertos.foro.dominio.InstruccionesIa;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

/**
 * Proveedor de IA: Gemini, con una clave de Google AI Studio.
 *
 * <p>Solo existe si hay clave ({@code FORO_IA_CLAVE}). El modelo viene de {@code FORO_IA_MODELO}.
 * La clave va en el encabezado {@code x-goog-api-key}, nunca en la dirección, para que no quede en registros.
 */
@Component
@ConditionalOnExpression("!'${app.foro.ia.clave:}'.isBlank()")
public class GeneradorGemini implements GeneradorRespuesta {
    private static final String BASE = "https://generativelanguage.googleapis.com/v1beta";
    private static final Pattern MODELO_VALIDO = Pattern.compile("[A-Za-z0-9._-]+");
    private static final Pattern MOTIVO_VALIDO = Pattern.compile("[A-Z_]{1,40}");

    private final String clave;
    private final String modelo;
    private final RestClient cliente;

    public GeneradorGemini(PropiedadesForoIa propiedades) {
        this.clave = propiedades.clave();
        this.modelo = propiedades.modelo();
        // Tiempos propios, un poco menores que el plazo total que vigila ForoIaServicio.
        Duration espera = Duration.ofSeconds(Math.max(1, propiedades.plazoSegundos() - 2));
        var fabrica = new JdkClientHttpRequestFactory(HttpClient.newBuilder().connectTimeout(espera).build());
        fabrica.setReadTimeout(espera);
        this.cliente = RestClient.builder().baseUrl(BASE).requestFactory(fabrica).build();
    }

    @Override
    public String generar(String titulo, String texto) {
        if (!MODELO_VALIDO.matcher(modelo).matches()) {
            throw new GeneracionIaException("Falta configurar FORO_IA_MODELO o no es válido.");
        }
        Map<String, Object> cuerpo = Map.of(
                "system_instruction", Map.of("parts", List.of(Map.of("text", InstruccionesIa.SISTEMA))),
                "contents", List.of(Map.of("role", "user",
                        "parts", List.of(Map.of("text", "Título: " + titulo + "\n\nConsulta:\n" + texto)))),
                "generationConfig", Map.of("temperature", 0.3, "maxOutputTokens", 2048));
        Map<String, Object> respuesta;
        try {
            respuesta = cliente.post()
                    .uri("/models/{modelo}:generateContent", modelo)
                    .header("x-goog-api-key", clave)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(cuerpo)
                    .retrieve()
                    .body(new ParameterizedTypeReference<Map<String, Object>>() {});
        } catch (RestClientResponseException e) {
            // Solo el código: el cuerpo del error no se copia al mensaje.
            throw new GeneracionIaException("Gemini respondió con el código " + e.getStatusCode().value() + ".", e);
        } catch (RestClientException e) {
            throw new GeneracionIaException("No se pudo conectar con Gemini.", e);
        }
        return extraerTexto(respuesta);
    }

    /** Lee {@code candidates[0].content.parts[*].text}, sin contar las partes de "pensamiento". */
    static String extraerTexto(Map<?, ?> respuesta) {
        if (respuesta == null) {
            throw new GeneracionIaException("Gemini no devolvió contenido.");
        }
        if (!(respuesta.get("candidates") instanceof List<?> candidatos) || candidatos.isEmpty()
                || !(candidatos.getFirst() instanceof Map<?, ?> candidato)) {
            throw new GeneracionIaException("Gemini no devolvió texto" + motivo(respuesta.get("promptFeedback"), "blockReason") + ".");
        }
        StringBuilder texto = new StringBuilder();
        if (candidato.get("content") instanceof Map<?, ?> contenido && contenido.get("parts") instanceof List<?> partes) {
            for (Object parte : partes) {
                if (parte instanceof Map<?, ?> p && p.get("text") instanceof String t && !Boolean.TRUE.equals(p.get("thought"))) {
                    texto.append(t);
                }
            }
        }
        String resultado = texto.toString().strip();
        if (resultado.isEmpty()) {
            Object fin = candidato.get("finishReason");
            String motivo = fin instanceof String f && MOTIVO_VALIDO.matcher(f).matches() ? " (motivo: " + f + ")" : "";
            throw new GeneracionIaException("Gemini no devolvió texto" + motivo + ".");
        }
        return resultado;
    }

    private static String motivo(Object bloque, String campo) {
        if (bloque instanceof Map<?, ?> m && m.get(campo) instanceof String s && MOTIVO_VALIDO.matcher(s).matches()) {
            return " (motivo: " + s + ")";
        }
        return "";
    }
}
