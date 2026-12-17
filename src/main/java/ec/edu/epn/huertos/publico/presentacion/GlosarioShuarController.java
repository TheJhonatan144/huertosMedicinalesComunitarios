package ec.edu.epn.huertos.publico.presentacion;

import ec.edu.epn.huertos.publico.aplicacion.GlosarioShuar;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class GlosarioShuarController {

    private final GlosarioShuar glosario;

    public GlosarioShuarController(GlosarioShuar glosario) {
        this.glosario = glosario;
    }

    @GetMapping("/glosario-shuar")
    String consultar(@RequestParam(defaultValue = "") String q,
                     @RequestParam(defaultValue = "") String categoria, Model model) {
        model.addAttribute("consulta", q);
        model.addAttribute("categoria", categoria);
        model.addAttribute("categorias", glosario.categorias());
        model.addAttribute("terminos", glosario.buscar(q, categoria));
        var todos = glosario.buscar("", "");
        model.addAttribute("totalTerminos", todos.size());
        model.addAttribute("totalFuentes", todos.stream().map(GlosarioShuar.Termino::fuente).distinct().count());
        return "publico/glosario-shuar";
    }
}
