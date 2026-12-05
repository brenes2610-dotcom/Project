/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.proyecto.service;
import com.mycompany.proyecto.domain.Carrito;
import com.mycompany.proyecto.domain.CarritoItem;
import com.mycompany.proyecto.domain.DetallePedido;
import com.mycompany.proyecto.domain.Pedido;
import com.mycompany.proyecto.domain.Producto;
import com.mycompany.proyecto.domain.Usuario;
import com.mycompany.proyecto.repository.CarritoRepository;
import com.mycompany.proyecto.repository.PedidoRepository;
import com.mycompany.proyecto.repository.ProductoRepository;
import com.mycompany.proyecto.repository.UsuarioRepository;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
/**
 *
 * @author brene
 */

@Service
public class PedidoService {
    public static final List<String> METODOS_PAGO =
            List.of("SINPE Móvil", "Tarjeta", "Contra entrega");

    private final PedidoRepository pedidoRepository;
    private final ProductoRepository productoRepository;
    private final CarritoRepository carritoRepository;
    private final CarritoService carritoService;
    private final MovimientoInventarioService movimientoService;
    private final UsuarioRepository usuarioRepository;

    public PedidoService(PedidoRepository pedidoRepository,
                         ProductoRepository productoRepository,
                         CarritoRepository carritoRepository,
                         CarritoService carritoService,
                         MovimientoInventarioService movimientoService,
                         UsuarioRepository usuarioRepository) {
        this.pedidoRepository = pedidoRepository;
        this.productoRepository = productoRepository;
        this.carritoRepository = carritoRepository;
        this.carritoService = carritoService;
        this.movimientoService = movimientoService;
        this.usuarioRepository = usuarioRepository;
    }

    // HU20: referencia con la que ventas y devoluciones quedan en el historial de movimientos
    public static String referenciaPedido(Long idPedido) {
        return "Pedido #" + idPedido;
    }

    @Transactional
    public Pedido confirmarPedido(String correo, String direccionEntrega, String metodoPago) {
        if (direccionEntrega == null || direccionEntrega.isBlank()) {
            throw new IllegalArgumentException("error.direccionObligatoria");
        }
        if (metodoPago == null || !METODOS_PAGO.contains(metodoPago)) {
            throw new IllegalArgumentException("error.metodoPagoInvalido");
        }

        Carrito carrito = carritoService.obtenerCarrito(correo);
        if (carrito.getItems().isEmpty()) {
            throw new IllegalStateException("error.carritoVacio");
        }

        Pedido pedido = new Pedido();
        pedido.setUsuario(carrito.getUsuario());
        pedido.setFecha(LocalDateTime.now());
        pedido.setEstado("PENDIENTE");
        pedido.setDireccionEntrega(direccionEntrega.trim());
        pedido.setMetodoPago(metodoPago);

        BigDecimal total = BigDecimal.ZERO;
        // HU20: stock que quedó de cada repuesto, para el movimiento de VENTA
        Map<Long, Integer> stockDespues = new HashMap<>();
        for (CarritoItem item : carrito.getItems()) {
            Producto producto = productoRepository.findById(item.getProducto().getId())
                    .orElseThrow(() -> new IllegalStateException("error.repuestoYaNoExiste"));

            if (!producto.isActivo() || item.getCantidad() > producto.getStock()) {
                throw new IllegalStateException("error.stockInsuficiente");
            }

            DetallePedido detalle = new DetallePedido();
            detalle.setPedido(pedido);
            detalle.setProducto(producto);
            detalle.setCantidad(item.getCantidad());
            detalle.setPrecioUnitario(producto.getPrecio());
            pedido.getDetalles().add(detalle);

            // El if de arriba usa el stock leído al cargar el carrito; el descuento real
            // se valida en la BD para que dos compras al mismo tiempo no vendan de más
            if (productoRepository.descontarStock(producto.getId(), item.getCantidad()) == 0) {
                throw new IllegalStateException("error.stockInsuficiente");
            }
            stockDespues.put(producto.getId(), productoRepository.consultarStock(producto.getId()));

            total = total.add(detalle.getSubtotal());
        }
        pedido.setTotal(total);

        Pedido guardado = pedidoRepository.save(pedido);

        // HU20: cada repuesto vendido queda en el historial con la referencia del pedido
        for (DetallePedido detalle : guardado.getDetalles()) {
            int stockNuevo = stockDespues.get(detalle.getProducto().getId());
            movimientoService.registrarAutomatico(detalle.getProducto(), guardado.getUsuario(),
                    "VENTA", detalle.getCantidad(), stockNuevo + detalle.getCantidad(), stockNuevo,
                    referenciaPedido(guardado.getId()));
        }

        carrito.getItems().clear();
        carritoRepository.save(carrito);

        return guardado;
    }

