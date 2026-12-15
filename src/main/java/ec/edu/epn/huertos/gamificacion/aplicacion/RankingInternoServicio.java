package ec.edu.epn.huertos.gamificacion.aplicacion;

import ec.edu.epn.huertos.comunidades.aplicacion.ComunidadServicio;
import ec.edu.epn.huertos.comunidades.dominio.Integrante;
import ec.edu.epn.huertos.gamificacion.persistencia.RecompensaIndividualRepository;
import java.util.ArrayList;
import java.util.List;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class RankingInternoServicio {
    private final ComunidadServicio comunidades;
    private final RecompensaIndividualRepository recompensas;
    private final GamificacionServicio gamificacion;

    public RankingInternoServicio(ComunidadServicio comunidades, RecompensaIndividualRepository recompensas,
                                  GamificacionServicio gamificacion) {
        this.comunidades = comunidades;
        this.recompensas = recompensas;
        this.gamificacion = gamificacion;
    }

    public record RankingComunidad(String comunidad, List<FilaRankingInterno> filas) { }

    public RankingComunidad paraGestor(Long usuarioId) {
        return crear(comunidades.gestorDe(usuarioId));
    }

    public RankingComunidad paraParticipante(Long usuarioId) {
        Integrante integrante = comunidades.participanteDe(usuarioId);
        if (!integrante.isActivo()) throw new AccessDeniedException("Solo integrantes activos pueden consultar el ranking");
        return crear(integrante);
    }

    private RankingComunidad crear(Integrante actual) {
        Long comunidadId = actual.getComunidadId();
        var filas = new ArrayList<FilaRankingInterno>();
        long anterior = -1;
        int puesto = 0;
        for (PuntosIntegrante p : recompensas.puntosPorIntegrante(comunidadId)) {
            if (p.puntos() != anterior) {
                puesto = filas.size() + 1;
                anterior = p.puntos();
            }
            filas.add(new FilaRankingInterno(puesto, p.integranteId(), p.nombre(),
                    gamificacion.nivelPara(p.puntos()).etiqueta(), p.puntos(),
                    p.integranteId().equals(actual.getId())));
        }
        return new RankingComunidad(comunidades.comunidad(comunidadId).getNombre(), List.copyOf(filas));
    }
}
