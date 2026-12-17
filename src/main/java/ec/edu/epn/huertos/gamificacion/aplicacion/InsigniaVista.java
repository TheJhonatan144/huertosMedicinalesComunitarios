package ec.edu.epn.huertos.gamificacion.aplicacion;

/**
 * Una insignia en la vitrina: obtenida o bloqueada. {@code avance} dice cuánto falta cuando todavía no se obtiene
 * y {@code nueva} es verdadero hasta que la persona ve el aviso.
 */
public record InsigniaVista(String codigo, String titulo, String condicion, String icono, boolean obtenida,
                            String fecha, boolean nueva, String avance) {}
