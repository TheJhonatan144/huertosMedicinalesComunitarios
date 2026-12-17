package ec.edu.epn.huertos.gamificacion.presentacion;

import ec.edu.epn.huertos.autenticacion.aplicacion.UsuarioAutenticado;
import ec.edu.epn.huertos.gamificacion.aplicacion.RankingInternoServicio;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class RankingInternoController {
    private final RankingInternoServicio ranking;

    public RankingInternoController(RankingInternoServicio ranking) { this.ranking = ranking; }

    @GetMapping("/gestor/ranking")
    String gestor(@AuthenticationPrincipal UsuarioAutenticado usuario, Model model) {
        model.addAttribute("rankingInterno", ranking.paraGestor(usuario.getId()));
        return "gamificacion/ranking-interno";
    }

    @GetMapping("/participante/ranking")
    String participante(@AuthenticationPrincipal UsuarioAutenticado usuario, Model model) {
        model.addAttribute("rankingInterno", ranking.paraParticipante(usuario.getId()));
        return "gamificacion/ranking-interno";
    }
}
