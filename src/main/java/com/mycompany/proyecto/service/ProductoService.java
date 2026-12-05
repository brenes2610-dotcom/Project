/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.proyecto.service;
import com.mycompany.proyecto.domain.Producto;
import com.mycompany.proyecto.domain.Usuario;
import com.mycompany.proyecto.repository.ProductoRepository;
import com.mycompany.proyecto.repository.UsuarioRepository;
import java.math.BigDecimal;
import java.time.Year;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
/**
 *
 * @author brene
 */
@Service
public class ProductoService {
    private final ProductoRepository productoRepository;
    private final MovimientoInventarioService movimientoService;
    private final UsuarioRepository usuarioRepository;

    public ProductoService(ProductoRepository productoRepository,
                           MovimientoInventarioService movimientoService,
                           UsuarioRepository usuarioRepository) {
        this.productoRepository = productoRepository;
        this.movimientoService = movimientoService;
        this.usuarioRepository = usuarioRepository;
    }

    // HU11 (texto: nombre o código) y HU12 (modelo y año del vehículo) se suman a los filtros anteriores
    @Transactional(readOnly = true)
    public List<Producto> filtrar(String texto, Long idCategoria, Long idMarca,
                                  String modelo, Integer anio,
                                  BigDecimal precioMin, BigDecimal precioMax) {
        if (precioMin != null && precioMax != null && precioMin.compareTo(precioMax) > 0) {
            BigDecimal temporal = precioMin;
            precioMin = precioMax;
            precioMax = temporal;
        }
        return productoRepository.filtrar(patron(texto), idCategoria, idMarca,
                patron(modelo), anio, precioMin, precioMax);
    }

    // "  Hilux " -> "%hilux%"; vacío -> null para que la consulta ignore ese filtro.
    // Se quitan % y _ para que el cliente no escriba comodines de SQL.
    private String patron(String valor) {
        if (valor == null) {
            return null;
        }
        String limpio = valor.replace("%", "").replace("_", "").trim().toLowerCase();
        return limpio.isEmpty() ? null : "%" + limpio + "%";
    }

    @Transactional(readOnly = true)
    public Optional<Producto> buscarActivo(Long id) {
        return productoRepository.findByIdAndActivoTrue(id);
    }
    
    @Transactional(readOnly = true)
    public List<Producto> listarTodos() {
        return productoRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Optional<Producto> buscarPorId(Long id) {
        return productoRepository.findById(id);
    }

    
@Transactional
public Producto guardar(Producto producto) {

    if (producto.getCodigo() == null
            || producto.getCodigo().isBlank()) {
        throw new IllegalArgumentException(
                "error.codigoObligatorio");
    }

    if (producto.getNombre() == null
            || producto.getNombre().isBlank()) {
        throw new IllegalArgumentException(
                "error.nombreObligatorio");
    }

    if (producto.getPrecio() == null
            || producto.getPrecio().compareTo(BigDecimal.ZERO) <= 0) {
        throw new IllegalArgumentException(
                "error.precioInvalido");
    }

    if (producto.getStock() < 0) {
        throw new IllegalArgumentException(
                "error.stockNegativo");
    }

    if (producto.getCategoria() == null
            || producto.getCategoria().getId() == null) {
        throw new IllegalArgumentException(
                "error.categoriaObligatoria");
    }

    if (producto.getMarca() == null
            || producto.getMarca().getId() == null) {
        throw new IllegalArgumentException(
                "error.marcaObligatoria");
    }

    // HU12: modelo opcional; los años son opcionales, pero si vienen los dos deben tener orden
    String modelo = producto.getModelo() == null ? "" : producto.getModelo().trim();
    if (modelo.length() > 60) {
        throw new IllegalArgumentException("error.modeloLargo");
    }
    producto.setModelo(modelo.isEmpty() ? null : modelo);
    if (!anioValido(producto.getAnioDesde()) || !anioValido(producto.getAnioHasta())) {
        throw new IllegalArgumentException("error.anioInvalido");
    }
    if (producto.getAnioDesde() != null && producto.getAnioHasta() != null
            && producto.getAnioDesde() > producto.getAnioHasta()) {
        throw new IllegalArgumentException("error.rangoAnios");
    }

    return productoRepository.save(producto);
}

    /**
     * HU20: guarda el repuesto desde administración y, si el stock cambió,
     * deja el movimiento en el historial (stock inicial al crear, ajuste al editar).
     * stockAnterior es 0 para un repuesto nuevo.
     */
    @Transactional
    public Producto guardarDesdeAdmin(Producto producto, int stockAnterior, String correo) {
        boolean nuevo = producto.getId() == null;
        Producto guardado = guardar(producto);
        if (guardado.getStock() != stockAnterior) {
            Usuario usuario = usuarioRepository.findByCorreo(correo);
            if (usuario == null) {
                throw new IllegalArgumentException("error.usuarioNoEncontrado");
            }
            movimientoService.registrarAutomatico(guardado, usuario,
                    nuevo ? "ENTRADA" : "AJUSTE",
                    // ENTRADA: unidades que entran; AJUSTE: existencia final (igual que en inventario)
                    guardado.getStock(),
                    stockAnterior, guardado.getStock(),
                    nuevo ? "Stock inicial" : "Edición del repuesto");
        }
        return guardado;
    }

    // Mismo rango que se usa para los vehículos del garaje y los encargos
    public static final int ANIO_MINIMO = 1950;

    public static int anioMaximo() {
        return Year.now().getValue() + 1;
    }

    private boolean anioValido(Integer anio) {
        return anio == null || (anio >= ANIO_MINIMO && anio <= anioMaximo());
    }

    @Transactional
    public void desactivar(Long id) {
        Producto producto = productoRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException(
                        "error.repuestoNoExiste"));

        producto.setActivo(false);
        productoRepository.save(producto);
    }

@Transactional
public void activar(Long id) {

    Producto producto = productoRepository.findById(id)
            .orElseThrow(() -> new IllegalArgumentException(
                    "error.repuestoNoExiste"));

    producto.setActivo(true);
    productoRepository.save(producto);
}

}
