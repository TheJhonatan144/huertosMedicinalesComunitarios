package ec.edu.epn.huertos.foro.presentacion;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ec.edu.epn.huertos.autenticacion.aplicacion.UsuarioAutenticado;
import ec.edu.epn.huertos.autenticacion.dominio.Rol;
import ec.edu.epn.huertos.autenticacion.persistencia.UsuarioRepository;
import ec.edu.epn.huertos.compartido.dominio.Fechas;
import ec.edu.epn.huertos.compartido.dominio.ReglaNegocioException;
import ec.edu.epn.huertos.foro.aplicacion.ForoServicio;
import ec.edu.epn.huertos.soporte.concurrencia.EjecucionConcurrente;
import ec.edu.epn.huertos.soporte.datos.FabricaDatos;
import ec.edu.epn.huertos.soporte.integracion.PruebaIntegracion;
import java.time.OffsetDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;

@AutoConfigureMockMvc
class ForoIT extends PruebaIntegracion {
    private static final String CONSULTA = "Quiero saber cómo organizar el huerto de mi comunidad.";

    @Autowired MockMvc mvc;
    @Autowired ForoServicio foro;
    @Autowired FabricaDatos fabrica;
    @Autowired JdbcClient jdbc;
    @Autowired UsuarioRepository usuarios;

    private UsuarioAutenticado participante;

    @BeforeEach
    void preparar() {
        participante = cuenta("participante_foro", Rol.PARTICIPANTE);
    }

    @Test
    void publicarConDatosInvalidosConservaLaEntradaYVinculaElErrorAlCampo() throws Exception {
        String tituloInvalido = mvc.perform(post("/foro/temas").with(user(participante)).with(csrf())
                        .param("titulo", "Riego").param("texto", CONSULTA))
                .andExpect(status().is(422)).andReturn().getResponse().getContentAsString();
        assertThat(tituloInvalido).contains("value=\"Riego\"", CONSULTA,
                        "aria-describedby=\"error-titulo\"", "aria-invalid=\"true\"")
                .doesNotContain("value=\"Publicar un tema\"", "id=\"error-consulta\"");
        assertThat(tituloInvalido).containsOnlyOnce("El título debe tener entre 10 y 120 caracteres.");

        String consultaInvalida = mvc.perform(post("/foro/temas").with(user(participante)).with(csrf())
                        .param("titulo", "Riego en el huerto").param("texto", "Duda"))
                .andExpect(status().is(422)).andReturn().getResponse().getContentAsString();
        assertThat(consultaInvalida).contains("value=\"Riego en el huerto\"", "Duda</textarea>",
                        "aria-describedby=\"aviso-publicacion error-consulta\"", "aria-invalid=\"true\"")
                .doesNotContain("id=\"error-titulo\"");
        assertThat(consultaInvalida).containsOnlyOnce("La consulta debe tener entre 20 y 2000 caracteres.");
        assertThat(foro.buscar("", 0).elementos()).isEmpty();
    }

