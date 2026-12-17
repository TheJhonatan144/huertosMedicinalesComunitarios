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

    /** Ranking interno de la comunidad del usuario y su propio avance, para mostrarlo junto al ranking general. */
    public record MiRanking(Long comunidadId, RankingComunidad ranking, ResumenPuntos resumen, FilaRankingInterno miFila) { }

    /** Vacío si el usuario no gestiona ni participa activamente en una comunidad. */
    public java.util.Optional<MiRanking> paraUsuario(Long usuarioId, ec.edu.epn.huertos.autenticacion.dominio.Rol rol) {
        try {
            Integrante integrante;
            if (rol == ec.edu.epn.huertos.autenticacion.dominio.Rol.GESTOR_HUERTO) {
                integrante = comunidades.gestorDe(usuarioId);
            } else if (rol == ec.edu.epn.huertos.autenticacion.dominio.Rol.PARTICIPANTE) {
                integrante = comunidades.participanteDe(usuarioId);
                if (!integrante.isActivo()) return java.util.Optional.empty();
            } else {
                return java.util.Optional.empty();
            }
            RankingComunidad ranking = crear(integrante);
            FilaRankingInterno mia = ranking.filas().stream().filter(FilaRankingInterno::esMiFila).findFirst().orElse(null);
            return java.util.Optional.of(new MiRanking(integrante.getComunidadId(), ranking,
                    gamificacion.resumenIndividual(integrante.getId()), mia));
        } catch (AccessDeniedException e) {
            return java.util.Optional.empty();
        }
    }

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
