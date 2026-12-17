package ec.edu.epn.huertos.foro.dominio;

import java.util.regex.Pattern;

/**
 * Quita de la consulta los datos personales más comunes antes de enviarla al proveedor de IA (RNF-IA-01).
 * Es una red de seguridad: el servicio solo envía además el título y el texto, nunca el autor.
 */
public final class LimpiezaConsulta {
    private static final Pattern CORREO = Pattern.compile("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}");
    /** Secuencias de 7 o más dígitos (teléfonos, cédulas), con separadores opcionales. */
    private static final Pattern NUMERO = Pattern.compile("\\+?\\d(?:[\\s().-]?\\d){6,}");

    private LimpiezaConsulta() {}

    public static String limpiar(String texto) {
        if (texto == null) {
            return "";
        }
        String sinCorreos = CORREO.matcher(texto).replaceAll("[correo omitido]");
        return NUMERO.matcher(sinCorreos).replaceAll("[número omitido]");
    }
}
