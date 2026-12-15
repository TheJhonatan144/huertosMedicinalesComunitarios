package ec.edu.epn.huertos.gamificacion.aplicacion;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import ec.edu.epn.huertos.comunidades.aplicacion.ComunidadServicio;
import ec.edu.epn.huertos.comunidades.dominio.Comunidad;
import ec.edu.epn.huertos.comunidades.dominio.Integrante;
import ec.edu.epn.huertos.gamificacion.dominio.Nivel;
import ec.edu.epn.huertos.gamificacion.persistencia.RecompensaIndividualRepository;
import ec.edu.epn.huertos.publico.aplicacion.PublicoServicio;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.util.ReflectionTestUtils;

@org.junit.jupiter.api.Tag("unitaria")
class RankingV2Test {
    @Test
    void filtrosConservanLosPuestosGeneralesInclusoEnEmpates() {
        var publico = new PublicoServicio(null, null, null, null, null, null, null, null);
        var general = List.of(new FilaRanking(1, 1L, "A", "Pichincha", 20),
                new FilaRanking(1, 2L, "B", "Imbabura", 20),
                new FilaRanking(3, 3L, "C", "Imbabura", 5));
        assertThat(publico.filtrarRanking(general, "Imbabura", " c "))
                .extracting(FilaRanking::posicion).containsExactly(3);
        assertThat(publico.filtrarRanking(general, "Imbabura", ""))
                .extracting(FilaRanking::posicion).containsExactly(1, 3);
        assertThat(publico.filtrarRanking(general, "Azuay", "")).isEmpty();
    }

    @Test
    void rankingInternoEmpataYResaltaSoloLaFilaPropia() {
        var comunidades = mock(ComunidadServicio.class);
        var recompensas = mock(RecompensaIndividualRepository.class);
        var gamificacion = mock(GamificacionServicio.class);
        var propio = new Integrante(7L, 10L, false);
        ReflectionTestUtils.setField(propio, "id", 2L);
        when(comunidades.participanteDe(10L)).thenReturn(propio);
        when(comunidades.comunidad(7L)).thenReturn(new Comunidad("Huerto", "Descripción", "Azuay", "Cuenca", 0, 0));
        when(recompensas.puntosPorIntegrante(7L)).thenReturn(List.of(
                new PuntosIntegrante(1L, "Ana", 20), new PuntosIntegrante(2L, "Beto", 20),
                new PuntosIntegrante(3L, "Ceci", 0)));
        when(gamificacion.nivelPara(20)).thenReturn(Nivel.APRENDIZ);
        when(gamificacion.nivelPara(0)).thenReturn(Nivel.APRENDIZ);
        var ranking = new RankingInternoServicio(comunidades, recompensas, gamificacion)
                .paraParticipante(10L);
        assertThat(ranking.filas()).extracting(FilaRankingInterno::posicion).containsExactly(1, 1, 3);
        assertThat(ranking.filas()).extracting(FilaRankingInterno::esMiFila).containsExactly(false, true, false);
    }

    @Test
    void integranteDeBajaNoPuedeConsultarElRanking() {
        var comunidades = mock(ComunidadServicio.class);
        var inactivo = new Integrante(7L, 10L, false);
        inactivo.darDeBaja();
        when(comunidades.participanteDe(10L)).thenReturn(inactivo);
        var ranking = new RankingInternoServicio(comunidades, mock(RecompensaIndividualRepository.class),
                mock(GamificacionServicio.class));
        assertThatThrownBy(() -> ranking.paraParticipante(10L)).isInstanceOf(AccessDeniedException.class);
    }
}
