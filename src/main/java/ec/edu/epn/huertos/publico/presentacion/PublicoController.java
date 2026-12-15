package ec.edu.epn.huertos.publico.presentacion;
import ec.edu.epn.huertos.publico.aplicacion.PublicoServicio;
import java.util.List;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class PublicoController {

    private final PublicoServicio publico;

    public PublicoController(PublicoServicio publico) {
        this.publico = publico;
    }

    @GetMapping("/")
    String inicio(Model model) {
        model.addAttribute("ranking", publico.ranking().stream().limit(5).toList());
        model.addAttribute("huertos", publico.huertosParaMapa().size());
        return "publico/inicio";
    }

    @GetMapping("/mapa")
    String mapa(Model model) {
        model.addAttribute("huertos", publico.huertosParaMapa());
        return "publico/mapa";
    }

    @GetMapping("/comunidades/{id}")
    String comunidad(@PathVariable Long id, Model model) {
        model.addAttribute("ficha", publico.ficha(id));
        return "publico/comunidad";
    }

    @GetMapping("/ranking")
    String ranking(@RequestParam(required = false) String provincia,
                   @RequestParam(required = false) String nombre, Model model) {
        var general = publico.ranking();
        model.addAttribute("ranking", publico.filtrarRanking(general, provincia, nombre));
        model.addAttribute("podio", general.stream().limit(3).toList());
        model.addAttribute("provincias", general.stream().map(f -> f.provincia()).distinct().sorted().toList());
        model.addAttribute("provincia", provincia == null ? "" : provincia);
        model.addAttribute("nombre", nombre == null ? "" : nombre);
        model.addAttribute("hayComunidades", !general.isEmpty());
        return "publico/ranking";
    }

    /** Datos del mapa para Leaflet; solo información pública. */
    @GetMapping("/api/publico/huertos")
    @ResponseBody
    List<PublicoServicio.HuertoMapa> huertosJson() {
        return publico.huertosParaMapa();
    }
}
