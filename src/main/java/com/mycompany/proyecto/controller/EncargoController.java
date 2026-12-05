package com.mycompany.proyecto.controller;

import com.mycompany.proyecto.service.EncargoService;
import com.mycompany.proyecto.service.MarcaService;
import java.security.Principal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** HU17: el cliente solicita repuestos por encargo y responde a la cotización. */
@Controller
@RequestMapping("/encargos")
public class EncargoController {

    private final EncargoService encargoService;
    private final MarcaService marcaService;

    public EncargoController(EncargoService encargoService, MarcaService marcaService) {
        this.encargoService = encargoService;
        this.marcaService = marcaService;
    }

    @GetMapping
    public String listar(Principal principal, Model model) {
        model.addAttribute("encargos", encargoService.listarDeCliente(principal.getName()));
        return "encargos/listado";
    }

    @GetMapping("/nuevo")
    public String nuevo(@RequestParam(required = false) Long marca,
                        @RequestParam(required = false) String modelo,
                        @RequestParam(required = false) Integer anio,
                        Model model) {
        model.addAttribute("marcas", marcaService.listar());
        // HU14: desde "Mi garaje" el formulario llega con el vehículo ya escrito
        model.addAttribute("marcaSel", marca);
        model.addAttribute("modelo", modelo);
        model.addAttribute("anio", anio);
        return "encargos/formulario";
    }

    @PostMapping("/guardar")
    public String guardar(@RequestParam(required = false) Long marca,
                          @RequestParam(required = false) String modelo,
                          @RequestParam(required = false) Integer anio,
                          @RequestParam(required = false) String descripcion,
                          Principal principal, Model model,
                          RedirectAttributes redirect) {
        try {
            encargoService.solicitar(principal.getName(), marca, modelo, anio, descripcion);
            redirect.addFlashAttribute("todoOk", "encargos.msg.enviado");
            return "redirect:/encargos";
        } catch (IllegalArgumentException | IllegalStateException e) {
            // Se vuelve a mostrar el formulario con lo que el cliente ya había escrito
            model.addAttribute("error", e.getMessage());
            model.addAttribute("marcas", marcaService.listar());
            model.addAttribute("marcaSel", marca);
            model.addAttribute("modelo", modelo);
            model.addAttribute("anio", anio);
            model.addAttribute("descripcion", descripcion);
            return "encargos/formulario";
        }
    }

    @PostMapping("/{id}/aceptar")
    public String aceptar(@PathVariable Long id, Principal principal, RedirectAttributes redirect) {
        return decidir(id, principal, true, "encargos.msg.aceptado", redirect);
    }

    @PostMapping("/{id}/rechazar")
    public String rechazar(@PathVariable Long id, Principal principal, RedirectAttributes redirect) {
        return decidir(id, principal, false, "encargos.msg.rechazado", redirect);
    }

    private String decidir(Long id, Principal principal, boolean acepta, String mensaje,
                           RedirectAttributes redirect) {
        try {
            encargoService.decidir(id, principal.getName(), acepta);
            redirect.addFlashAttribute("todoOk", mensaje);
        } catch (IllegalArgumentException | IllegalStateException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/encargos";
    }
}
