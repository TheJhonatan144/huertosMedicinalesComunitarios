package ec.edu.epn.huertos.actividades.persistencia;
import ec.edu.epn.huertos.actividades.dominio.Actividad;
import jakarta.persistence.LockModeType;
import ec.edu.epn.huertos.actividades.dominio.TipoActividad;
import ec.edu.epn.huertos.evidencias.dominio.EstadoRevision;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ActividadRepository extends JpaRepository<Actividad, Long> {

    List<Actividad> findByComunidadIdOrderByCreadaEnDesc(Long comunidadId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from Actividad a where a.id = :id")
    Optional<Actividad> bloquearPorId(@Param("id") Long id);

    /** Días en que la comunidad tiene una actividad de ese tipo en ese estado (por la fecha de la actividad). */
    @Query("select distinct a.fechaActividad from Actividad a where a.comunidadId = :comunidadId"
            + " and a.tipo = :tipo and a.estado = :estado")
    List<LocalDate> fechasDe(@Param("comunidadId") Long comunidadId, @Param("tipo") TipoActividad tipo,
                             @Param("estado") EstadoRevision estado);
}
