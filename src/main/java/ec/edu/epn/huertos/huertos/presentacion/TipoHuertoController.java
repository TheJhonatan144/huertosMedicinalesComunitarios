package ec.edu.epn.huertos.huertos.presentacion;

import ec.edu.epn.huertos.autenticacion.aplicacion.UsuarioAutenticado;
import ec.edu.epn.huertos.compartido.dominio.ReglaNegocioException;
import ec.edu.epn.huertos.huertos.aplicacion.HuertoServicio;
import ec.edu.epn.huertos.huertos.aplicacion.HuertoVirtualServicio;
import ec.edu.epn.huertos.huertos.aplicacion.HuertosConsultaServicio;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

/**
 * Elegir el tipo de huerto y de cerca viendo el resultado, sin tener que rellenar de nuevo todos los
 * datos de la comunidad. Las reglas siguen en {@link HuertoServicio}.
 */
@Controller
public class TipoHuertoController {

    /** Código guardado, nombre corto y explicación en lenguaje sencillo. */
    public record Opcion(String codigo, String nombre, String detalle) {}

    public record Grupo(String nombre, List<Opcion> opciones) {}

    private static final List<Grupo> CULTIVOS =
            List.of(
                    new Grupo(
                            "En la tierra",
                            List.of(
                                    new Opcion("TIERRA_SURCOS", "Surcos", "Zanjas en línea"),
                                    new Opcion("TIERRA_CAMADAS", "Camadas", "Camas planas elevadas"),
                                    new Opcion("TIERRA_CAMELLONES", "Camellones", "Lomos con canales de agua"),
                                    new Opcion("TIERRA_TERRAZAS", "Terrazas", "Escalones en la ladera"))),
                    new Grupo(
                            "En el aire",
                            List.of(
                                    new Opcion("VERTICAL_PAREDES", "Vertical", "Repisas en una pared"),
                                    new Opcion("COLGANTE_TECHOS", "Colgante", "Macetas desde el techo"))),
                    new Grupo(
                            "En recipientes",
                            List.of(
                                    new Opcion("PISO_MACETAS", "Macetas", "Sobre el piso"),
                                    new Opcion("PISO_BOTELLAS_PATIO", "Botellas", "Reutilizadas, en el patio"),
                                    new Opcion("PISO_LLANTAS_PATIO", "Llantas", "Reutilizadas, en el patio"),
                                    new Opcion("PISO_TERRAZA", "Terraza", "Jardineras en la azotea"),
                                    new Opcion("PISO_GRADAS", "Gradas", "Macetas en los escalones"),
                                    new Opcion("PISO_BALCONES", "Balcones", "En cada balcón"),
                                    new Opcion("PISO_FILOS_VENTANA", "Ventanas", "En el filo de la ventana"))));

    private static final List<Opcion> CERCAS =
            List.of(
                    new Opcion("VIVA", "Cerca viva", "Arbustos, lavanda o árboles"),
                    new Opcion("NATURAL", "Natural", "Caña guadua o bahareque"),
                    new Opcion("RECICLADO", "Reciclada", "Botellas, tablas o llantas"),
                    new Opcion("METALICO", "Metálica", "Alambre"),
                    new Opcion("CONVENCIONAL", "Ladrillo", "Piedra, ladrillo o bloque"));

    private final HuertoServicio huertos;
    private final HuertosConsultaServicio consultas;
    private final HuertoVirtualServicio huertoVirtual;

    public TipoHuertoController(
            HuertoServicio huertos,
            HuertosConsultaServicio consultas,
            HuertoVirtualServicio huertoVirtual) {
        this.huertos = huertos;
        this.consultas = consultas;
        this.huertoVirtual = huertoVirtual;
    }

    @GetMapping("/gestor/huerto/tipo")
    String elegir(
            @AuthenticationPrincipal UsuarioAutenticado usuario,
            Model model,
            RedirectAttributes flash) {
        var huerto = huertoVirtual.paraGestor(usuario.getId());
        if (!huerto.puedeRegistrar()) {
            flash.addFlashAttribute("error", "La comunidad está en modo de solo lectura.");
            return "redirect:/gestor";
        }
        model.addAttribute("cultivos", CULTIVOS);
        model.addAttribute("cercas", CERCAS);
        // Solo se dibuja un tipo: queda marcado el principal.
        model.addAttribute("elegido", huerto.tipos().stream().findFirst().orElse(""));
        model.addAttribute("cercadas", consultas.gruposCerramientoDeGestor(usuario.getId()));
        return "gestor/huerto-tipo";
    }

    @PostMapping("/gestor/huerto/tipo")
    String guardar(
            @AuthenticationPrincipal UsuarioAutenticado usuario,
            @RequestParam(required = false) String diseno,
            @RequestParam(required = false) List<String> cercas,
            RedirectAttributes flash) {
        try {
            huertos.actualizarTipo(
                    usuario.getId(), diseno == null ? List.of() : List.of(diseno), cercas);
        } catch (ReglaNegocioException e) {
            flash.addFlashAttribute("error", e.getMessage());
            return "redirect:/gestor/huerto/tipo";
        }
        flash.addFlashAttribute("mensaje", "Tu huerto ya se ve con el nuevo tipo.");
        return "redirect:/gestor#mi-huerto";
    }
}
