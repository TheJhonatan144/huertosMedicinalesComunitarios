package ec.edu.epn.huertos.foro.configuracion;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Parámetros de la respuesta automática del foro (RF-FOR-02).
 *
 * <p>La clave se lee de la variable de entorno {@code FORO_IA_CLAVE}; nunca se escribe en el repositorio.
 */
@ConfigurationProperties("app.foro.ia")
public record PropiedadesForoIa(String clave, String modelo, int plazoSegundos) {
    private static final int PLAZO_POR_DEFECTO = 20;

    public PropiedadesForoIa {
        clave = clave == null ? "" : clave.strip();
        modelo = modelo == null ? "" : modelo.strip();
        if (plazoSegundos < 1) {
            plazoSegundos = PLAZO_POR_DEFECTO;
        }
    }

    public boolean tieneClave() {
        return !clave.isEmpty();
    }

    /** Evita que la clave aparezca en registros o mensajes de error. */
    @Override
    public String toString() {
        return "PropiedadesForoIa[clave=" + (tieneClave() ? "***" : "(vacía)") + ", modelo=" + modelo + ", plazoSegundos=" + plazoSegundos + "]";
    }
}
