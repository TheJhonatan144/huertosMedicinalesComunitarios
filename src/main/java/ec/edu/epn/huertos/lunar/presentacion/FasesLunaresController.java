package ec.edu.epn.huertos.lunar.presentacion;

import ec.edu.epn.huertos.lunar.aplicacion.FasesLunaresServicio;
import ec.edu.epn.huertos.lunar.dominio.CalculadoraLunar;
import ec.edu.epn.huertos.lunar.dominio.DibujoLuna;
import ec.edu.epn.huertos.lunar.dominio.EstadoLunar;
import ec.edu.epn.huertos.lunar.dominio.FaseLunar;

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.Arrays;
import java.util.List;

/**
 * Página pública «Fases lunares» (HU-043 y HU-044). Funciona sin JavaScript: las flechas de mes y
 * los días son enlaces; js/fases-lunares.js solo mejora la interacción (panel sin recargar,
 * flechas del teclado y deslizador animado).
 */
@Controller
public class FasesLunaresController {

    /** Fase de la leyenda con su dibujo; el deslizador toma de aquí los nombres. */
    public record FaseLeyenda(FaseLunar fase, String trazo) {}

    private static final List<FaseLeyenda> LEYENDA =
            Arrays.stream(FaseLunar.values())
                    .map(f -> new FaseLeyenda(f, DibujoLuna.trazoIluminado(f.ordinal() / 8.0, 12, 10)))
                    .toList();

    private final FasesLunaresServicio servicio;

    public FasesLunaresController(FasesLunaresServicio servicio) {
        this.servicio = servicio;
    }

    @GetMapping("/fases-lunares")
    String calendario(
            @RequestParam(required = false) String mes,
            @RequestParam(required = false) String dia,
            Model model) {
        LocalDate elegido = fecha(dia);
        YearMonth pedido = mes(mes);
        if (pedido == null && elegido != null) pedido = YearMonth.from(elegido);
        var calendario = servicio.calendario(pedido);
        if (elegido != null && !YearMonth.from(elegido).equals(calendario.mes())) elegido = null;
        EstadoLunar detalle = servicio.detalle(elegido, calendario.mes());
        model.addAttribute("calendario", calendario);
        model.addAttribute("mesHoy", YearMonth.from(calendario.hoy()));
        model.addAttribute("detalle", detalle);
        model.addAttribute("diaElegido", elegido);
        model.addAttribute("fechaDetalle", FasesLunaresServicio.fechaConDia(detalle.fecha()));
        model.addAttribute("trazoDetalle", DibujoLuna.trazoIluminado(detalle.fraccion(), 100, 90));
        model.addAttribute("proximaDetalle", servicio.textoProximaPrincipal(detalle.fecha()));
        model.addAttribute("labores", servicio.labores());
        model.addAttribute("cicloDias", CalculadoraLunar.CICLO_DIAS);
        model.addAttribute("leyenda", LEYENDA);
        EstadoLunar hoy = servicio.estadoDeHoy();
        model.addAttribute("estadoHoy", hoy);
        model.addAttribute("resumenHoy", servicio.resumenDeHoy());
        model.addAttribute("laborHoy", servicio.laborDeHoy());
        model.addAttribute("ciclo", servicio.cicloDeHoy());
        model.addAttribute("fechaLlena", FasesLunaresServicio.diaYMes(servicio.proximaLlena().fecha()));
        model.addAttribute("faltaLlena", servicio.faltaParaLlena());
        model.addAttribute("trazoHoy", DibujoLuna.trazoIluminado(hoy.fraccion(), 100, 90));
        model.addAttribute("shuar", servicio.vocabulario().porClave());
        model.addAttribute("vocabulario", servicio.vocabulario());
        return "publico/fases-lunares";
    }

    /** Lunas nuevas y llenas del mes como archivo .ics (misma ruta pública, con formato=ics). */
    @GetMapping(value = "/fases-lunares", params = "formato=ics")
    ResponseEntity<byte[]> exportarCalendario(@RequestParam(required = false) String mes) {
        FasesLunaresServicio.Exportacion archivo = servicio.exportarMes(mes(mes));
        return ResponseEntity.ok()
                .contentType(new MediaType("text", "calendar", StandardCharsets.UTF_8))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(archivo.nombreArchivo()).build().toString())
                .body(archivo.contenido().getBytes(StandardCharsets.UTF_8));
    }

    private static YearMonth mes(String texto) {
        try {
            return texto == null || texto.isBlank() ? null : YearMonth.parse(texto.strip());
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    private static LocalDate fecha(String texto) {
        try {
            return texto == null || texto.isBlank() ? null : LocalDate.parse(texto.strip());
        } catch (DateTimeParseException e) {
            return null;
        }
    }
}
