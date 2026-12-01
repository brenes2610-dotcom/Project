package com.mycompany.proyecto.controller;

import com.mycompany.proyecto.domain.Encargo;
import com.mycompany.proyecto.service.EncargoService;
import java.math.BigDecimal;
import java.util.Optional;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** HU18: el administrador responde los encargos de los clientes. */
@Controller
@RequestMapping("/admin/encargos")
public class EncargoAdminController {

    private final EncargoService encargoService;

    public EncargoAdminController(EncargoService encargoService) {
        this.encargoService = encargoService;
    }

    @GetMapping
    public String listar(Model model) {
        model.addAttribute("encargos", encargoService.listarTodos());
        return "admin/encargos/listado";
    }

    @GetMapping("/{id}/responder")
    public String responderForm(@PathVariable Long id, Model model, RedirectAttributes redirect) {
        Optional<Encargo> encargo = encargoService.buscarPorId(id);
        if (encargo.isEmpty() || !"PENDIENTE".equals(encargo.get().getEstado())) {
            redirect.addFlashAttribute("error",
                    encargo.isEmpty() ? "error.encargoNoExiste" : "error.encargoYaRespondido");
            return "redirect:/admin/encargos";
        }
        model.addAttribute("encargo", encargo.get());
        return "admin/encargos/responder";
    }

    @PostMapping("/{id}/responder")
    public String responder(@PathVariable Long id,
                            @RequestParam(required = false) BigDecimal precio,
                            @RequestParam(required = false) Integer diasEntrega,
                            RedirectAttributes redirect) {
        try {
            encargoService.responder(id, precio, diasEntrega);
            redirect.addFlashAttribute("mensaje", "encargos.msg.respondido");
            return "redirect:/admin/encargos";
        } catch (IllegalArgumentException | IllegalStateException e) {
            redirect.addFlashAttribute("error", e.getMessage());
            return "redirect:/admin/encargos/" + id + "/responder";
        }
    }

    @PostMapping("/{id}/no-disponible")
    public String noDisponible(@PathVariable Long id,
                               @RequestParam(required = false) String nota,
                               RedirectAttributes redirect) {
        try {
            encargoService.marcarNoDisponible(id, nota);
            redirect.addFlashAttribute("mensaje", "encargos.msg.respondido");
            return "redirect:/admin/encargos";
        } catch (IllegalArgumentException | IllegalStateException e) {
            redirect.addFlashAttribute("error", e.getMessage());
            return "redirect:/admin/encargos/" + id + "/responder";
        }
    }
}
