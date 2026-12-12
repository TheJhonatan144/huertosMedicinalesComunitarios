package ec.edu.epn.huertos.lunar.aplicacion;

import ec.edu.epn.huertos.lunar.dominio.PeriodoLunar;

import org.springframework.beans.factory.config.YamlMapFactoryBean;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Catálogo de labores tradicionales por periodo lunar, leído del archivo de configuración
 * {@code lunar/labores-lunares.yml}. Los textos no se escriben en las plantillas.
 */
public final class LaboresLunares {

    public static final String ARCHIVO = "lunar/labores-lunares.yml";

    /** Labores de un periodo; {@code tieneFuente()} decide si la pantalla puede mostrarlas. */
    public record Labores(PeriodoLunar periodo, List<String> labores, String fuente, boolean acordado) {
        public boolean tieneFuente() {
            return !fuente.isBlank() && !labores.isEmpty();
        }
    }

    private final String aviso;
    private final Map<PeriodoLunar, Labores> porPeriodo;

    private LaboresLunares(String aviso, Map<PeriodoLunar, Labores> porPeriodo) {
        this.aviso = aviso;
        this.porPeriodo = porPeriodo;
    }

    public static LaboresLunares desdeClasspath() {
        return desde(new ClassPathResource(ARCHIVO));
    }

    @SuppressWarnings("unchecked")
    public static LaboresLunares desde(Resource archivo) {
        YamlMapFactoryBean fabrica = new YamlMapFactoryBean();
        fabrica.setResources(archivo);
        Map<String, Object> raiz = fabrica.getObject();
        if (raiz == null) throw new IllegalStateException("No se pudo leer " + ARCHIVO);
        Map<String, Object> periodos = (Map<String, Object>) raiz.getOrDefault("periodos", Map.of());
        Map<PeriodoLunar, Labores> resultado = new EnumMap<>(PeriodoLunar.class);
        for (PeriodoLunar periodo : PeriodoLunar.values()) {
            Map<String, Object> datos = (Map<String, Object>) periodos.getOrDefault(periodo.name(), Map.of());
            List<String> labores =
                    ((List<Object>) datos.getOrDefault("labores", List.of()))
                            .stream()
                            .map(String::valueOf)
                            .map(String::strip)
                            .filter(texto -> !texto.isEmpty())
                            .toList();
            String fuente = String.valueOf(datos.getOrDefault("fuente", "")).strip();
            boolean acordado = "ACORDADO".equals(String.valueOf(datos.getOrDefault("estado", "")).strip());
            resultado.put(periodo, new Labores(periodo, labores, fuente, acordado));
        }
        return new LaboresLunares(String.valueOf(raiz.getOrDefault("aviso", "")).strip(), resultado);
    }

    public String aviso() {
        return aviso;
    }

    public Labores de(PeriodoLunar periodo) {
        return porPeriodo.get(periodo);
    }

    public List<Labores> todas() {
        return List.copyOf(porPeriodo.values());
    }
}
