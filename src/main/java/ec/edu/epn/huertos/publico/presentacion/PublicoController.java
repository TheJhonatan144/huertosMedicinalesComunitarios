package ec.edu.epn.huertos.publico.presentacion;
import ec.edu.epn.huertos.autenticacion.aplicacion.UsuarioAutenticado;
import ec.edu.epn.huertos.gamificacion.aplicacion.RankingInternoServicio;
import ec.edu.epn.huertos.publico.aplicacion.PublicoServicio;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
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
    private final ObjectProvider<RankingInternoServicio> rankingInterno;

    public PublicoController(PublicoServicio publico, ObjectProvider<RankingInternoServicio> rankingInterno) {
        this.publico = publico;
        this.rankingInterno = rankingInterno;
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
                   @RequestParam(required = false) String nombre,
                   @AuthenticationPrincipal UsuarioAutenticado usuario, Model model) {
        var general = publico.ranking();
        model.addAttribute("ranking", publico.filtrarRanking(general, provincia, nombre));
        model.addAttribute("podio", general.stream().limit(3).toList());
        model.addAttribute("provincias", general.stream().map(f -> f.provincia()).distinct().sorted().toList());
        model.addAttribute("provincia", provincia == null ? "" : provincia);
        model.addAttribute("nombre", nombre == null ? "" : nombre);
        model.addAttribute("hayComunidades", !general.isEmpty());
        model.addAttribute("totalComunidades", general.size());
        var servicio = usuario == null ? null : rankingInterno.getIfAvailable();
        var miRanking = servicio == null ? null : servicio.paraUsuario(usuario.getId(), usuario.getRol()).orElse(null);
        model.addAttribute("miRanking", miRanking);
        model.addAttribute("maximoPuntos", general.isEmpty() ? 1L : Math.max(1L, general.get(0).puntos()));
        model.addAttribute("miFilaGeneral", miRanking == null ? null : general.stream()
                .filter(f -> f.comunidadId().equals(miRanking.comunidadId())).findFirst().orElse(null));
        return "publico/ranking";
    }

    /** Datos del mapa para Leaflet; solo información pública. */
    @GetMapping("/api/publico/huertos")
    @ResponseBody
    List<PublicoServicio.HuertoMapa> huertosJson() {
        return publico.huertosParaMapa();
    }
}
