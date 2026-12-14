package ec.edu.epn.huertos.huertos.presentacion;

import ec.edu.epn.huertos.autenticacion.aplicacion.UsuarioAutenticado;
import ec.edu.epn.huertos.compartido.dominio.ReglaNegocioException;
import ec.edu.epn.huertos.huertos.aplicacion.CatalogoServicio;
import ec.edu.epn.huertos.huertos.aplicacion.HuertoServicio;
import ec.edu.epn.huertos.huertos.aplicacion.HuertoVirtualServicio;
import ec.edu.epn.huertos.huertos.aplicacion.HuertosConsultaServicio;
import ec.edu.epn.huertos.huertos.aplicacion.PlantaVista;
import ec.edu.epn.huertos.huertos.aplicacion.SiembraPlanta;

import jakarta.validation.Valid;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Asistente para plantar en tres pasos: elegir la especie, indicar la cantidad y confirmar. Reúne
 * en un solo recorrido «agregar del catálogo» y «marcar plantada»; las reglas siguen en los
 * servicios.
 */
@Controller
public class AsistentePlantarController {
    private final CatalogoServicio catalogo;
    private final HuertoServicio huertos;
    private final HuertosConsultaServicio consultas;
    private final HuertoVirtualServicio huertoVirtual;

    public AsistentePlantarController(
            CatalogoServicio catalogo,
            HuertoServicio huertos,
            HuertosConsultaServicio consultas,
            HuertoVirtualServicio huertoVirtual) {
        this.catalogo = catalogo;
        this.huertos = huertos;
        this.consultas = consultas;
        this.huertoVirtual = huertoVirtual;
    }

    /** Paso 1: elegir la especie (primero lo que ya está en la lista y falta sembrar). */
    @GetMapping("/gestor/plantar")
    String elegir(
            @AuthenticationPrincipal UsuarioAutenticado usuario,
            @RequestParam(defaultValue = "") String q,
            Model model,
            RedirectAttributes flash) {
        if (soloLectura(usuario, flash)) return "redirect:/gestor";
        var mias =
                consultas.plantasDeGestor(usuario.getId()).stream()
                        .collect(Collectors.toMap(PlantaVista::getEspecieId, Function.identity()));
        model.addAttribute("q", q);
        model.addAttribute(
                "especies", catalogo.listarVista(usuario.getId(), q, null, "", null));
        model.addAttribute("mias", mias);
        model.addAttribute(
                "porPlantar", mias.values().stream().filter(p -> !p.isPlantada()).toList());
        return "gestor/plantar-elegir";
    }

    /** Paso 2: cuántas plantas y si ya están en la tierra. */
    @GetMapping("/gestor/plantar/{especieId}")
    String cantidad(
            @PathVariable Long especieId,
            @AuthenticationPrincipal UsuarioAutenticado usuario,
            Model model,
            RedirectAttributes flash) {
        if (soloLectura(usuario, flash)) return "redirect:/gestor";
        var registrada = registrada(usuario, especieId);
        var form = new SiembraPlanta();
        if (registrada != null && registrada.getCantidad() > 0) {
            form.setCantidad(registrada.getCantidad());
        }
        model.addAttribute("form", form);
        return pasoCantidad(usuario, especieId, registrada, model);
    }

    @PostMapping("/gestor/plantar/{especieId}")
    String plantar(
            @PathVariable Long especieId,
            @Valid @ModelAttribute("form") SiembraPlanta form,
            BindingResult errores,
            @AuthenticationPrincipal UsuarioAutenticado usuario,
            Model model,
            RedirectAttributes flash) {
        var registrada = registrada(usuario, especieId);
        if (form.isPlantada() && form.getCantidad() != null && form.getCantidad() < 1) {
            errores.rejectValue("cantidad", "minima", "Para sembrar indica al menos 1 planta.");
        }
        if (errores.hasErrors()) return pasoCantidad(usuario, especieId, registrada, model);
        try {
            if (registrada == null) {
                catalogo.seleccionarParaHuerto(usuario.getId(), especieId, form);
            } else {
                // Una ficha inactiva no se dibuja: al sembrarla vuelve a mostrarse.
                if (form.isPlantada() && !registrada.isActiva()) {
                    huertos.cambiarEstadoPlanta(usuario.getId(), registrada.getId(), true);
                }
                huertos.actualizarSiembra(usuario.getId(), registrada.getId(), form);
            }
        } catch (ReglaNegocioException e) {
            errores.reject("siembra", e.getMessage());
            return pasoCantidad(usuario, especieId, registrada, model);
        }
        return "redirect:/gestor/plantar/" + especieId + "/listo";
    }

    /** Paso 3: resultado y siguiente acción. */
    @GetMapping("/gestor/plantar/{especieId}/listo")
    String listo(
            @PathVariable Long especieId,
            @AuthenticationPrincipal UsuarioAutenticado usuario,
            Model model) {
        var registrada = registrada(usuario, especieId);
        if (registrada == null) return "redirect:/gestor/plantar";
        model.addAttribute("planta", registrada);
        return "gestor/plantar-listo";
    }

    private String pasoCantidad(
            UsuarioAutenticado usuario, Long especieId, PlantaVista registrada, Model model) {
        model.addAttribute("especie", catalogo.obtenerVista(usuario.getId(), especieId));
        model.addAttribute("registrada", registrada);
        return "gestor/plantar-cantidad";
    }

    private PlantaVista registrada(UsuarioAutenticado usuario, Long especieId) {
        return consultas.plantasDeGestor(usuario.getId()).stream()
                .filter(p -> p.getEspecieId().equals(especieId))
                .findFirst()
                .orElse(null);
    }

    private boolean soloLectura(UsuarioAutenticado usuario, RedirectAttributes flash) {
        if (huertoVirtual.paraGestor(usuario.getId()).puedeRegistrar()) return false;
        flash.addFlashAttribute(
                "error", "La comunidad está en modo de solo lectura; no se puede plantar.");
        return true;
    }
}
