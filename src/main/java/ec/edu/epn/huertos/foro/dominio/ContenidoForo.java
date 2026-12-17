package ec.edu.epn.huertos.foro.dominio;

import ec.edu.epn.huertos.compartido.dominio.Fechas;
import java.time.Instant;
import java.util.List;

public final class ContenidoForo {
    private ContenidoForo() {}

    public record Tema(long id, String titulo, String texto, String autor, Instant creadoEn,
                       long respuestas, boolean respuestaIa) {
        public String fecha() { return Fechas.hora(creadoEn); }
    }

    public record Respuesta(long id, String texto, String autor, Instant creadoEn, boolean generadaIa) {
        public String fecha() { return Fechas.hora(creadoEn); }
    }

    public record Hilo(Tema tema, List<Respuesta> respuestas) {}

    public record DestinoReporte(long temaId, Long respuestaId) {}

    public record Reporte(long id, String titulo, String contenido, boolean respuesta,
                          boolean visible, boolean temaVisible, String motivo, String informante,
                          Instant creadoEn, List<Decision> historial) {
        public String fecha() { return Fechas.hora(creadoEn); }
    }

    public record Decision(long reporteId, String revisor, boolean visible, Instant decididaEn) {
        public String fecha() { return Fechas.hora(decididaEn); }
    }

    public record Pagina<T>(List<T> elementos, int numero, boolean siguiente) {}
}
