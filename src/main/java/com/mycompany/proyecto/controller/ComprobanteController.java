package com.mycompany.proyecto.controller;

import com.mycompany.proyecto.service.ComprobanteService;
import com.mycompany.proyecto.service.PedidoService;
import java.security.Principal;
import java.util.Locale;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;

/**
 * Descarga del comprobante PDF. Solo encuentra pedidos del usuario que inició
 * sesión, así nadie puede bajar el comprobante de otro cliente cambiando el id.
 */
@Controller
@RequestMapping("/pedidos")
public class ComprobanteController {

    private final PedidoService pedidoService;
    private final ComprobanteService comprobanteService;

    public ComprobanteController(PedidoService pedidoService, ComprobanteService comprobanteService) {
        this.pedidoService = pedidoService;
        this.comprobanteService = comprobanteService;
    }

    @GetMapping("/{id}/comprobante")
    public ResponseEntity<byte[]> descargar(@PathVariable Long id, Principal principal, Locale locale) {
        return pedidoService.buscarDeUsuario(id, principal.getName())
                .map(pedido -> ResponseEntity.ok()
                        .contentType(MediaType.APPLICATION_PDF)
                        .header(HttpHeaders.CONTENT_DISPOSITION,
                                "attachment; filename=\"comprobante-pedido-" + id + ".pdf\"")
                        .body(comprobanteService.generarPdf(pedido, locale)))
                .orElse(ResponseEntity.notFound().build());
    }
}
