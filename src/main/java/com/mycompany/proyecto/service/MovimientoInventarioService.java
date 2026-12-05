/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.proyecto.service;

/**
 *
 * @author jurge
 */

import com.mycompany.proyecto.domain.MovimientoInventario;
import com.mycompany.proyecto.domain.Producto;
import com.mycompany.proyecto.domain.Usuario;

import com.mycompany.proyecto.repository.MovimientoInventarioRepository;
import com.mycompany.proyecto.repository.ProductoRepository;
import com.mycompany.proyecto.repository.UsuarioRepository;

import java.time.LocalDateTime;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
@Service
public class MovimientoInventarioService {

    // HU20: ENTRADA y AJUSTE los registra bodega; VENTA y DEVOLUCION los registra el sistema
    // al confirmar o cancelar un pedido, así el historial explica todos los cambios de stock
    public static final List<String> TIPOS = List.of("ENTRADA", "AJUSTE", "VENTA", "DEVOLUCION");

    private static final int LARGO_REFERENCIA = 100;

    private final MovimientoInventarioRepository movimientoRepository;
    private final ProductoRepository productoRepository;
    private final UsuarioRepository usuarioRepository;

    public MovimientoInventarioService(
            MovimientoInventarioRepository movimientoRepository,
            ProductoRepository productoRepository,
            UsuarioRepository usuarioRepository) {

        this.movimientoRepository = movimientoRepository;
        this.productoRepository = productoRepository;
        this.usuarioRepository = usuarioRepository;
    }

@Transactional
public void registrarMovimiento(Long productoId,
        String tipo, int cantidad, String referencia, String correo) {

    // HU20: la referencia es obligatoria (número de factura del proveedor o motivo del ajuste)
    if (referencia == null || referencia.isBlank()
            || referencia.trim().length() > LARGO_REFERENCIA) {
        throw new IllegalArgumentException(
                "error.referenciaObligatoria");
    }

    // Con bloqueo: si se vende el repuesto mientras se registra la entrada, no se pierde ninguna de las dos
    Producto producto = productoRepository.findParaActualizarById(productoId)
            .orElseThrow(() -> new IllegalArgumentException(
                    "error.repuestoNoExiste"));

    Usuario usuario = usuarioRepository.findByCorreo(correo);

    if (usuario == null) {
        throw new IllegalArgumentException(
                "error.usuarioNoEncontrado");
    }

    int stockAnterior = producto.getStock();
    int stockNuevo;

    if ("ENTRADA".equals(tipo)) {

        if (cantidad <= 0) {
            throw new IllegalArgumentException(
                    "error.cantidadPositiva");
        }

        stockNuevo = stockAnterior + cantidad;

    } else if ("AJUSTE".equals(tipo)) {

        if (cantidad < 0) {
            throw new IllegalArgumentException(
                    "error.stockNegativo");
        }

        stockNuevo = cantidad;

    } else {
        // VENTA y DEVOLUCION no se registran a mano
        throw new IllegalArgumentException(
                "error.tipoMovimientoInvalido");
    }

    producto.setStock(stockNuevo);
    productoRepository.save(producto);

    registrarAutomatico(producto, usuario, tipo, cantidad,
            stockAnterior, stockNuevo, referencia.trim());
}

    /**
     * HU20: guarda un movimiento cuyo cambio de stock ya se hizo en otro lado
     * (venta, devolución de un pedido cancelado o edición del repuesto).
     * Se llama dentro de la transacción de quien cambió el stock.
     */
    @Transactional
    public void registrarAutomatico(Producto producto, Usuario usuario, String tipo,
                                    int cantidad, int stockAnterior, int stockNuevo,
                                    String referencia) {
        MovimientoInventario movimiento = new MovimientoInventario();
        movimiento.setProducto(producto);
        movimiento.setUsuario(usuario);
        movimiento.setTipo(tipo);
        movimiento.setCantidad(cantidad);
        movimiento.setStockAnterior(stockAnterior);
        movimiento.setStockNuevo(stockNuevo);
        movimiento.setFecha(LocalDateTime.now());
        movimiento.setReferencia(referencia);
        movimientoRepository.save(movimiento);
    }

     @Transactional(readOnly = true)
    public List<MovimientoInventario> listarMovimientos() {
    return movimientoRepository.findAllByOrderByFechaDesc();
}

    // HU20: historial con filtros por repuesto, tipo, rango de fechas y referencia
    @Transactional(readOnly = true)
    public List<MovimientoInventario> filtrar(Long productoId, String tipo,
                                              LocalDateTime inicio, LocalDateTime fin,
                                              String referencia) {
        String tipoFiltro = (tipo != null && TIPOS.contains(tipo)) ? tipo : null;
        String patron = null;
        if (referencia != null && !referencia.isBlank()) {
            patron = "%" + referencia.replace("%", "").replace("_", "").trim().toLowerCase() + "%";
        }
        return movimientoRepository.filtrar(productoId, tipoFiltro, inicio, fin, patron);
    }

}
