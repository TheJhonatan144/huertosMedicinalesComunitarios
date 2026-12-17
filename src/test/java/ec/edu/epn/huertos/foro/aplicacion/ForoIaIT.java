package ec.edu.epn.huertos.foro.aplicacion;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import org.springframework.context.annotation.Primary;

import ec.edu.epn.huertos.autenticacion.aplicacion.UsuarioAutenticado;
import ec.edu.epn.huertos.autenticacion.dominio.Rol;
import ec.edu.epn.huertos.soporte.datos.FabricaDatos;
import ec.edu.epn.huertos.soporte.ia.GeneradorRespuestaFalso;
import ec.edu.epn.huertos.soporte.integracion.PruebaIntegracion;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

/** HU-046 / RF-FOR-02 / RNF-IA-01 con un generador falso: nunca se llama a un proveedor real. */
@AutoConfigureMockMvc
@Import(ForoIaIT.Configuracion.class)
@TestPropertySource(properties = {"app.foro.ia.plazo-segundos=1", "app.foro.ia.clave="})
class ForoIaIT extends PruebaIntegracion {
    private static final String TEXTO = "Quiero saber cómo organizar el huerto de mi comunidad.";

    @TestConfiguration
    static class Configuracion {
        @Bean
        @Primary
        GeneradorRespuestaFalso generadorFalso() {
            return new GeneradorRespuestaFalso();
        }
    }

    @Autowired MockMvc mvc;
    @Autowired ForoServicio foro;
    @Autowired ForoIaServicio foroIa;
    @Autowired FabricaDatos fabrica;
    @Autowired GeneradorRespuestaFalso generador;

    private UsuarioAutenticado participante;

    @BeforeEach
    void preparar() {
        generador.reiniciar();
        participante = new UsuarioAutenticado(fabrica.usuario("participante_ia", Rol.PARTICIPANTE));
    }

    private org.springframework.test.web.servlet.ResultActions publicar(String titulo, String texto) throws Exception {
        return mvc.perform(post("/foro/temas").with(user(participante)).with(csrf())
                .param("titulo", titulo).param("texto", texto));
    }

    private long idDe(String titulo) {
        return foro.buscar(titulo, 0).elementos().getFirst().id();
    }

    @Test
    void alPublicarUnTemaSeGuardaUnaRespuestaEtiquetadaComoIa() throws Exception {
        publicar("Cómo regar la albahaca", TEXTO).andExpect(status().is3xxRedirection())
                .andExpect(flash().attributeCount(0));
        var respuestas = foro.hilo(idDe("albahaca")).respuestas();
        assertThat(respuestas).hasSize(1);
        assertThat(respuestas.getFirst().generadaIa()).isTrue();
        assertThat(respuestas.getFirst().autor()).isNull();
        assertThat(respuestas.getFirst().texto()).isEqualTo(GeneradorRespuestaFalso.RESPUESTA_FIJA);
        String html = mvc.perform(get("/foro/temas/" + idDe("albahaca"))).andReturn().getResponse().getContentAsString();
        assertThat(html).contains("Respuesta generada por IA");
    }

    @Test
    void siLaIaFallaElTemaQuedaPublicadoYSeAvisa() throws Exception {
        generador.fallarCon(new IllegalStateException("servicio caído"));
        publicar("Cuándo cosechar la menta", TEXTO).andExpect(status().is3xxRedirection())
                .andExpect(flash().attributeExists("avisoIa"));
        long tema = idDe("menta");
        assertThat(foro.hilo(tema).respuestas()).isEmpty();
        assertThat(foro.hilo(tema).tema().titulo()).isEqualTo("Cuándo cosechar la menta");
    }

    @Test
    void siLaIaSeDemoraMasDelPlazoSeCortaLaEspera() throws Exception {
        generador.demorar(4000);
        long inicio = System.nanoTime();
        publicar("Abonar el romero en maceta", TEXTO).andExpect(flash().attributeExists("avisoIa"));
        long milisegundos = (System.nanoTime() - inicio) / 1_000_000;
        assertThat(milisegundos).isLessThan(3000);
        assertThat(foro.hilo(idDe("romero")).respuestas()).isEmpty();
    }

    @Test
    void unaRespuestaVaciaSeTrataComoFallo() throws Exception {
        generador.responder("   ");
        publicar("Sembrar manzanilla en otoño", TEXTO).andExpect(flash().attributeExists("avisoIa"));
        assertThat(foro.hilo(idDe("manzanilla")).respuestas()).isEmpty();
    }

    @Test
    void unaRespuestaMuyLargaSeRecortaAlLimiteDeLaTabla() throws Exception {
        generador.responder("a".repeat(5000));
        publicar("Sembrar ortiga en el huerto", TEXTO);
        var respuestas = foro.hilo(idDe("ortiga")).respuestas();
        assertThat(respuestas).hasSize(1);
        assertThat(respuestas.getFirst().texto()).hasSize(2000).endsWith("…");
    }

    @Test
    void soloSeEnvianTituloYTextoSinDatosPersonales() throws Exception {
        publicar("Plagas en mi huerto, escribir a ana@correo.com",
                "Me llamo " + participante.getNombreCompleto() + ". Llámame al 099 123 4567 o escribe a ana@correo.com. "
                        + "Mis tomates tienen manchas.").andExpect(status().is3xxRedirection());
        assertThat(generador.consultas()).hasSize(1);
        var enviado = generador.consultas().getFirst();
        String todo = enviado.titulo() + " " + enviado.texto();
        assertThat(todo).doesNotContain("@", "099", "4567");
        assertThat(todo).contains("Mis tomates tienen manchas");
    }

    @Test
    void unTemaRechazadoNoConsultaALaIa() throws Exception {
        for (int i = 1; i <= 5; i++) {
            publicar("Jornada de siembra número " + i, TEXTO).andExpect(status().is3xxRedirection());
        }
        assertThat(generador.consultas()).hasSize(5);
        publicar("Una consulta más del día", TEXTO).andExpect(status().is(422));
        publicar("corto", TEXTO).andExpect(status().is(422));
        assertThat(generador.consultas()).hasSize(5);
    }

    @Test
    void noSeDuplicaLaRespuestaAutomatica() throws Exception {
        publicar("Podar la hierbabuena en verano", TEXTO);
        long tema = idDe("hierbabuena");
        assertThat(foroIa.responderAutomaticamente(tema)).isFalse();
        assertThat(foro.hilo(tema).respuestas()).hasSize(1);
    }
}
