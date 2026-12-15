package ec.edu.epn.huertos.publico.aplicacion;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

@Component("glosarioShuar")
public class GlosarioShuar {

    private static final Pattern DIACRITICOS = Pattern.compile("\\p{M}+");

    private static final Pattern PALABRA = Pattern.compile("[\\p{L}\\p{M}]+\\.?");

    private final List<Termino> catalogo;

    public GlosarioShuar() {
        try (var archivo = new ClassPathResource("shuar/vocabulario.tsv").getInputStream()) {
            catalogo = new String(archivo.readAllBytes(), StandardCharsets.UTF_8).lines()
                    .skip(1)
                    .map(GlosarioShuar::leer)
                    .toList();
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo cargar el glosario shuar", e);
        }
    }

    public Termino porClave(String clave) {
        return catalogo.stream().filter(t -> t.clave().equals(clave)).findFirst().orElse(null);
    }

    public Termino paraEtiqueta(String espanol, String clave) {
        if (espanol == null) {
            return null;
        }
        if (PALABRA.matcher(espanol.strip()).matches()) {
            return clave == null ? porNombre(espanol) : porClave(clave);
        }
        Termino termino = porClave(clave);
        return termino != null && normalizar(espanol.strip()).equals(normalizar(termino.espanol()))
                ? termino : null;
    }

    public List<String> categorias() {
        return catalogo.stream().map(Termino::categoria).distinct().sorted().toList();
    }

    public List<Termino> buscar(String consulta, String categoria) {
        String texto = normalizar(consulta.strip());
        return catalogo.stream()
                .filter(t -> categoria.isBlank() || t.categoria().equals(categoria))
                .filter(t -> normalizar(t.espanol()).contains(texto) || normalizar(t.shuar()).contains(texto))
                .toList();
    }

    public Termino porNombre(String nombre) {
        if (nombre == null) {
            return null;
        }
        String texto = normalizar(nombre.strip());
        return catalogo.stream().filter(t -> normalizar(t.espanol()).equals(texto)).findFirst().orElse(null);
    }

    private static Termino leer(String linea) {
        String[] campos = linea.split("\t", -1);
        if (campos.length != 7 || java.util.Arrays.stream(campos).anyMatch(String::isBlank)) {
            throw new IllegalArgumentException("Entrada incompleta del glosario shuar: " + linea);
        }
        int pagina = Integer.parseInt(campos[5]);
        if (pagina <= 0) {
            throw new IllegalArgumentException("Página inválida en el glosario shuar: " + linea);
        }
        return new Termino(campos[0], campos[1], campos[2], campos[3], campos[4], pagina, campos[6]);
    }

    private static String normalizar(String texto) {
        return DIACRITICOS.matcher(Normalizer.normalize(texto.toLowerCase(Locale.ROOT), Normalizer.Form.NFD))
                .replaceAll("");
    }

    public record Termino(String clave, String espanol, String shuar, String categoria,
                          String fuente, int pagina, String numeracion) {}
}
