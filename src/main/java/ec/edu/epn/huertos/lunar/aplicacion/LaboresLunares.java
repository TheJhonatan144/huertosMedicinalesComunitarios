package ec.edu.epn.huertos.lunar.aplicacion;

import ec.edu.epn.huertos.actividades.dominio.TipoActividad;
import ec.edu.epn.huertos.lunar.dominio.PeriodoLunar;

import org.springframework.beans.factory.config.YamlMapFactoryBean;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Catálogo de labores tradicionales por periodo lunar, leído del archivo de configuración
 * {@code lunar/labores-lunares.yml}. Cada labor trae su fuente y, si corresponde, el tipo de
 * actividad del huerto con el que se registra. Los textos no se escriben en las plantillas.
 */
public final class LaboresLunares {

    public static final String ARCHIVO = "lunar/labores-lunares.yml";

    /** Una labor con su fuente citable; {@code actividad} es null si no equivale a ningún tipo. */
    public record Labor(String texto, TipoActividad actividad, String fuente) {
        public boolean tieneActividad() {
            return actividad != null;
        }
    }

    /** Labores de un periodo; solo contiene labores con fuente. */
    public record Labores(PeriodoLunar periodo, List<Labor> labores, boolean acordado) {
        public boolean tieneFuente() {
            return !labores.isEmpty();
        }

        /** Fuentes distintas del periodo, en el orden en que aparecen. */
        public List<String> fuentes() {
            return labores.stream().map(Labor::fuente).distinct().toList();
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
        Map<String, Object> fuentes = mapa(raiz.get("fuentes"));
        Map<String, Object> periodos = mapa(raiz.get("periodos"));
        Map<PeriodoLunar, Labores> resultado = new EnumMap<>(PeriodoLunar.class);
        for (PeriodoLunar periodo : PeriodoLunar.values()) {
            Map<String, Object> datos = mapa(periodos.get(periodo.name()));
            List<Labor> labores = new ArrayList<>();
            Object lista = datos.get("labores");
            if (lista instanceof List<?> elementos)
                for (Object elemento : elementos) {
                    Labor labor = labor(mapa(elemento), fuentes);
                    if (labor != null) labores.add(labor);
                }
            boolean acordado = "ACORDADO".equals(texto(datos.get("estado")));
            resultado.put(periodo, new Labores(periodo, List.copyOf(labores), acordado));
        }
        return new LaboresLunares(texto(raiz.get("aviso")), resultado);
    }

    /** Labor válida o null si le falta el texto o su fuente no está en la lista de fuentes. */
    private static Labor labor(Map<String, Object> datos, Map<String, Object> fuentes) {
        String texto = texto(datos.get("texto"));
        String fuente = texto(fuentes.get(texto(datos.get("fuente"))));
        if (texto.isEmpty() || fuente.isEmpty()) return null;
        return new Labor(texto, actividad(texto(datos.get("actividad"))), fuente);
    }

    private static TipoActividad actividad(String nombre) {
        for (TipoActividad tipo : TipoActividad.values()) if (tipo.name().equals(nombre)) return tipo;
        return null;
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> mapa(Object valor) {
        return valor instanceof Map<?, ?> m ? (Map<String, Object>) m : Map.of();
    }

    private static String texto(Object valor) {
        return valor == null ? "" : String.valueOf(valor).strip();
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
