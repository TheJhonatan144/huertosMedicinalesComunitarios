package ec.edu.epn.huertos.foro.aplicacion;

/** El servicio de IA no pudo responder. El mensaje no debe incluir el contenido de la consulta. */
public class GeneracionIaException extends RuntimeException {
    public GeneracionIaException(String mensaje) {
        super(mensaje);
    }

    public GeneracionIaException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
