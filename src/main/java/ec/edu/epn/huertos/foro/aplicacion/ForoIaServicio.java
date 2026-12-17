package ec.edu.epn.huertos.foro.aplicacion;

import ec.edu.epn.huertos.foro.configuracion.PropiedadesForoIa;
import ec.edu.epn.huertos.foro.dominio.ContenidoForo.Tema;
import ec.edu.epn.huertos.foro.dominio.LimpiezaConsulta;
import ec.edu.epn.huertos.foro.persistencia.ForoIaRepository;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Pide y guarda la primera respuesta automática de un tema (RF-FOR-02).
 *
 * <p>Se llama después de que {@link ForoServicio#publicarTema} confirmó el guardado. Nunca lanza
 * excepciones: si la IA falla, no está configurada o tarda más del plazo, el tema sigue publicado.
 * Se declara sin transacción para que la espera por la IA no mantenga una conexión de base de datos abierta.
 */
@Service
@Transactional(propagation = Propagation.NOT_SUPPORTED)
public class ForoIaServicio {
    private static final Logger LOG = LoggerFactory.getLogger(ForoIaServicio.class);
    private static final int MAXIMO_RESPUESTA = 2000;
    private static final ExecutorService EJECUTOR = Executors.newVirtualThreadPerTaskExecutor();

    private final ForoServicio foro;
    private final ForoIaRepository respuestas;
    private final ObjectProvider<GeneradorRespuesta> generador;
    private final PropiedadesForoIa propiedades;

    public ForoIaServicio(ForoServicio foro, ForoIaRepository respuestas,
                          ObjectProvider<GeneradorRespuesta> generador, PropiedadesForoIa propiedades) {
        this.foro = foro;
        this.respuestas = respuestas;
        this.generador = generador;
        this.propiedades = propiedades;
    }

    /** @return {@code true} si la respuesta automática quedó guardada */
    public boolean responderAutomaticamente(long temaId) {
        try {
            GeneradorRespuesta servicio = generador.getIfAvailable();
            if (servicio == null) {
                LOG.warn("No hay un proveedor de IA configurado para el foro.");
                return false;
            }
            Tema tema = foro.hilo(temaId).tema();
            String respuesta = generarConPlazo(servicio,
                    LimpiezaConsulta.limpiar(tema.titulo()), LimpiezaConsulta.limpiar(tema.texto()));
            return respuestas.insertar(temaId, ajustar(respuesta));
        } catch (RuntimeException e) {
            // No se registra el contenido de la consulta ni de la respuesta.
            LOG.warn("Respuesta de IA no disponible para el tema {}: {}", temaId,
                    e instanceof GeneracionIaException ? e.getMessage() : e.getClass().getSimpleName());
            return false;
        }
    }

    private String generarConPlazo(GeneradorRespuesta servicio, String titulo, String texto) {
        int plazo = propiedades.plazoSegundos();
        CompletableFuture<String> tarea = CompletableFuture.supplyAsync(() -> servicio.generar(titulo, texto), EJECUTOR);
        try {
            return tarea.get(plazo, TimeUnit.SECONDS);
        } catch (TimeoutException e) {
            tarea.cancel(true);
            throw new GeneracionIaException("La IA no respondió en " + plazo + " segundos.", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            tarea.cancel(true);
            throw new GeneracionIaException("Se interrumpió la espera de la IA.", e);
        } catch (ExecutionException e) {
            throw new GeneracionIaException("El servicio de IA devolvió un error.", e.getCause());
        }
    }

    private static String ajustar(String respuesta) {
        String texto = respuesta == null ? "" : respuesta.strip();
        if (texto.length() < 2) {
            throw new GeneracionIaException("La IA devolvió una respuesta vacía.");
        }
        if (texto.length() <= MAXIMO_RESPUESTA) {
            return texto;
        }
        int corte = MAXIMO_RESPUESTA - 1;
        if (Character.isHighSurrogate(texto.charAt(corte - 1))) {
            corte--;
        }
        return texto.substring(0, corte).stripTrailing() + "…";
    }
}
