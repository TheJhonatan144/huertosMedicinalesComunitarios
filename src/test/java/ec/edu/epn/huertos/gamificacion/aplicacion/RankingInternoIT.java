package ec.edu.epn.huertos.gamificacion.aplicacion;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ec.edu.epn.huertos.autenticacion.aplicacion.UsuarioAutenticado;
import ec.edu.epn.huertos.comunidades.aplicacion.ComunidadServicio;
import ec.edu.epn.huertos.soporte.datos.FabricaDatos;
import ec.edu.epn.huertos.soporte.integracion.PruebaIntegracion;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

@AutoConfigureMockMvc
class RankingInternoIT extends PruebaIntegracion {
    @Autowired FabricaDatos fabrica;
    @Autowired RankingInternoServicio ranking;
    @Autowired ComunidadServicio comunidades;
    @Autowired MockMvc mvc;

    @Test
    void incluyeActivosSinPuntosYBloqueaBajaYOtraComunidad() throws Exception {
        var uno = fabrica.escenario(2);
        var dos = fabrica.escenario(1);
        var participante = uno.participanteUsuarios().get(0);
        var vista = ranking.paraParticipante(participante.getId());
        assertThat(vista.filas()).hasSize(3).allMatch(f -> f.puntos() == 0 && f.posicion() == 1);
        assertThat(vista.filas()).extracting(FilaRankingInterno::nombre)
                .doesNotContain(dos.participanteUsuarios().get(0).getNombreCompleto());
        mvc.perform(get("/participante/ranking").with(user(new UsuarioAutenticado(participante))))
                .andExpect(status().isOk());
        mvc.perform(get("/gestor/ranking").with(user(new UsuarioAutenticado(participante))))
                .andExpect(status().isForbidden());
        comunidades.darDeBaja(uno.gestorUsuario().getId(), uno.participantes().get(1).getId());
        assertThat(ranking.paraGestor(uno.gestorUsuario().getId()).filas()).hasSize(2);
    }
}
