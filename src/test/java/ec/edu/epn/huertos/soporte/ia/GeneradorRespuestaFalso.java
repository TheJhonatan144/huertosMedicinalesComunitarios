package ec.edu.epn.huertos.soporte.ia;

import ec.edu.epn.huertos.foro.aplicacion.GeneradorRespuesta;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/** Generador de pruebas: respuesta fija, con opción de fallar o demorarse. Registra lo que recibe. */
public class GeneradorRespuestaFalso implements GeneradorRespuesta {
    public static final String RESPUESTA_FIJA =
            "Para cuidar tu huerto, riega temprano y mantén el suelo húmedo, no encharcado.";

    public record Consulta(String titulo, String texto) {}

    private final List<Consulta> consultas = new CopyOnWriteArrayList<>();
    private volatile String respuesta = RESPUESTA_FIJA;
    private volatile RuntimeException fallo;
    private volatile long demoraMs;

    public void reiniciar() {
        consultas.clear();
        respuesta = RESPUESTA_FIJA;
        fallo = null;
        demoraMs = 0;
    }

    public void responder(String texto) { this.respuesta = texto; }
    public void fallarCon(RuntimeException error) { this.fallo = error; }
    public void demorar(long milisegundos) { this.demoraMs = milisegundos; }
    public List<Consulta> consultas() { return List.copyOf(consultas); }

    @Override
    public String generar(String titulo, String texto) {
        consultas.add(new Consulta(titulo, texto)); // se registra al llegar, aunque luego falle o se demore
        try {
            if (demoraMs > 0) Thread.sleep(demoraMs);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        if (fallo != null) throw fallo;
        return respuesta;
    }
}
