package ec.edu.epn.huertos.gamificacion.aplicacion;
import ec.edu.epn.huertos.actividades.dominio.TipoActividad;
import ec.edu.epn.huertos.actividades.persistencia.ActividadRepository;
import ec.edu.epn.huertos.compartido.dominio.Fechas;
import ec.edu.epn.huertos.evidencias.dominio.EstadoRevision;
import ec.edu.epn.huertos.gamificacion.dominio.Racha;
import ec.edu.epn.huertos.gamificacion.persistencia.RecompensaComunitariaRepository;
import java.time.LocalDate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Racha de riego de una comunidad y su bono de constancia. */
@Service
@org.springframework.transaction.annotation.Transactional(readOnly = true)
public class RachaServicio {

    private static final String BONO = "BONO_RACHA";

    private final ActividadRepository actividades;
    private final RecompensaComunitariaRepository comunitarias;

    public RachaServicio(ActividadRepository actividades, RecompensaComunitariaRepository comunitarias) {
        this.actividades = actividades;
        this.comunitarias = comunitarias;
    }

    public record EstadoRacha(Racha racha, boolean bonoObtenido) {}

    @Transactional(readOnly = true)
    public Racha de(Long comunidadId) {
        return de(comunidadId, Fechas.hoy());
    }

    @Transactional(readOnly = true)
    public Racha de(Long comunidadId, LocalDate hoy) {
        return Racha.calcular(actividades.fechasDe(comunidadId, TipoActividad.RIEGO, EstadoRevision.APROBADA), hoy);
    }

    @Transactional(readOnly = true)
    public EstadoRacha estado(Long comunidadId) {
        return new EstadoRacha(de(comunidadId), comunitarias.existsByComunidadIdAndMotivo(comunidadId, BONO));
    }

    /**
     * Otorga el bono la primera vez que la comunidad logra siete días seguidos. Se invoca dentro de la
     * transacción de la aprobación; repetirlo no duplica nada porque la base de datos admite un solo bono.
     */
    @Transactional
    public boolean otorgarBonoSiCorresponde(Long comunidadId, LocalDate hoy) {
        return de(comunidadId, hoy).mereceBono() && comunitarias.otorgarBonoRacha(comunidadId, Racha.BONO_PUNTOS) > 0;
    }
}
