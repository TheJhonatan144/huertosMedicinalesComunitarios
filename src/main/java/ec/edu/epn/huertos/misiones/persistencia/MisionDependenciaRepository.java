package ec.edu.epn.huertos.misiones.persistencia;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public class MisionDependenciaRepository {
    private final JdbcTemplate jdbc;

    public MisionDependenciaRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public boolean tieneDependencias(Long plantillaId) {
        return Boolean.TRUE.equals(
                jdbc.queryForObject(
                        "select count(*) > 0 from mision_dependencia where mision_id = ?",
                        Boolean.class,
                        plantillaId));
    }

    public Long plantillaDisponible(Long id, Long huerto) {
        return jdbc.queryForObject(
                "select plantilla_id from mision_huerto where id = ? and huerto_id = ? and estado ="
                        + " 'DISPONIBLE'",
                Long.class,
                id,
                huerto);
    }

    public List<Long> requisitos(Long plantillaId) {
        return jdbc.queryForList(
                "select depende_de_id from mision_dependencia where mision_id = ?",
                Long.class,
                plantillaId);
    }

    public void habilitar(Long id) {
        jdbc.update("update mision_huerto set estado = 'DISPONIBLE' where id = ?", id);
    }

    /** Abre el reto de un periodo; si otra petición ya lo abrió, no hace nada (único por huerto, plantilla y periodo). */
    public void abrirPeriodo(Long huertoId, Long plantillaId, LocalDate periodo) {
        jdbc.update(
                "insert into mision_huerto (huerto_id, plantilla_id, estado, periodo) values (?, ?,"
                        + " 'DISPONIBLE', ?) on conflict (huerto_id, plantilla_id, periodo) do nothing",
                huertoId,
                plantillaId,
                periodo);
    }

    /** Descarta los periodos anteriores que nadie llegó a empezar; los que tienen actividad se conservan. */
    public void descartarPeriodosSinUsar(Long huertoId, Long plantillaId, LocalDate periodoActual) {
        jdbc.update(
                "delete from mision_huerto where huerto_id = ? and plantilla_id = ? and periodo < ?"
                        + " and estado = 'DISPONIBLE' and actividad_id is null",
                huertoId,
                plantillaId,
                periodoActual);
    }

    /** Verdadero si todas las misiones únicas del huerto (la ruta de inicio) están completadas. */
    public boolean rutaCompleta(Long huertoId) {
        return Boolean.TRUE.equals(
                jdbc.queryForObject(
                        "select count(*) > 0 and count(*) = count(*) filter (where m.estado ="
                                + " 'COMPLETADA') from mision_huerto m join mision_plantilla p on"
                                + " p.id = m.plantilla_id where m.huerto_id = ? and p.recurrencia ="
                                + " 'UNICA'",
                        Boolean.class,
                        huertoId));
    }

    /** Misiones de la ruta de inicio: {completadas, total}. */
    public int[] progresoRuta(Long huertoId) {
        return jdbc.queryForObject(
                "select count(*) filter (where m.estado = 'COMPLETADA'), count(*) from mision_huerto m join"
                        + " mision_plantilla p on p.id = m.plantilla_id where m.huerto_id = ? and p.recurrencia ="
                        + " 'UNICA'",
                (rs, fila) -> new int[] {rs.getInt(1), rs.getInt(2)},
                huertoId);
    }
}
