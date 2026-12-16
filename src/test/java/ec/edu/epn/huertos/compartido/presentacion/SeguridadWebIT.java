package ec.edu.epn.huertos.compartido.presentacion;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ec.edu.epn.huertos.autenticacion.aplicacion.UsuarioAutenticado;
import ec.edu.epn.huertos.autenticacion.dominio.Rol;
import ec.edu.epn.huertos.autenticacion.dominio.Usuario;
import ec.edu.epn.huertos.autenticacion.persistencia.UsuarioRepository;
import ec.edu.epn.huertos.comunidades.aplicacion.ComunidadServicio;
import ec.edu.epn.huertos.evidencias.persistencia.EnvioEvidenciaRepository;
import ec.edu.epn.huertos.soporte.datos.FabricaDatos;
import ec.edu.epn.huertos.soporte.datos.FabricaDatos.Escenario;
import ec.edu.epn.huertos.soporte.integracion.PruebaIntegracion;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

/**
 * Permisos por rol, aislamiento entre comunidades, CSRF y privacidad de las fotografías (sobre
 * HTTP).
 */
@AutoConfigureMockMvc
class SeguridadWebIT extends PruebaIntegracion {

    @Autowired MockMvc mvc;
    @Autowired FabricaDatos fabrica;
    @Autowired EnvioEvidenciaRepository envios;
    @Autowired UsuarioRepository usuarios;
    @Autowired ComunidadServicio comunidades;

    @Test
    void registroPublicoMuestraOpcionesYErroresDeValidacion() throws Exception {
        mvc.perform(get("/registro"))
                .andExpect(status().isOk())
                .andExpect(
                        content()
                                .string(
                                        org.hamcrest.Matchers.containsString(
                                                "Prefiero no decirlo")))
                .andExpect(
                        content()
                                .string(
                                        org.hamcrest.Matchers.containsString(
                                                "Mínimo 8 caracteres.")));
        mvc.perform(post("/registro").with(csrf()))
                .andExpect(status().isOk())
                .andExpect(
                        content()
                                .string(
                                        org.hamcrest.Matchers.containsString(
                                                "El correo es obligatorio.")))
                .andExpect(
                        content()
                                .string(
                                        org.hamcrest.Matchers.containsString(
                                                "Selecciona tu género.")));
    }

    @Test
    void lasPaginasDeErrorNoMuestranElTextoEnIngles() throws Exception {
        for (var caso : java.util.Map.of(403, "Acceso denegado", 404, "No encontramos lo que buscas").entrySet()) {
            mvc.perform(
                            get("/error")
                                    .accept(org.springframework.http.MediaType.TEXT_HTML)
                                    .requestAttr(jakarta.servlet.RequestDispatcher.ERROR_STATUS_CODE, caso.getKey()))
                    .andExpect(status().is(caso.getKey()))
                    .andExpect(content().string(org.hamcrest.Matchers.containsString(caso.getValue())))
                    .andExpect(
                            content()
                                    .string(
                                            org.hamcrest.Matchers.not(
                                                    org.hamcrest.Matchers.containsString("alert-danger"))));
        }
    }

    private RequestPostProcessor como(Usuario u) {
        return user(new UsuarioAutenticado(u));
    }

