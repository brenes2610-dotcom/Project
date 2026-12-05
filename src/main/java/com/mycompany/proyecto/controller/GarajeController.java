package com.mycompany.proyecto.controller;

import com.mycompany.proyecto.service.MarcaService;
import com.mycompany.proyecto.service.VehiculoService;
import java.security.Principal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** HU14: "Mi garaje" del cliente. */
@Controller
@RequestMapping("/garaje")
public class GarajeController {

    private final VehiculoService vehiculoService;
    private final MarcaService marcaService;

    public GarajeController(VehiculoService vehiculoService, MarcaService marcaService) {
        this.vehiculoService = vehiculoService;
        this.marcaService = marcaService;
    }

    @GetMapping
    public String ver(Principal principal, Model model) {
        cargarVista(principal, model);
        return "garaje/listado";
    }

    @PostMapping("/guardar")
    public String guardar(@RequestParam(required = false) Long marca,
                          @RequestParam(required = false) String modelo,
                          @RequestParam(required = false) Integer anio,
                          @RequestParam(required = false) String alias,
                          Principal principal, Model model,
                          RedirectAttributes redirect) {
        try {
            vehiculoService.agregar(principal.getName(), marca, modelo, anio, alias);
            redirect.addFlashAttribute("todoOk", "garaje.msg.agregado");
            return "redirect:/garaje";
        } catch (IllegalArgumentException | IllegalStateException e) {
            // Se vuelve a mostrar la página con lo que el cliente ya había escrito
            cargarVista(principal, model);
            model.addAttribute("error", e.getMessage());
            model.addAttribute("marcaSel", marca);
            model.addAttribute("modelo", modelo);
            model.addAttribute("anio", anio);
            model.addAttribute("alias", alias);
            return "garaje/listado";
        }
    }

    @PostMapping("/{id}/eliminar")
    public String eliminar(@PathVariable Long id, Principal principal,
                           RedirectAttributes redirect) {
        try {
            vehiculoService.eliminar(id, principal.getName());
            redirect.addFlashAttribute("todoOk", "garaje.msg.eliminado");
        } catch (IllegalArgumentException | IllegalStateException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/garaje";
    }

    private void cargarVista(Principal principal, Model model) {
        model.addAttribute("vehiculos", vehiculoService.listarDeCliente(principal.getName()));
        model.addAttribute("marcas", marcaService.listar());
        model.addAttribute("maximo", VehiculoService.MAXIMO_VEHICULOS);
    }
}
