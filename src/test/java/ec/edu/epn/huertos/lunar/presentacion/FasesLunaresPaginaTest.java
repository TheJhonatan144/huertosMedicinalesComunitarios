package ec.edu.epn.huertos.lunar.presentacion;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ec.edu.epn.huertos.compartido.configuracion.SeguridadConfig;
import ec.edu.epn.huertos.lunar.aplicacion.FasesLunaresServicio;
import ec.edu.epn.huertos.publico.aplicacion.GlosarioShuar;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

/** Página pública de fases lunares con Thymeleaf real y la configuración de seguridad del proyecto. */
@WebMvcTest(FasesLunaresController.class)
@Import({SeguridadConfig.class, FasesLunaresServicio.class, GlosarioShuar.class})
@Tag("web")
class FasesLunaresPaginaTest {

    @Autowired MockMvc mvc;

    @Test
    void esPublicaYMuestraElCalendarioYElPanel() throws Exception {
        mvc.perform(get("/fases-lunares").param("mes", "2026-12").param("dia", "2026-12-24"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Diciembre 2026")))
                .andExpect(content().string(containsString("Yankuam")))
                .andExpect(content().string(containsString("role=\"grid\"")))
                .andExpect(content().string(containsString("data-fecha=\"2026-12-24\"")))
                .andExpect(content().string(containsString("id=\"lunar-deslizador\"")))
                .andExpect(content().string(containsString("24 de diciembre de 2026")))
                .andExpect(content().string(containsString("Saber tradicional.")))
                .andExpect(content().string(containsString("UNIANDES EPISTEME")))
                .andExpect(content().string(containsString("href=\"/fases-lunares\"")));
    }

    @Test
    void muestraElMesYLosDiasEnShuarCuandoEstanDocumentados() throws Exception {
        String html = mvc.perform(get("/fases-lunares").param("mes", "2026-02"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
        org.assertj.core.api.Assertions.assertThat(html)
                .contains("Febrero 2026", "Yurank-nantu")
                .containsSubsequence(">achu<", ">ampakái<", ">tintiúk<", ">kúunt<", ">kunkuk’<", ">saké<", ">ayámtai<");
    }

    @Test
    void lasFlechasEnlazanAlMesAnteriorYSiguiente() throws Exception {
        mvc.perform(get("/fases-lunares").param("mes", "2027-01"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("/fases-lunares?mes=2026-12")))
                .andExpect(content().string(containsString("/fases-lunares?mes=2027-02")))
                .andExpect(content().string(containsString("Enero 2027")));
    }

    @Test
    void elDiaElegidoQuedaSeleccionadoYEsElUnicoEnfocableConTab() throws Exception {
        String html = mvc.perform(get("/fases-lunares").param("dia", "2026-12-24"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        org.assertj.core.api.Assertions.assertThat(html.split("aria-selected=\"true\"", -1)).hasSize(2);
        org.assertj.core.api.Assertions.assertThat(html.split("tabindex=\"0\"", -1)).hasSize(2);
    }

    @Test
    void parametrosInvalidosNoRompenLaPagina() throws Exception {
        mvc.perform(get("/fases-lunares").param("mes", "no-es-mes").param("dia", "31-31-31"))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("no-es-mes"))));
    }

    @Test
    void muestraVocabularioShuarMarcadoConSuIdiomaYSuPagina() throws Exception {
        mvc.perform(get("/fases-lunares").param("mes", "2026-12"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("lang=\"jiv\">nantu</span>")))
                .andExpect(content().string(containsString("lang=\"jiv\">yaa</span>")))
                .andExpect(content().string(containsString("Palabras shuar del cielo y del huerto")))
                .andExpect(content().string(containsString("Diccionario, p. <span>71</span>")))
                .andExpect(content().string(containsString("Chicham nekátai")));
    }

    @Test
    void laCabeceraMuestraLaLunaDeHoy() throws Exception {
        mvc.perform(get("/fases-lunares"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("class=\"lunar-hoy-chip\"")))
                .andExpect(content().string(containsString("class=\"lunar-shuar\" lang=\"jiv\">nantu</span>")))
                .andExpect(content().string(containsString("% iluminada")));
    }

    @Test
    void lasLaboresMuestranSuTipoDeActividadYSusFuentesNumeradas() throws Exception {
        mvc.perform(get("/fases-lunares").param("mes", "2026-12").param("dia", "2026-12-24"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("class=\"lunar-labor-actividad\"")))
                .andExpect(content().string(containsString("<strong>Cosecha</strong>")))
                .andExpect(content().string(containsString("<strong>Mantenimiento del huerto</strong>")))
                .andExpect(content().string(containsString("Reciena, 4(3), p. 47")))
                .andExpect(content().string(not(containsString("Todavía no hay labores registradas"))));
    }

    @Test
    void ofreceAgregarLasLunasDelMesAlCalendario() throws Exception {
        mvc.perform(get("/fases-lunares").param("mes", "2026-12"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("href=\"/fases-lunares?mes=2026-12&amp;formato=ics\"")))
                .andExpect(content().string(containsString("download=\"fases-lunares-2026-12.ics\"")))
                .andExpect(content().string(containsString("Agregar al calendario")));
    }

    @Test
    void laExportacionEsPublicaYDevuelveUnArchivoIcs() throws Exception {
        mvc.perform(get("/fases-lunares").param("mes", "2026-12").param("formato", "ics"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", containsString("text/calendar")))
                .andExpect(header().string("Content-Disposition", containsString("fases-lunares-2026-12.ics")))
                .andExpect(content().string(containsString("BEGIN:VCALENDAR")))
                .andExpect(content().string(containsString("SUMMARY:Luna nueva")))
                .andExpect(content().string(containsString("SUMMARY:Luna llena")));
    }
}
