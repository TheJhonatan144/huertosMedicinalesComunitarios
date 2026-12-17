package ec.edu.epn.huertos.foro.persistencia;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class ForoIaRepository {
    private final JdbcClient jdbc;

    public ForoIaRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /**
     * Guarda la respuesta automática (generada_ia = true, sin autor). No inserta si el tema ya no es visible
     * o si ya tiene una respuesta automática.
     *
     * @return {@code true} si se guardó
     */
    public boolean insertar(long temaId, String texto) {
        return jdbc.sql("""
                INSERT INTO foro_respuesta (tema_id, autor_id, texto, generada_ia)
                SELECT t.id, CAST(NULL AS BIGINT), :texto, TRUE
                FROM foro_tema t
                WHERE t.id = :tema AND t.visible
                  AND NOT EXISTS (SELECT 1 FROM foro_respuesta r WHERE r.tema_id = t.id AND r.generada_ia)
                """).param("tema", temaId).param("texto", texto).update() == 1;
    }
}
