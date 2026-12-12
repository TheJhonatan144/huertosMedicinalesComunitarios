package ec.edu.epn.huertos.lunar.aplicacion;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ByteArrayResource;

import java.nio.charset.StandardCharsets;

/** Vocabulario shuar de la página lunar: cada término con su página del diccionario (RN-IDI-01). */
@Tag("unitaria")
class VocabularioShuarTest {

    @Test
    void elArchivoDelProyectoTraeTerminosConPaginaYFuente() {
        VocabularioShuar vocabulario = VocabularioShuar.desdeClasspath();

        assertThat(vocabulario.fuente()).contains("Diccionario ilustrado shuar");
        assertThat(vocabulario.todos()).hasSizeGreaterThanOrEqualTo(10);
        assertThat(vocabulario.todos()).allSatisfy(t -> {
            assertThat(t.shuar()).isNotBlank();
            assertThat(t.espanol()).isNotBlank();
            assertThat(t.pagina()).isBetween(1, 90);
        });
    }

    @Test
    void lasPalabrasDeLaLunaCoincidenConElDiccionario() {
        VocabularioShuar vocabulario = VocabularioShuar.desdeClasspath();

        assertThat(vocabulario.termino("luna")).hasValueSatisfying(t -> {
            assertThat(t.shuar()).isEqualTo("nantu");
            assertThat(t.pagina()).isEqualTo(71);
        });
        assertThat(vocabulario.termino("estrella")).hasValueSatisfying(t -> assertThat(t.shuar()).isEqualTo("yaa"));
        assertThat(vocabulario.termino("sol")).hasValueSatisfying(t -> assertThat(t.shuar()).isEqualTo("etsa"));
    }

    @Test
    void sinPaginaElTerminoNoSePublicaYLaClaveFaltanteDevuelveVacio() {
        String yaml = """
                fuente: Diccionario de prueba
                terminos:
                  - {clave: luna, shuar: nantu, espanol: luna, categoria: Cielo, pagina: 71}
                  - {clave: sol, shuar: etsa, espanol: sol, categoria: Cielo}
                  - {clave: nube, shuar: yurankim, espanol: nube, categoria: Clima, pagina: cero}
                """;
        VocabularioShuar vocabulario = VocabularioShuar.desde(recurso(yaml));

        assertThat(vocabulario.todos()).extracting(VocabularioShuar.Termino::clave).containsExactly("luna");
        assertThat(vocabulario.termino("sol")).isEmpty();
        assertThat(vocabulario.termino("no-existe")).isEmpty();
    }

    @Test
    void sinFuenteGeneralNoSePublicaNingunTermino() {
        String yaml = """
                terminos:
                  - {clave: luna, shuar: nantu, espanol: luna, categoria: Cielo, pagina: 71}
                """;

        assertThat(VocabularioShuar.desde(recurso(yaml)).todos()).isEmpty();
    }

    private static ByteArrayResource recurso(String texto) {
        return new ByteArrayResource(texto.getBytes(StandardCharsets.UTF_8));
    }
}
