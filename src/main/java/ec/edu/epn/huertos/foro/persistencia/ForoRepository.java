package ec.edu.epn.huertos.foro.persistencia;

import ec.edu.epn.huertos.foro.dominio.ContenidoForo.Decision;
import ec.edu.epn.huertos.foro.dominio.ContenidoForo.DestinoReporte;
import ec.edu.epn.huertos.foro.dominio.ContenidoForo.Reporte;
import ec.edu.epn.huertos.foro.dominio.ContenidoForo.Respuesta;
import ec.edu.epn.huertos.foro.dominio.ContenidoForo.Tema;
import java.sql.Types;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class ForoRepository {
    private static final String TEMAS = """
            SELECT t.id, t.titulo, t.texto, u.nombre_completo, t.creado_en,
                   (SELECT COUNT(*) FROM foro_respuesta r WHERE r.tema_id = t.id AND r.visible) AS respuestas,
                   EXISTS (SELECT 1 FROM foro_respuesta r WHERE r.tema_id = t.id AND r.visible AND r.generada_ia) AS respuesta_ia
            FROM foro_tema t JOIN usuario u ON u.id = t.autor_id
            """;
    private static final RowMapper<Tema> TEMA = (fila, numero) -> new Tema(
            fila.getLong("id"), fila.getString("titulo"), fila.getString("texto"),
            fila.getString("nombre_completo"), fila.getTimestamp("creado_en").toInstant(),
            fila.getLong("respuestas"), fila.getBoolean("respuesta_ia"));

    private final JdbcClient jdbc;

    public ForoRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public List<Tema> buscar(String consulta, long offset, int limite) {
        return jdbc.sql(TEMAS + """
                WHERE t.visible AND NOT EXISTS (
                    SELECT 1
                    FROM regexp_split_to_table(lower(:consulta COLLATE pg_catalog.pg_c_utf8), '[[:space:]]+') AS palabra
                    WHERE strpos(lower(t.titulo COLLATE pg_catalog.pg_c_utf8), palabra) = 0
                      AND strpos(lower(t.texto COLLATE pg_catalog.pg_c_utf8), palabra) = 0
                )
                ORDER BY t.creado_en DESC, t.id DESC LIMIT :limite OFFSET :offset
                """).param("consulta", consulta).param("limite", limite).param("offset", offset).query(TEMA).list();
    }

    public Optional<Tema> temaVisible(long temaId) {
        return jdbc.sql(TEMAS + "WHERE t.id = :temaId AND t.visible")
                .param("temaId", temaId).query(TEMA).optional();
    }

    public Optional<Boolean> bloquearTema(long temaId) {
        return jdbc.sql("SELECT visible FROM foro_tema WHERE id = :temaId FOR UPDATE")
                .param("temaId", temaId).query(Boolean.class).optional();
    }

    public boolean respuestaVisible(long temaId, long respuestaId) {
        return jdbc.sql("SELECT visible FROM foro_respuesta WHERE id = :id AND tema_id = :tema")
                .param("id", respuestaId).param("tema", temaId).query(Boolean.class).optional().orElse(false);
    }

    public List<Respuesta> respuestasVisibles(long temaId) {
        return jdbc.sql("""
                SELECT r.id, r.texto, u.nombre_completo, r.creado_en, r.generada_ia
                FROM foro_respuesta r LEFT JOIN usuario u ON u.id = r.autor_id
                WHERE r.tema_id = :temaId AND r.visible
                ORDER BY r.generada_ia DESC, r.creado_en, r.id
                """).param("temaId", temaId).query((fila, numero) -> new Respuesta(
                    fila.getLong("id"), fila.getString("texto"), fila.getString("nombre_completo"),
                    fila.getTimestamp("creado_en").toInstant(), fila.getBoolean("generada_ia"))).list();
    }

    public long temasPublicados(long autor, OffsetDateTime inicio, OffsetDateTime fin) {
        return jdbc.sql("""
                SELECT count(*) FROM foro_tema
                WHERE autor_id = :autor AND creado_en >= :inicio AND creado_en < :fin
                """).param("autor", autor).param("inicio", inicio).param("fin", fin).query(Long.class).single();
    }

    public long insertarTema(long autor, String titulo, String texto, OffsetDateTime creadoEn) {
        return jdbc.sql("""
                INSERT INTO foro_tema (autor_id, titulo, texto, creado_en)
                VALUES (:autor, :titulo, :texto, :creadoEn) RETURNING id
                """).param("autor", autor).param("titulo", titulo).param("texto", texto)
                .param("creadoEn", creadoEn).query(Long.class).single();
    }

    public void insertarRespuesta(long tema, long autor, String texto) {
        jdbc.sql("INSERT INTO foro_respuesta (tema_id, autor_id, texto) VALUES (:tema, :autor, :texto)")
                .param("tema", tema).param("autor", autor).param("texto", texto).update();
    }

    public void insertarReporte(long tema, Long respuesta, long autor, String motivo) {
        jdbc.sql("""
                INSERT INTO foro_reporte (tema_id, respuesta_id, informante_id, motivo)
                VALUES (:tema, :respuesta, :autor, :motivo)
                """).param("tema", tema).param("respuesta", respuesta, Types.BIGINT).param("autor", autor)
                .param("motivo", motivo).update();
    }

    public List<Reporte> reportes(long offset, int limite) {
        return jdbc.sql("""
                SELECT p.id, t.titulo, COALESCE(r.texto, t.texto) AS contenido,
                       p.respuesta_id IS NOT NULL AS respuesta,
                       COALESCE(r.visible, t.visible) AS visible, t.visible AS tema_visible,
                       p.motivo, u.nombre_completo, p.creado_en
                FROM foro_reporte p JOIN foro_tema t ON p.tema_id = t.id
                LEFT JOIN foro_respuesta r ON r.id = p.respuesta_id
                JOIN usuario u ON u.id = p.informante_id
                ORDER BY p.creado_en DESC, p.id DESC LIMIT :limite OFFSET :offset
                """).param("limite", limite).param("offset", offset).query((fila, numero) -> new Reporte(
                    fila.getLong("id"), fila.getString("titulo"), fila.getString("contenido"),
                    fila.getBoolean("respuesta"), fila.getBoolean("visible"), fila.getBoolean("tema_visible"),
                    fila.getString("motivo"), fila.getString("nombre_completo"),
                    fila.getTimestamp("creado_en").toInstant(), List.of())).list();
    }

    public List<Decision> decisiones(List<Long> reportes) {
        return jdbc.sql("""
                SELECT d.reporte_id, u.nombre_completo, d.visible, d.decidida_en
                FROM foro_decision d JOIN usuario u ON u.id = d.revisor_id
                WHERE d.reporte_id IN (:reportes)
                ORDER BY d.decidida_en DESC, d.id DESC
                """).param("reportes", reportes).query((fila, numero) -> new Decision(
                    fila.getLong("reporte_id"), fila.getString("nombre_completo"), fila.getBoolean("visible"),
                    fila.getTimestamp("decidida_en").toInstant())).list();
    }

    public Optional<DestinoReporte> destinoReporte(long id) {
        return jdbc.sql("SELECT tema_id, respuesta_id FROM foro_reporte WHERE id = :id")
                .param("id", id).query((fila, numero) -> new DestinoReporte(
                    fila.getLong("tema_id"), fila.getObject("respuesta_id", Long.class))).optional();
    }

    public boolean actualizarVisibilidad(DestinoReporte destino, boolean visible) {
        if (destino.respuestaId() == null) {
            return jdbc.sql("UPDATE foro_tema SET visible = :visible WHERE id = :id AND visible <> :visible")
                    .param("visible", visible).param("id", destino.temaId()).update() == 1;
        }
        return jdbc.sql("UPDATE foro_respuesta SET visible = :visible WHERE id = :id AND visible <> :visible")
                .param("visible", visible).param("id", destino.respuestaId()).update() == 1;
    }

    public void registrarDecision(long reporte, long revisor, boolean visible) {
        jdbc.sql("""
                INSERT INTO foro_decision (reporte_id, revisor_id, visible) VALUES (:reporte, :revisor, :visible)
                """).param("reporte", reporte).param("revisor", revisor).param("visible", visible).update();
    }
}
