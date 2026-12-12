package ec.edu.epn.huertos.lunar.aplicacion;

import ec.edu.epn.huertos.lunar.dominio.EstadoLunar;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Archivo iCalendar (RFC 5545) con las lunas nuevas y llenas de un mes, como eventos de día
 * completo. Lo abren Google Calendar, Outlook y el calendario del celular. Cada evento lleva en su
 * descripción las labores tradicionales del periodo con sus fuentes.
 */
final class CalendarioIcs {

    private static final String FIN = "\r\n";
    private static final DateTimeFormatter DIA = DateTimeFormatter.BASIC_ISO_DATE;
    private static final DateTimeFormatter MARCA =
            DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'").withZone(ZoneOffset.UTC);

    private CalendarioIcs() {}

    static String generar(String titulo, List<EstadoLunar> fases, LaboresLunares labores, Instant ahora) {
        StringBuilder ics = new StringBuilder();
        linea(ics, "BEGIN:VCALENDAR");
        linea(ics, "VERSION:2.0");
        linea(ics, "PRODID:-//Allpana Huertos Medicinales Comunitarios//Fases lunares//ES");
        linea(ics, "CALSCALE:GREGORIAN");
        linea(ics, "METHOD:PUBLISH");
        linea(ics, "X-WR-CALNAME:" + escapar("Fases lunares · " + titulo));
        linea(ics, "X-WR-TIMEZONE:America/Guayaquil");
        for (EstadoLunar estado : fases) {
            String fecha = DIA.format(estado.fecha());
            linea(ics, "BEGIN:VEVENT");
            linea(ics, "UID:" + estado.fase().name().toLowerCase() + "-" + fecha + "@fases-lunares.allpana");
            linea(ics, "DTSTAMP:" + MARCA.format(ahora));
            linea(ics, "DTSTART;VALUE=DATE:" + fecha);
            linea(ics, "DTEND;VALUE=DATE:" + DIA.format(estado.fecha().plusDays(1)));
            linea(ics, "SUMMARY:" + escapar(estado.fase().nombre()));
            linea(ics, "DESCRIPTION:" + escapar(descripcion(estado, labores)));
            linea(ics, "TRANSP:TRANSPARENT");
            linea(ics, "END:VEVENT");
        }
        linea(ics, "END:VCALENDAR");
        return ics.toString();
    }

    private static String descripcion(EstadoLunar estado, LaboresLunares labores) {
        StringBuilder texto = new StringBuilder(estado.fase().nombre())
                .append(", según el calendario de fases lunares de Allpana (hora de Ecuador).");
        LaboresLunares.Labores delPeriodo = labores.de(estado.fase().periodo());
        if (delPeriodo == null || !delPeriodo.tieneFuente()) return texto.toString();
        texto.append("\n\nLabores tradicionales:");
        for (LaboresLunares.Labor labor : delPeriodo.labores()) {
            texto.append("\n- ").append(labor.texto());
            if (labor.tieneActividad())
                texto.append(" (se registra como ").append(labor.actividad().etiqueta()).append(')');
        }
        texto.append("\n\n").append(labores.aviso());
        texto.append("\n\nFuentes:");
        for (String fuente : delPeriodo.fuentes()) texto.append("\n- ").append(fuente);
        return texto.toString();
    }

    /** Escapa el texto de una propiedad según RFC 5545 §3.3.11. */
    static String escapar(String texto) {
        return texto.replace("\\", "\\\\")
                .replace(";", "\\;")
                .replace(",", "\\,")
                .replace("\r\n", "\n")
                .replace("\n", "\\n");
    }

    /** Agrega una línea plegada a 75 octetos, sin partir caracteres UTF-8 (RFC 5545 §3.1). */
    private static void linea(StringBuilder ics, String contenido) {
        int octetos = 0;
        int limite = 75;
        for (int i = 0; i < contenido.length(); ) {
            int punto = contenido.codePointAt(i);
            int tamano = new String(Character.toChars(punto)).getBytes(StandardCharsets.UTF_8).length;
            if (octetos + tamano > limite) {
                ics.append(FIN).append(' ');
                octetos = 0;
                limite = 74;
            }
            ics.appendCodePoint(punto);
            octetos += tamano;
            i += Character.charCount(punto);
        }
        ics.append(FIN);
    }
}
