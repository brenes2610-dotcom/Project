/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.proyecto.controller;

/**
 *
 * @author jurge
 */
import com.mycompany.proyecto.service.MovimientoInventarioService;
import com.mycompany.proyecto.service.ProductoService;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import java.security.Principal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
@Controller
@RequestMapping("/inventario")
public class InventarioController {

    private final MovimientoInventarioService movimientoInventarioService;
    private final ProductoService productoService;

    public InventarioController(
            MovimientoInventarioService movimientoInventarioService,
            ProductoService productoService) {

        this.movimientoInventarioService = movimientoInventarioService;
        this.productoService = productoService;
    }
    
@GetMapping
public String listar(Model model) {

    model.addAttribute("productos",
            productoService.listarTodos());

    return "inventario/listado";
}

// HU20: historial con filtros por repuesto, tipo, fechas y referencia
@GetMapping("/historial")
public String historial(
        @RequestParam(required = false) Long productoId,
        @RequestParam(required = false) String tipo,
        @RequestParam(required = false) String fechaInicio,
        @RequestParam(required = false) String fechaFin,
        @RequestParam(required = false) String referencia,
        Model model) {

    LocalDate desde = leerFecha(fechaInicio);
    LocalDate hasta = leerFecha(fechaFin);
    if (desde != null && hasta != null && desde.isAfter(hasta)) {
        LocalDate temporal = desde;
        desde = hasta;
        hasta = temporal;
    }

    model.addAttribute("movimientos",
            movimientoInventarioService.filtrar(
                    productoId,
                    tipo,
                    desde == null ? null : desde.atStartOfDay(),
                    hasta == null ? null : hasta.plusDays(1).atStartOfDay().minusNanos(1),
                    referencia));

    model.addAttribute("productos", productoService.listarTodos());
    model.addAttribute("tipos", MovimientoInventarioService.TIPOS);
    model.addAttribute("productoSel", productoId);
    model.addAttribute("tipoSel", tipo);
    model.addAttribute("fechaInicio", desde);
    model.addAttribute("fechaFin", hasta);
    model.addAttribute("referencia", referencia);

    return "inventario/historial";
}

// Una fecha mal escrita en la URL se ignora en lugar de mostrar un error
private LocalDate leerFecha(String texto) {
    if (texto == null || texto.isBlank()) {
        return null;
    }
    try {
        return LocalDate.parse(texto);
    } catch (DateTimeParseException e) {
        return null;
    }
}

@PostMapping("/registrar")
public String registrar(
        @RequestParam Long productoId,
        @RequestParam String tipo,
        @RequestParam int cantidad,
        @RequestParam(required = false) String referencia,
        Principal principal,
        RedirectAttributes redirect) {

    try {
        movimientoInventarioService.registrarMovimiento(
                productoId,
                tipo,
                cantidad,
                referencia,
                principal.getName());

        redirect.addFlashAttribute("mensaje",
                "inventario.msg.registrado");

    } catch (IllegalArgumentException | IllegalStateException e) {

        redirect.addFlashAttribute("error", e.getMessage());

    } catch (Exception e) {

        redirect.addFlashAttribute("error",
                "inventario.error.registrar");
    }

    return "redirect:/inventario";
}
}