    @Test
    void laLecturaEsPublicaYLaBusquedaIncluyeTituloYTextoEnOrden() throws Exception {
        long antiguo = foro.publicarTema(participante, "Riego por la mañana", CONSULTA);
        long reciente = foro.publicarTema(participante, "Cuidados por la tarde", CONSULTA + " Pregunta de riego.");
        foro.publicarTema(participante, "Otro tema de siembra", CONSULTA);
        var encontrados = foro.buscar("  RIEGO comunidad  ", 0).elementos();
        assertThat(encontrados).extracting(t -> t.id()).containsExactly(reciente, antiguo);
        assertThat(foro.buscar("MAÑANA CÓMO", 0).elementos()).extracting(t -> t.id()).containsExactly(antiguo);
        assertThat(foro.buscar("%", 0).elementos()).isEmpty();
        String html = mvc.perform(get("/foro").param("q", "riego"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertThat(html).contains("Riego por la mañana", "Cuidados por la tarde").doesNotContain("Otro tema de siembra");
        mvc.perform(get("/foro/temas/" + reciente)).andExpect(status().isOk());
        mvc.perform(get("/foro/nuevo")).andExpect(status().is3xxRedirection());
        mvc.perform(get("/foro/nuevo").with(user(participante))).andExpect(status().isOk());
    }

    @Test
    void soloUnaCuentaPuedeResponderYElTextoSeGuardaAlFinalComoTexto() throws Exception {
        long tema = foro.publicarTema(participante, "Cuándo regar el huerto", CONSULTA);
        String hilo = "/foro/temas/" + tema;
        String url = hilo + "/respuestas";
        mvc.perform(post(url).with(csrf()).param("texto", "Respuesta de visitante"))
                .andExpect(status().is3xxRedirection());
        mvc.perform(post(url).with(user(participante)).param("texto", "Sin protección"))
                .andExpect(status().isForbidden());
        for (String invalida : List.of("   ", "a", "a".repeat(2001))) {
            mvc.perform(post(url).with(user(participante)).with(csrf()).param("texto", invalida))
                    .andExpect(status().is(422));
        }
        String respuestaLarga = "a".repeat(2000);
        for (String valida : List.of("Sí", respuestaLarga, "<b>Texto de la comunidad</b>")) {
            mvc.perform(post(url).with(user(participante)).with(csrf()).param("texto", valida))
                    .andExpect(redirectedUrl(hilo + "#respuestas"));
        }
        assertThat(foro.hilo(tema).respuestas()).extracting(r -> r.texto())
                .containsExactly("Sí", respuestaLarga, "<b>Texto de la comunidad</b>");
        String html = mvc.perform(get(hilo).with(user(participante))).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(html).contains("&lt;b&gt;Texto de la comunidad&lt;/b&gt;", "Reportar respuesta", "_csrf")
                .doesNotContain("<b>Texto de la comunidad</b>");
    }

    @Test
    void elRevisorOcultaYRestauraContenidoConHistorialYVisibilidadIndependiente() throws Exception {
        var revisor = cuenta("revisor_foro", Rol.ADMIN_MINISTERIO_SALUD);
        long tema = foro.publicarTema(participante, "Encontrar tierra para semilleros", CONSULTA);
        foro.responder(participante, tema, "La respuesta que requiere revisión.");
        long respuesta = foro.hilo(tema).respuestas().getFirst().id();
        String hilo = "/foro/temas/" + tema;
        String reportar = hilo + "/reportes";
        mvc.perform(post(reportar).with(csrf()).param("motivo", "Motivo de visitante"))
                .andExpect(status().is3xxRedirection());
        mvc.perform(post(reportar).with(user(participante)).with(csrf()).param("motivo", "   "))
                .andExpect(status().is(422));
        mvc.perform(post(reportar).with(user(participante)).with(csrf()).param("motivo", "Revisar el tema"))
                .andExpect(redirectedUrl(hilo));
        foro.reportar(participante, tema, respuesta, "Revisar la respuesta");
        var bandeja = foro.bandeja(revisor, 0).elementos();
        assertThat(bandeja).hasSize(2);
        long reporteTema = bandeja.stream().filter(r -> !r.respuesta()).findFirst().orElseThrow().id();
        long reporteRespuesta = bandeja.stream().filter(r -> r.respuesta()).findFirst().orElseThrow().id();
        mvc.perform(get("/revision/foro").with(user(participante))).andExpect(status().isForbidden());
        mvc.perform(post("/revision/foro/" + reporteTema).with(user(participante)).with(csrf()).param("visible", "false"))
                .andExpect(status().isForbidden());
        mvc.perform(post("/revision/foro/" + reporteRespuesta).with(user(revisor)).with(csrf()).param("visible", "false"))
                .andExpect(redirectedUrl("/revision/foro?pagina=0"));
        assertThat(foro.hilo(tema).respuestas()).isEmpty();
        foro.moderar(revisor, reporteTema, false);
        mvc.perform(get(hilo)).andExpect(status().isNotFound());
        mvc.perform(post(hilo + "/respuestas").with(user(participante)).with(csrf()).param("texto", "Oculto"))
                .andExpect(status().isNotFound());
        assertThat(foro.buscar("semilleros", 0).elementos()).isEmpty();
        foro.moderar(revisor, reporteTema, true);
        assertThat(foro.hilo(tema).respuestas()).isEmpty();
        foro.moderar(revisor, reporteRespuesta, true);
        foro.moderar(revisor, reporteRespuesta, true);
        assertThat(foro.hilo(tema).respuestas()).extracting(r -> r.id()).containsExactly(respuesta);
        assertThat(foro.bandeja(revisor, 0).elementos())
                .allSatisfy(r -> assertThat(r.historial()).hasSize(2).allSatisfy(d -> {
                    assertThat(d.revisor()).isEqualTo(revisor.getNombreCompleto());
                    assertThat(d.decididaEn()).isNotNull();
                }));
        String html = mvc.perform(get("/revision/foro").with(user(revisor))).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(html).contains("Revisar la respuesta", "Historial de decisiones", "Restaurado");
    }

    @Test
    void elReporteInvalidoMuestraElErrorEnSuFormularioYConservaElMotivo() throws Exception {
        long tema = foro.publicarTema(participante, "Un tema para reportar", CONSULTA);
        foro.responder(participante, tema, "Respuesta que se quiere reportar");
        long respuesta = foro.hilo(tema).respuestas().getFirst().id();
        var revisor = cuenta("revisor_reporte_invalido", Rol.ADMIN_MINISTERIO_SALUD);
        String motivo = "Motivo extenso ".repeat(40);
        String html = mvc.perform(post("/foro/temas/" + tema + "/reportes")
                        .with(user(participante)).with(csrf())
                        .param("respuestaId", Long.toString(respuesta)).param("motivo", motivo))
                .andExpect(status().is(422)).andReturn().getResponse().getContentAsString();
        assertThat(html).contains("aria-describedby=\"motivo-" + respuesta + "-error\"",
                        "El motivo debe tener entre 1 y 500 caracteres.", motivo)
                .doesNotContain("motivo-tema-error");
        assertThat(foro.bandeja(revisor, 0).elementos()).isEmpty();
    }

    @Test
    void unReporteNoPuedeTomarUnaRespuestaDeOtroHilo() throws Exception {
        long uno = foro.publicarTema(participante, "Un tema de siembra", CONSULTA);
        long dos = foro.publicarTema(participante, "Otro tema de riego", CONSULTA);
        foro.responder(participante, dos, "Respuesta del segundo tema");
        long respuesta = foro.hilo(dos).respuestas().getFirst().id();
        mvc.perform(post("/foro/temas/" + uno + "/reportes").with(user(participante)).with(csrf())
                .param("respuestaId", Long.toString(respuesta)).param("motivo", "Revisar el contenido"))
                .andExpect(status().isNotFound());
    }

    @Test
    void unaSesionConUnRolRevocadoNoPuedeModerar() throws Exception {
        var revisor = cuenta("revisor_revocado", Rol.ADMIN_MINISTERIO_SALUD);
        long tema = foro.publicarTema(participante, "Semilleros de la comunidad", CONSULTA);
        foro.reportar(participante, tema, null, "Revisión pendiente");
        long reporte = foro.bandeja(revisor, 0).elementos().getFirst().id();

        var usuario = usuarios.findById(revisor.getId()).orElseThrow();
        usuario.cambiarRol(Rol.PARTICIPANTE);
        usuarios.save(usuario);

        mvc.perform(get("/revision/foro").with(user(revisor))).andExpect(status().isForbidden());
        mvc.perform(post("/revision/foro/" + reporte).with(user(revisor)).with(csrf()).param("visible", "false"))
                .andExpect(status().isForbidden());
        assertThat(foro.hilo(tema).tema().id()).isEqualTo(tema);
    }

    @Test
    void elCupoCuentaTemasOcultosYSeRestableceEnElDiaSiguiente() throws Exception {
        long primero = publicarCuatro();
        mvc.perform(post("/foro/temas").with(user(participante)).with(csrf())
                .param("titulo", "Corto").param("texto", CONSULTA)).andExpect(status().is(422));
        mvc.perform(post("/foro/temas").with(user(participante)).with(csrf())
                .param("titulo", "El quinto tema de hoy").param("texto", CONSULTA)).andExpect(status().is3xxRedirection());
        var revisor = cuenta("revisor_cupo", Rol.ADMIN_MINISTERIO_SALUD);
        foro.reportar(participante, primero, null, "Revisar publicación");
        foro.moderar(revisor, foro.bandeja(revisor, 0).elementos().getFirst().id(), false);
        assertThatThrownBy(() -> foro.publicarTema(participante, "Un sexto tema de hoy", CONSULTA))
                .isInstanceOf(ReglaNegocioException.class).hasMessageContaining("cinco temas");
        assertThat(foro.publicarTema(cuenta("otra_cuenta", Rol.PARTICIPANTE), "Un tema de otra cuenta", CONSULTA))
                .isPositive();

        OffsetDateTime ayer = Fechas.hoy().atStartOfDay(Fechas.ZONA).toOffsetDateTime().minusSeconds(1);
        jdbc.sql("UPDATE foro_tema SET creado_en = :ayer WHERE autor_id = :autor")
                .param("ayer", ayer).param("autor", participante.getId()).update();
        assertThat(foro.publicarTema(participante, "Tema con un nuevo cupo", CONSULTA)).isPositive();
    }

    @Test
    void soloUnaPublicacionSimultaneaTomaElQuintoCupo() throws Exception {
        publicarCuatro();
        assertThat(EjecucionConcurrente.exitos(List.of(
                () -> intentarPublicar("Tema concurrente uno"),
                () -> intentarPublicar("Tema concurrente dos")))).isEqualTo(1);
        assertThat(foro.buscar("", 0).elementos()).hasSize(5);
    }

    @Test
    void laPaginacionConservaLaConsultaYNoRepiteTemas() throws Exception {
        long primero = foro.publicarTema(participante, "Siembra inicial del día", CONSULTA);
        for (int cuenta = 1; cuenta <= 4; cuenta++) {
            var autor = cuenta("sembrador_" + cuenta, Rol.PARTICIPANTE);
            for (int tema = 1; tema <= 5; tema++) {
                foro.publicarTema(autor, "Jornada de siembra " + tema, CONSULTA);
            }
        }
        String primeraPagina = mvc.perform(get("/foro").param("q", "siembra"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertThat(primeraPagina).contains("q=siembra", "pagina=1", "Siguiente")
                .doesNotContain("Siembra inicial del día");
        assertThat(foro.buscar("siembra", 1).elementos()).extracting(t -> t.id()).containsExactly(primero);
        assertThat(foro.buscar("siembra", 1).siguiente()).isFalse();
    }

    private long publicarCuatro() {
        long primero = foro.publicarTema(participante, "Primer tema de prueba", CONSULTA);
        for (int i = 2; i <= 4; i++) {
            foro.publicarTema(participante, "Tema de prueba " + i, CONSULTA);
        }
        return primero;
    }

    private boolean intentarPublicar(String titulo) {
        try {
            foro.publicarTema(participante, titulo, CONSULTA);
            return true;
        } catch (ReglaNegocioException e) {
            assertThat(e).hasMessageContaining("cinco temas");
            return false;
        }
    }

    private UsuarioAutenticado cuenta(String nombre, Rol rol) {
        return new UsuarioAutenticado(fabrica.usuario(nombre, rol));
    }
}
