package ec.edu.epn.huertos.foro.presentacion;

import ec.edu.epn.huertos.autenticacion.aplicacion.UsuarioAutenticado;
import ec.edu.epn.huertos.compartido.dominio.ReglaNegocioException;
import ec.edu.epn.huertos.foro.aplicacion.ForoIaServicio;
import ec.edu.epn.huertos.foro.aplicacion.ForoServicio;
import ec.edu.epn.huertos.foro.aplicacion.ForoServicio.CampoTemaInvalido;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class ForoController {
    private final ForoServicio foro;
    private final ForoIaServicio foroIa;

    public ForoController(ForoServicio foro, ForoIaServicio foroIa) {
        this.foro = foro;
        this.foroIa = foroIa;
    }

    @GetMapping("/foro")
    String buscar(@RequestParam(defaultValue = "") String q,
                  @RequestParam(defaultValue = "0") int pagina, Model modelo) {
        modelo.addAttribute("q", q);
        modelo.addAttribute("pagina", foro.buscar(q, pagina));
        return "foro/lista";
    }

    @GetMapping("/foro/nuevo")
    String nuevo() {
        return "foro/nuevo";
    }

    @PostMapping("/foro/temas")
    String publicar(@AuthenticationPrincipal UsuarioAutenticado usuario,
                    @RequestParam(defaultValue = "") String titulo, @RequestParam(defaultValue = "") String texto,
                    Model modelo, HttpServletResponse respuesta, RedirectAttributes destino) {
        long temaId;
        try {
            temaId = foro.publicarTema(usuario, titulo, texto);
        } catch (ReglaNegocioException e) {
            respuesta.setStatus(HttpStatus.UNPROCESSABLE_CONTENT.value());
            String atributo = "errorPublicacion";
            if (e instanceof CampoTemaInvalido invalido) {
                atributo = switch (invalido.campo()) {
                    case TITULO -> "errorTitulo";
                    case CONSULTA -> "errorConsulta";
                };
            }
            modelo.addAttribute(atributo, e.getMessage());
            modelo.addAttribute("tituloTema", titulo);
            modelo.addAttribute("consultaTema", texto);
            return "foro/nuevo";
        }
        // Si la IA falla, el tema ya está publicado.
        if (!foroIa.responderAutomaticamente(temaId)) {
            destino.addFlashAttribute("avisoIa",
                    "La respuesta automática no está disponible por ahora. La comunidad podrá responder tu tema.");
        }
        return "redirect:/foro/temas/" + temaId;
    }

    @GetMapping("/foro/temas/{temaId}")
    String hilo(@PathVariable long temaId, Model modelo) {
        modelo.addAttribute("hilo", foro.hilo(temaId));
        return "foro/hilo";
    }

    @PostMapping("/foro/temas/{temaId}/respuestas")
    String responder(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable long temaId,
                     @RequestParam(defaultValue = "") String texto, Model modelo, HttpServletResponse respuesta) {
        try {
            foro.responder(usuario, temaId, texto);
        } catch (ReglaNegocioException e) {
            respuesta.setStatus(HttpStatus.UNPROCESSABLE_CONTENT.value());
            modelo.addAttribute("errorRespuesta", e.getMessage());
            modelo.addAttribute("textoRespuesta", texto);
            return hilo(temaId, modelo);
        }
        return "redirect:/foro/temas/" + temaId + "#respuestas";
    }

    @PostMapping("/foro/temas/{temaId}/reportes")
    String reportar(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable long temaId,
                    @RequestParam(required = false) Long respuestaId, @RequestParam(defaultValue = "") String motivo,
                    Model modelo, HttpServletResponse respuesta, RedirectAttributes destino) {
        try {
            foro.reportar(usuario, temaId, respuestaId, motivo);
        } catch (ReglaNegocioException e) {
            respuesta.setStatus(HttpStatus.UNPROCESSABLE_CONTENT.value());
            modelo.addAttribute("errorReporte", e.getMessage());
            modelo.addAttribute("respuestaReportada", respuestaId);
            modelo.addAttribute("motivoReporte", motivo);
            return hilo(temaId, modelo);
        }
        destino.addFlashAttribute("confirmacion", "Se envió el reporte al personal revisor.");
        return "redirect:/foro/temas/" + temaId;
    }

    @GetMapping("/revision/foro")
    String bandeja(@AuthenticationPrincipal UsuarioAutenticado usuario,
                   @RequestParam(defaultValue = "0") int pagina, Model modelo) {
        modelo.addAttribute("pagina", foro.bandeja(usuario, pagina));
        return "foro/bandeja";
    }

    @PostMapping("/revision/foro/{reporteId}")
    String moderar(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable long reporteId,
                   @RequestParam boolean visible, @RequestParam(defaultValue = "0") int pagina) {
        foro.moderar(usuario, reporteId, visible);
        return "redirect:/revision/foro?pagina=" + Math.max(0, pagina);
    }
}