    @Transactional(readOnly = true)
    public Optional<Pedido> buscarDeUsuario(Long idPedido, String correo) {
        return pedidoRepository.findByIdAndUsuarioCorreo(idPedido, correo);
    }
    
@Transactional(readOnly = true)
public List<Pedido> consultarHistorial(String correo) {

    return pedidoRepository
            .findByUsuarioCorreoOrderByFechaDesc(correo);
}

@Transactional(readOnly = true)
public List<Pedido> listarPedidos(String estado,
        LocalDateTime fechaInicio,
        LocalDateTime fechaFin) {

    boolean tieneEstado = estado != null && !estado.isBlank();
    boolean tieneFechas = fechaInicio != null && fechaFin != null;

    if (tieneEstado && tieneFechas) {
        return pedidoRepository
                .findByEstadoAndFechaBetweenOrderByFechaDesc(
                        estado, fechaInicio, fechaFin);
    }

    if (tieneEstado) {
        return pedidoRepository
                .findByEstadoOrderByFechaDesc(estado);
    }

    if (tieneFechas) {
        return pedidoRepository
                .findByFechaBetweenOrderByFechaDesc(
                        fechaInicio, fechaFin);
    }

    return pedidoRepository.findAllByOrderByFechaDesc();
}

// correoResponsable: quien hace el cambio; queda como responsable de la DEVOLUCION en el historial (HU20)
@Transactional
public void cambiarEstado(Long idPedido, String nuevoEstado, String correoResponsable) {

    List<String> estadosPermitidos = List.of(
            "PENDIENTE",
            "EN_PREPARACION",
            "ENVIADO",
            "ENTREGADO",
            "CANCELADO"
    );

    if (nuevoEstado == null
            || !estadosPermitidos.contains(nuevoEstado)) {
        throw new IllegalArgumentException(
                "error.estadoInvalido");
    }

    Pedido pedido = pedidoRepository.findById(idPedido)
            .orElseThrow(() -> new IllegalArgumentException(
                    "error.pedidoNoExiste"));

    if (nuevoEstado.equals(pedido.getEstado())) {
        return;
    }
    // Un pedido cancelado ya devolvió su stock; reactivarlo lo descontaría dos veces
    if ("CANCELADO".equals(pedido.getEstado())) {
        throw new IllegalStateException("error.pedidoCancelado");
    }
    if ("CANCELADO".equals(nuevoEstado)) {
        Usuario responsable = correoResponsable == null ? null
                : usuarioRepository.findByCorreo(correoResponsable);
        if (responsable == null) {
            responsable = pedido.getUsuario();
        }
        for (DetallePedido detalle : pedido.getDetalles()) {
            Long idProducto = detalle.getProducto().getId();
            productoRepository.devolverStock(idProducto, detalle.getCantidad());
            // HU20: la devolución también queda en el historial
            int stockNuevo = productoRepository.consultarStock(idProducto);
            movimientoService.registrarAutomatico(detalle.getProducto(), responsable,
                    "DEVOLUCION", detalle.getCantidad(), stockNuevo - detalle.getCantidad(), stockNuevo,
                    referenciaPedido(pedido.getId()));
        }
    }

    pedido.setEstado(nuevoEstado);
    pedidoRepository.save(pedido);
}

// HU16: el cliente cancela su propio pedido solo mientras siga pendiente
@Transactional
public void cancelarDeCliente(Long idPedido, String correo) {

    Pedido pedido = pedidoRepository.findByIdAndUsuarioCorreo(idPedido, correo)
            .orElseThrow(() -> new IllegalArgumentException(
                    "error.pedidoNoExiste"));

    if (!"PENDIENTE".equals(pedido.getEstado())) {
        throw new IllegalStateException("error.soloPendiente");
    }

    cambiarEstado(idPedido, "CANCELADO", correo);
}

}
