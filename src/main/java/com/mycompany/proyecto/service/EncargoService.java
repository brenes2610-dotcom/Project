package com.mycompany.proyecto.service;

import com.mycompany.proyecto.domain.Encargo;
import com.mycompany.proyecto.domain.Marca;
import com.mycompany.proyecto.domain.Usuario;
import com.mycompany.proyecto.repository.EncargoRepository;
import com.mycompany.proyecto.repository.MarcaRepository;
import com.mycompany.proyecto.repository.UsuarioRepository;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.Year;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * HU17 (el cliente pide un repuesto por encargo y acepta o rechaza la cotización)
 * y HU18 (el administrador responde con precio y días, o lo marca como no disponible).
 */
@Service
public class EncargoService {

    private static final int ANIO_MINIMO = 1950;

    private final EncargoRepository encargoRepository;
    private final UsuarioRepository usuarioRepository;
    private final MarcaRepository marcaRepository;

    public EncargoService(EncargoRepository encargoRepository,
                          UsuarioRepository usuarioRepository,
                          MarcaRepository marcaRepository) {
        this.encargoRepository = encargoRepository;
        this.usuarioRepository = usuarioRepository;
        this.marcaRepository = marcaRepository;
    }

    @Transactional(readOnly = true)
    public List<Encargo> listarDeCliente(String correo) {
        return encargoRepository.findByUsuarioCorreoOrderByFechaDesc(correo);
    }

    @Transactional(readOnly = true)
    public List<Encargo> listarTodos() {
        return encargoRepository.listarPendientesPrimero();
    }

    @Transactional(readOnly = true)
    public Optional<Encargo> buscarPorId(Long id) {
        return encargoRepository.findById(id);
    }

    @Transactional
    public void solicitar(String correo, Long idMarca, String modelo, Integer anio, String descripcion) {
        if (idMarca == null) {
            throw new IllegalArgumentException("error.encargoMarca");
        }
        if (modelo == null || modelo.isBlank() || modelo.trim().length() > 60) {
            throw new IllegalArgumentException("error.encargoModelo");
        }
        if (anio == null || anio < ANIO_MINIMO || anio > Year.now().getValue() + 1) {
            throw new IllegalArgumentException("error.encargoAnio");
        }
        if (descripcion == null || descripcion.isBlank()) {
            throw new IllegalArgumentException("error.encargoDescripcion");
        }
        Usuario usuario = usuarioRepository.findByCorreo(correo);
        if (usuario == null) {
            throw new IllegalArgumentException("error.usuarioNoEncontrado");
        }
        Marca marca = marcaRepository.findById(idMarca)
                .orElseThrow(() -> new IllegalArgumentException("error.encargoMarca"));

        Encargo encargo = new Encargo();
        encargo.setUsuario(usuario);
        encargo.setMarca(marca);
        encargo.setModelo(modelo.trim());
        encargo.setAnio(anio);
        encargo.setDescripcion(descripcion.trim());
        encargo.setEstado("PENDIENTE");
        encargo.setFecha(LocalDateTime.now());
        encargoRepository.save(encargo);
    }

    @Transactional
    public void responder(Long id, BigDecimal precio, Integer diasEntrega) {
        Encargo encargo = buscarPendiente(id);
        if (precio == null || precio.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("error.precioInvalido");
        }
        if (diasEntrega == null || diasEntrega < 1) {
            throw new IllegalArgumentException("error.encargoDias");
        }
        encargo.setPrecio(precio);
        encargo.setDiasEntrega(diasEntrega);
        encargo.setEstado("RESPONDIDO");
        encargo.setFechaRespuesta(LocalDateTime.now());
        encargoRepository.save(encargo);
    }

    @Transactional
    public void marcarNoDisponible(Long id, String nota) {
        Encargo encargo = buscarPendiente(id);
        if (nota == null || nota.isBlank() || nota.trim().length() > 255) {
            throw new IllegalArgumentException("error.encargoNota");
        }
        encargo.setNota(nota.trim());
        encargo.setEstado("NO_DISPONIBLE");
        encargo.setFechaRespuesta(LocalDateTime.now());
        encargoRepository.save(encargo);
    }

    // Solo el dueño del encargo decide, y solo cuando ya tiene cotización
    @Transactional
    public void decidir(Long id, String correo, boolean acepta) {
        Encargo encargo = encargoRepository.findByIdAndUsuarioCorreo(id, correo)
                .orElseThrow(() -> new IllegalArgumentException("error.encargoNoExiste"));
        if (!"RESPONDIDO".equals(encargo.getEstado())) {
            throw new IllegalStateException("error.encargoSinRespuesta");
        }
        encargo.setEstado(acepta ? "ACEPTADO" : "RECHAZADO");
        encargoRepository.save(encargo);
    }

    private Encargo buscarPendiente(Long id) {
        Encargo encargo = encargoRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("error.encargoNoExiste"));
        if (!"PENDIENTE".equals(encargo.getEstado())) {
            throw new IllegalStateException("error.encargoYaRespondido");
        }
        return encargo;
    }
}
