package ec.edu.epn.huertos.lunar.aplicacion;

import org.springframework.beans.factory.config.YamlMapFactoryBean;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Términos shuar que acompañan al español en la página de fases lunares, leídos de
 * {@code lunar/vocabulario-shuar.yml}. Solo se publican los que tienen palabra, significado y
 * página del diccionario (misma regla que RN-IDI-01); los demás se descartan al cargar.
 *
 * <p>El catálogo general de la interfaz es de HU-041; cuando exista, este archivo puede migrar a él
 * sin cambiar la plantilla, que solo pide términos por clave.
 */
public final class VocabularioShuar {

    public static final String ARCHIVO = "lunar/vocabulario-shuar.yml";

    /** Un término del diccionario con la página impresa donde aparece. */
    public record Termino(String clave, String shuar, String espanol, String categoria, int pagina) {}

    private final String fuente;
    private final String enlace;
    private final Map<String, Termino> porClave;

    private VocabularioShuar(String fuente, String enlace, Map<String, Termino> porClave) {
        this.fuente = fuente;
        this.enlace = enlace;
        this.porClave = porClave;
    }

    public static VocabularioShuar desdeClasspath() {
        return desde(new ClassPathResource(ARCHIVO));
    }

    @SuppressWarnings("unchecked")
    public static VocabularioShuar desde(Resource archivo) {
        YamlMapFactoryBean fabrica = new YamlMapFactoryBean();
        fabrica.setResources(archivo);
        Map<String, Object> raiz = fabrica.getObject();
        if (raiz == null) throw new IllegalStateException("No se pudo leer " + ARCHIVO);
        String fuente = texto(raiz.get("fuente"));
        Map<String, Termino> terminos = new LinkedHashMap<>();
        // Sin fuente general no se publica ningún término.
        if (!fuente.isEmpty()) {
            for (Object entrada : (List<Object>) raiz.getOrDefault("terminos", List.of())) {
                if (!(entrada instanceof Map<?, ?> datos)) continue;
                String clave = texto(datos.get("clave"));
                String shuar = texto(datos.get("shuar"));
                String espanol = texto(datos.get("espanol"));
                int pagina = pagina(datos.get("pagina"));
                if (clave.isEmpty() || shuar.isEmpty() || espanol.isEmpty() || pagina <= 0) continue;
                terminos.putIfAbsent(clave, new Termino(clave, shuar, espanol, texto(datos.get("categoria")), pagina));
            }
        }
        return new VocabularioShuar(fuente, texto(raiz.get("enlace")), Collections.unmodifiableMap(terminos));
    }

    public String fuente() {
        return fuente;
    }

    public String enlace() {
        return enlace;
    }

    public Optional<Termino> termino(String clave) {
        return Optional.ofNullable(porClave.get(clave));
    }

    /** Términos por clave, para que la plantilla pida {@code shuar['luna']} y muestre solo español si falta. */
    public Map<String, Termino> porClave() {
        return porClave;
    }

    /** Todos los términos en el orden del archivo. */
    public List<Termino> todos() {
        return List.copyOf(porClave.values());
    }

    private static String texto(Object valor) {
        return valor == null ? "" : String.valueOf(valor).strip();
    }

    private static int pagina(Object valor) {
        if (valor instanceof Number n) return n.intValue();
        try {
            return Integer.parseInt(texto(valor));
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
