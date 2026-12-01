package com.mycompany.proyecto.controller;

import com.mycompany.proyecto.domain.Categoria;
import com.mycompany.proyecto.service.CategoriaService;
import java.util.Optional;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** HU21: el administrador crea, edita, activa y desactiva categorías. */
@Controller
@RequestMapping("/admin/categorias")
public class CategoriaAdminController {

    private final CategoriaService categoriaService;

    public CategoriaAdminController(CategoriaService categoriaService) {
        this.categoriaService = categoriaService;
    }

    @GetMapping
    public String listar(Model model) {
        model.addAttribute("categorias", categoriaService.listarTodas());
        model.addAttribute("categoria", new Categoria());
        return "admin/categorias/listado";
    }

    @GetMapping("/editar/{id}")
    public String editar(@PathVariable Long id, Model model, RedirectAttributes redirect) {
        Optional<Categoria> categoria = categoriaService.buscarPorId(id);
        if (categoria.isEmpty()) {
            redirect.addFlashAttribute("error", "error.categoriaNoExiste");
            return "redirect:/admin/categorias";
        }
        model.addAttribute("categorias", categoriaService.listarTodas());
        model.addAttribute("categoria", categoria.get());
        return "admin/categorias/listado";
    }

    @PostMapping("/guardar")
    public String guardar(@RequestParam(required = false) Long id,
                          @RequestParam(required = false) String nombre,
                          RedirectAttributes redirect) {
        try {
            categoriaService.guardar(id, nombre);
            redirect.addFlashAttribute("mensaje", "categorias.msg.guardada");
        } catch (IllegalArgumentException | IllegalStateException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin/categorias";
    }

    @PostMapping("/desactivar/{id}")
    public String desactivar(@PathVariable Long id, RedirectAttributes redirect) {
        return cambiarActiva(id, false, "categorias.msg.desactivada", redirect);
    }

    @PostMapping("/activar/{id}")
    public String activar(@PathVariable Long id, RedirectAttributes redirect) {
        return cambiarActiva(id, true, "categorias.msg.activada", redirect);
    }

    private String cambiarActiva(Long id, boolean activa, String mensaje, RedirectAttributes redirect) {
        try {
            categoriaService.cambiarActiva(id, activa);
            redirect.addFlashAttribute("mensaje", mensaje);
        } catch (IllegalArgumentException | IllegalStateException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin/categorias";
    }
}
