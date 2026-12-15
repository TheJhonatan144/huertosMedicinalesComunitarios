package ec.edu.epn.huertos.gamificacion.persistencia;
import ec.edu.epn.huertos.gamificacion.dominio.RecompensaIndividual;
import ec.edu.epn.huertos.gamificacion.aplicacion.PuntosIntegrante;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RecompensaIndividualRepository extends JpaRepository<RecompensaIndividual, Long> {

    @Query("select coalesce(sum(r.puntos), 0L) from RecompensaIndividual r where r.integranteId = :integranteId")
    long totalPuntos(@Param("integranteId") Long integranteId);

    @Query("""
            select new ec.edu.epn.huertos.gamificacion.aplicacion.PuntosIntegrante(
                i.id, u.nombreCompleto, coalesce(sum(r.puntos), 0L))
            from Integrante i join Usuario u on u.id = i.usuarioId
            left join RecompensaIndividual r on r.integranteId = i.id
            where i.comunidadId = :comunidadId and i.activo = true
            group by i.id, u.nombreCompleto
            order by coalesce(sum(r.puntos), 0L) desc, u.nombreCompleto asc, i.id asc
            """)
    List<PuntosIntegrante> puntosPorIntegrante(@Param("comunidadId") Long comunidadId);

    List<RecompensaIndividual> findByActividadId(Long actividadId);

    List<RecompensaIndividual> findByIntegranteIdOrderByIdDesc(Long integranteId);
}
