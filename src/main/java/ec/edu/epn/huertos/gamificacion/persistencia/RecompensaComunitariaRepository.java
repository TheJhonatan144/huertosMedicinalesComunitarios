package ec.edu.epn.huertos.gamificacion.persistencia;
import ec.edu.epn.huertos.gamificacion.aplicacion.PuntosComunidad;
import ec.edu.epn.huertos.gamificacion.dominio.RecompensaComunitaria;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RecompensaComunitariaRepository extends JpaRepository<RecompensaComunitaria, Long> {

    boolean existsByActividadId(Long actividadId);

    Optional<RecompensaComunitaria> findByActividadId(Long actividadId);

    boolean existsByComunidadIdAndMotivo(Long comunidadId, String motivo);

    /** Registra el bono de racha; devuelve 0 si la comunidad ya lo tenía (único en base de datos). */
    @Modifying
    @Query(value = "insert into recompensa_comunitaria (comunidad_id, puntos, progreso, motivo) values (:comunidadId,"
            + " :puntos, 0, 'BONO_RACHA') on conflict (comunidad_id) where motivo = 'BONO_RACHA' do nothing",
            nativeQuery = true)
    int otorgarBonoRacha(@Param("comunidadId") Long comunidadId, @Param("puntos") int puntos);

    @Query("select coalesce(sum(r.puntos), 0L) from RecompensaComunitaria r where r.comunidadId = :comunidadId")
    long totalPuntos(@Param("comunidadId") Long comunidadId);

    @Query("select coalesce(sum(r.progreso), 0L) from RecompensaComunitaria r where r.comunidadId = :comunidadId")
    long totalProgreso(@Param("comunidadId") Long comunidadId);

    /** Ranking comunitario: solo puntos comunitarios, incluyendo comunidades con cero puntos. */
    @Query("""
            select new ec.edu.epn.huertos.gamificacion.aplicacion.PuntosComunidad(c.id, c.nombre, c.provincia, coalesce(sum(r.puntos), 0L))
            from ec.edu.epn.huertos.comunidades.dominio.Comunidad c
              left join RecompensaComunitaria r on r.comunidadId = c.id
            where c.activa = true and c.eliminacionPendiente = false
            group by c.id, c.nombre, c.provincia
            order by coalesce(sum(r.puntos), 0L) desc, c.nombre asc
            """)
    List<PuntosComunidad> puntosPorComunidad();
}