    @Test
    void integranteDeBajaSoloMuestraEstadoYNoExisteRutaDeReactivacion() throws Exception {
        Escenario e = fabrica.escenario(1);
        comunidades.darDeBaja(e.gestorUsuario().getId(), e.participantes().get(0).getId());

        mvc.perform(get("/gestor/integrantes").with(como(e.gestorUsuario())))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("De baja")))
                .andExpect(
                        content()
                                .string(
                                        org.hamcrest.Matchers.not(
                                                org.hamcrest.Matchers.containsString(
                                                        "Reactivar"))));
        mvc.perform(
                        post("/gestor/integrantes/{id}/reactivar", e.participantes().get(0).getId())
                                .with(como(e.gestorUsuario()))
                                .with(csrf()))
                .andExpect(status().isNotFound());
    }

    @Test
    void archivarConservaSesionActualizadaYMuestraLaHuertaArchivada() throws Exception {
        Escenario e = fabrica.escenario(1);

        MvcResult resultado =
                mvc.perform(
                                post("/gestor/comunidad/archivar")
                                        .with(como(e.gestorUsuario()))
                                        .with(csrf()))
                        .andExpect(status().is3xxRedirection())
                        .andExpect(redirectedUrl("/cuenta/archivadas"))
                        .andReturn();
        MockHttpSession sesion = (MockHttpSession) resultado.getRequest().getSession(false);
        assertThat(sesion).isNotNull();
        assertThat(usuarios.findById(e.gestorUsuario().getId()).orElseThrow().getRol())
                .isEqualTo(Rol.SIN_ASIGNAR);

        mvc.perform(get("/cuenta/archivadas").session(sesion))
                .andExpect(status().isOk())
                .andExpect(
                        content()
                                .string(
                                        org.hamcrest.Matchers.containsString(
                                                e.comunidad().getNombre())))
                .andExpect(
                        content()
                                .string(
                                        org.hamcrest.Matchers.containsString(
                                                e.huerto().getNombre())))
                .andExpect(
                        content()
                                .string(
                                        org.hamcrest.Matchers.containsString(
                                                "Ver ficha histórica")));
    }

    @Test
    void elVisitanteConsultaMapaComunidadRankingYApiPublica() throws Exception {
        Escenario e = fabrica.escenario(2);
        for (String ruta :
                new String[] {
                    "/", "/mapa", "/ranking", "/comunidades/" + e.comunidad().getId(), "/login"
                }) {
            mvc.perform(get(ruta)).andExpect(status().isOk());
        }
        mvc.perform(get("/api/publico/huertos"))
                .andExpect(status().isOk())
                .andExpect(
                        content()
                                .string(
                                        org.hamcrest.Matchers.containsString(
                                                e.comunidad().getNombre())));
        mvc.perform(get("/comunidades/99999999")).andExpect(status().isNotFound());
    }

    @Test
    void lasFichasPublicasNoExponenDatosPersonales() throws Exception {
        Escenario e = fabrica.escenario(2);
        String html =
                mvc.perform(get("/comunidades/" + e.comunidad().getId()))
                        .andReturn()
                        .getResponse()
                        .getContentAsString();
        assertThat(html)
                .doesNotContain(e.gestorUsuario().getNombreUsuario())
                .doesNotContain(e.participanteUsuarios().get(0).getNombreUsuario())
                .doesNotContain(e.participanteUsuarios().get(0).getNombreCompleto());
        String api =
                mvc.perform(get("/api/publico/huertos"))
                        .andReturn()
                        .getResponse()
                        .getContentAsString();
        assertThat(api).doesNotContain(e.participanteUsuarios().get(0).getNombreUsuario());
    }

    @Test
    void elVisitanteNoPuedeEntrarAAreasPrivadasNiVerEvidencias() throws Exception {
        for (String ruta :
                new String[] {
                    "/gestor",
                    "/gestor/actividades",
                    "/gestor/actividades/nueva",
                    "/participante",
                    "/revision",
                    "/revision/historial",
                    "/evidencias/envios/1/foto",
                    "/panel"
                }) {
            mvc.perform(get(ruta))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(
                            result ->
                                    assertThat(result.getResponse().getRedirectedUrl())
                                            .endsWith("/login"));
        }
    }

    @Test
    void cadaRolSoloAccedeASuPropiaArea() throws Exception {
        Escenario e = fabrica.escenario(2);
        Usuario participante = e.participanteUsuarios().get(0);

        mvc.perform(get("/gestor").with(como(participante))).andExpect(status().isForbidden());
        mvc.perform(get("/revision").with(como(participante))).andExpect(status().isForbidden());
        mvc.perform(get("/participante").with(como(participante))).andExpect(status().isOk());

        mvc.perform(get("/revision").with(como(e.gestorUsuario())))
                .andExpect(status().isForbidden());
        mvc.perform(get("/participante").with(como(e.gestorUsuario())))
                .andExpect(status().isForbidden());
        mvc.perform(get("/gestor").with(como(e.gestorUsuario()))).andExpect(status().isOk());

        mvc.perform(get("/gestor").with(como(e.revisor()))).andExpect(status().isForbidden());
        mvc.perform(get("/gestor/actividades/nueva").with(como(e.revisor())))
                .andExpect(status().isForbidden());
        mvc.perform(get("/revision").with(como(e.revisor()))).andExpect(status().isOk());
    }

    @Test
    void ungestorNoVeNiModificaRecursosDeOtraComunidad() throws Exception {
        Escenario a = fabrica.escenario(2);
        Escenario b = fabrica.escenario(2);
        Long actividadDeA = fabrica.registrarActividad(a, a.participantes());
        Long integranteDeA = a.participantes().get(0).getId();

        mvc.perform(get("/gestor/actividades/" + actividadDeA).with(como(b.gestorUsuario())))
                .andExpect(status().isForbidden());
        mvc.perform(
                        get("/gestor/actividades/" + actividadDeA + "/editar")
                                .with(como(b.gestorUsuario())))
                .andExpect(status().isForbidden());
        mvc.perform(
                        post("/gestor/actividades/" + actividadDeA + "/editar")
                                .with(como(b.gestorUsuario()))
                                .with(csrf())
                                .param("tipo", "RIEGO")
                                .param("descripcion", "hackeado")
                                .param("fecha", Fechas()))
                .andExpect(status().isForbidden());
        mvc.perform(
                        post("/gestor/integrantes/" + integranteDeA + "/baja")
                                .with(como(b.gestorUsuario()))
                                .with(csrf()))
                .andExpect(status().isForbidden());
        mvc.perform(get("/gestor/actividades/" + actividadDeA).with(como(a.gestorUsuario())))
                .andExpect(status().isOk());
    }

    @Test
    void lasFotografiasSoloLasVenElGestorYElRevisorAsignado() throws Exception {
        Escenario a = fabrica.escenario(2);
        Escenario b = fabrica.escenario(2);
        Long actividad = fabrica.registrarActividad(a, a.participantes());
        Long envio = envios.findByActividadIdOrderByNumeroAsc(actividad).get(0).getId();
        String url = "/evidencias/envios/" + envio + "/foto";

        mvc.perform(get(url).with(como(a.revisor())))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "image/png"))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(
                        header().string(
                                        "Cache-Control",
                                        org.hamcrest.Matchers.containsString("no-store")));
        mvc.perform(get(url).with(como(a.gestorUsuario()))).andExpect(status().isOk());

        mvc.perform(get(url).with(como(b.gestorUsuario()))).andExpect(status().isForbidden());
        mvc.perform(get(url).with(como(b.revisor()))).andExpect(status().isForbidden());
        mvc.perform(get(url).with(como(a.participanteUsuarios().get(0))))
                .andExpect(status().isForbidden());
        mvc.perform(get(url)).andExpect(status().is3xxRedirection());
        mvc.perform(get("/evidencias/envios/99999999/foto").with(como(a.revisor())))
                .andExpect(status().isNotFound());
    }

    @Test
    void lasFotografiasNoSeSirvenComoRecursoEstatico() throws Exception {
        for (String ruta :
                new String[] {
                    "/evidencias/", "/datos/evidencias/", "/uploads/", "/static/evidencias/"
                }) {
            int estado = mvc.perform(get(ruta)).andReturn().getResponse().getStatus();
            assertThat(estado).isIn(302, 403, 404);
        }
    }

    @Test
    void lasPeticionesQueModificanDatosExigenTokenCsrf() throws Exception {
        Escenario e = fabrica.escenario(2);
        Long integrante = e.participantes().get(0).getId();
        mvc.perform(
                        post("/gestor/integrantes/" + integrante + "/baja")
                                .with(como(e.gestorUsuario())))
                .andExpect(status().isForbidden());
        mvc.perform(
                        post("/gestor/integrantes/" + integrante + "/baja")
                                .with(como(e.gestorUsuario()))
                                .with(csrf()))
                .andExpect(status().is3xxRedirection());
        mvc.perform(post("/logout").with(como(e.gestorUsuario())))
                .andExpect(status().isForbidden());
    }

    @Test
    void elInicioDeSesionFuncionaYRechazaCredencialesIncorrectas() throws Exception {
        Escenario e = fabrica.escenario(1);
        mvc.perform(
                        post("/login")
                                .with(csrf())
                                .param("username", e.gestorUsuario().getNombreUsuario())
                                .param("password", FabricaDatos.CLAVE))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/panel"));
        mvc.perform(
                        post("/login")
                                .with(csrf())
                                .param("username", e.gestorUsuario().getNombreUsuario())
                                .param("password", "incorrecta"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?error"));
        mvc.perform(
                        post("/login")
                                .param("username", e.gestorUsuario().getNombreUsuario())
                                .param("password", FabricaDatos.CLAVE))
                .andExpect(status().isForbidden());
    }

    @Test
    void lasContrasenasSeGuardanConHashNuncaEnClaro() {
        Escenario e = fabrica.escenario(1);
        String hash = usuarios.findById(e.gestorUsuario().getId()).orElseThrow().getClaveHash();
        assertThat(hash).startsWith("{bcrypt}").doesNotContain(FabricaDatos.CLAVE);
    }

    private static String Fechas() {
        return ec.edu.epn.huertos.compartido.dominio.Fechas.hoy().toString();
    }
}
