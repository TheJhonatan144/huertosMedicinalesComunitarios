package ec.edu.epn.huertos.gamificacion.dominio;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

/**
 * Puntos comunitarios y progreso del huerto. Por lo general nacen de una actividad aprobada (UNIQUE impide
 * duplicarlos); el bono de racha no tiene actividad y se otorga una sola vez por comunidad.
 */
@Entity
@Table(name = "recompensa_comunitaria")
public class RecompensaComunitaria {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "actividad_id", unique = true, updatable = false)
    private Long actividadId;

    @Column(name = "comunidad_id", nullable = false, updatable = false)
    private Long comunidadId;

    @Column(nullable = false, updatable = false)
    private int puntos;

    @Column(nullable = false, updatable = false)
    private int progreso;

    @Column(nullable = false, length = 12, updatable = false)
    private String motivo = "ACTIVIDAD";

    @Column(name = "creada_en", nullable = false, updatable = false)
    private Instant creadaEn = Instant.now();

    protected RecompensaComunitaria() {
    }

    public RecompensaComunitaria(Long actividadId, Long comunidadId, int puntos, int progreso) {
        this.actividadId = actividadId;
        this.comunidadId = comunidadId;
        this.puntos = puntos;
        this.progreso = progreso;
    }

    public Long getComunidadId() {
        return comunidadId;
    }

    public String getMotivo() {
        return motivo;
    }

    public Long getActividadId() {
        return actividadId;
    }

    public int getPuntos() {
        return puntos;
    }

    public int getProgreso() {
        return progreso;
    }
}
