package ec.edu.epn.huertos.gamificacion.aplicacion;
import ec.edu.epn.huertos.actividades.dominio.Actividad;
import ec.edu.epn.huertos.actividades.dominio.TipoActividad;
import ec.edu.epn.huertos.compartido.dominio.Fechas;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Recompensas que se evalúan después de aprobar una actividad: bono de racha e insignias. */
@Service
@org.springframework.transaction.annotation.Transactional(readOnly = true)
public class LogrosServicio {

    private final RachaServicio rachas;
    private final InsigniaServicio insignias;

    public LogrosServicio(RachaServicio rachas, InsigniaServicio insignias) {
        this.rachas = rachas;
        this.insignias = insignias;
    }

    /**
     * Debe invocarse dentro de la transacción de la aprobación, con la actividad y la misión ya actualizadas en
     * base de datos. Los puntos de la actividad siguen otorgándose solo por {@link GamificacionServicio#otorgar}.
     */
    @Transactional
    public void registrarAprobacion(Actividad actividad) {
        if (actividad.getTipo() == TipoActividad.RIEGO) {
            rachas.otorgarBonoSiCorresponde(actividad.getComunidadId(), Fechas.hoy());
        }
        insignias.evaluarTras(actividad);
    }
}
