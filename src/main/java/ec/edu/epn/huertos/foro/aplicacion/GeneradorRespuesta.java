package ec.edu.epn.huertos.foro.aplicacion;

/**
 * Puerto hacia el servicio de IA del foro. Cambiar de proveedor es crear otra implementación
 * ({@code @Component}); las pruebas usan una que devuelve una respuesta fija.
 *
 * <p>Recibe solo el título y el texto de la pregunta, ya sin datos personales. La implementación real
 * debe usar {@code InstruccionesIa.SISTEMA} y fijar su propio tiempo máximo de conexión y lectura.
 */
public interface GeneradorRespuesta {
    /**
     * @return el texto de la respuesta
     * @throws GeneracionIaException si el servicio no puede responder
     */
    String generar(String titulo, String texto);
}
