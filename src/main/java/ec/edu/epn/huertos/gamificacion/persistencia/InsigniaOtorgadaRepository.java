package ec.edu.epn.huertos.gamificacion.persistencia;
import ec.edu.epn.huertos.gamificacion.dominio.InsigniaOtorgada;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface InsigniaOtorgadaRepository extends JpaRepository<InsigniaOtorgada, Long> {

    List<InsigniaOtorgada> findByIntegranteId(Long integranteId);

    List<InsigniaOtorgada> findByComunidadIdAndIntegranteIdIsNull(Long comunidadId);

    /** Otorga la insignia individual; devuelve 0 si ya la tenía (único en base de datos). */
    @Modifying
    @Query(value = "insert into insignia_otorgada (codigo, comunidad_id, integrante_id) values (:codigo, :comunidadId,"
            + " :integranteId) on conflict (codigo, integrante_id) where integrante_id is not null do nothing",
            nativeQuery = true)
    int otorgarIndividual(@Param("codigo") String codigo, @Param("comunidadId") Long comunidadId,
                          @Param("integranteId") Long integranteId);

    /** Otorga la insignia a la comunidad; devuelve 0 si ya la tenía. */
    @Modifying
    @Query(value = "insert into insignia_otorgada (codigo, comunidad_id) values (:codigo, :comunidadId)"
            + " on conflict (codigo, comunidad_id) where integrante_id is null do nothing",
            nativeQuery = true)
    int otorgarComunitaria(@Param("codigo") String codigo, @Param("comunidadId") Long comunidadId);

    @Modifying
    @Query("update InsigniaOtorgada i set i.vista = true where i.integranteId = :integranteId and i.vista = false")
    int marcarVistasDeIntegrante(@Param("integranteId") Long integranteId);

    @Modifying
    @Query("update InsigniaOtorgada i set i.vista = true where i.comunidadId = :comunidadId and i.integranteId is null"
            + " and i.vista = false")
    int marcarVistasDeComunidad(@Param("comunidadId") Long comunidadId);
}
