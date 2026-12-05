package com.mycompany.proyecto.service;

import com.mycompany.proyecto.domain.Marca;
import com.mycompany.proyecto.domain.Usuario;
import com.mycompany.proyecto.domain.Vehiculo;
import com.mycompany.proyecto.repository.MarcaRepository;
import com.mycompany.proyecto.repository.UsuarioRepository;
import com.mycompany.proyecto.repository.VehiculoRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * HU14: "Mi garaje". El cliente guarda sus vehículos y desde cada uno abre el
 * catálogo filtrado por marca, modelo y año (filtros de HU12).
 */
@Service
public class VehiculoService {

    // Límite para que el garaje no se llene de registros de prueba
    public static final int MAXIMO_VEHICULOS = 10;

    private final VehiculoRepository vehiculoRepository;
    private final UsuarioRepository usuarioRepository;
    private final MarcaRepository marcaRepository;

    public VehiculoService(VehiculoRepository vehiculoRepository,
                           UsuarioRepository usuarioRepository,
                           MarcaRepository marcaRepository) {
        this.vehiculoRepository = vehiculoRepository;
        this.usuarioRepository = usuarioRepository;
        this.marcaRepository = marcaRepository;
    }

    @Transactional(readOnly = true)
    public List<Vehiculo> listarDeCliente(String correo) {
        return vehiculoRepository.findByUsuarioCorreoOrderByIdAsc(correo);
    }

    @Transactional
    public void agregar(String correo, Long idMarca, String modelo, Integer anio, String alias) {
        if (idMarca == null) {
            throw new IllegalArgumentException("error.encargoMarca");
        }
        if (modelo == null || modelo.isBlank() || modelo.trim().length() > 60) {
            throw new IllegalArgumentException("error.encargoModelo");
        }
        if (anio == null || anio < ProductoService.ANIO_MINIMO || anio > ProductoService.anioMaximo()) {
            throw new IllegalArgumentException("error.encargoAnio");
        }
        String aliasLimpio = alias == null ? "" : alias.trim();
        if (aliasLimpio.length() > 60) {
            throw new IllegalArgumentException("error.garajeAlias");
        }
        if (vehiculoRepository.countByUsuarioCorreo(correo) >= MAXIMO_VEHICULOS) {
            throw new IllegalStateException("error.garajeLleno");
        }
        Usuario usuario = usuarioRepository.findByCorreo(correo);
        if (usuario == null) {
            throw new IllegalArgumentException("error.usuarioNoEncontrado");
        }
        Marca marca = marcaRepository.findById(idMarca)
                .orElseThrow(() -> new IllegalArgumentException("error.encargoMarca"));

        Vehiculo vehiculo = new Vehiculo();
        vehiculo.setUsuario(usuario);
        vehiculo.setMarca(marca);
        vehiculo.setModelo(modelo.trim());
        vehiculo.setAnio(anio);
        vehiculo.setAlias(aliasLimpio.isEmpty() ? null : aliasLimpio);
        vehiculoRepository.save(vehiculo);
    }

    // Solo el dueño puede quitar su vehículo; con otro id no lo encuentra
    @Transactional
    public void eliminar(Long id, String correo) {
        Vehiculo vehiculo = vehiculoRepository.findByIdAndUsuarioCorreo(id, correo)
                .orElseThrow(() -> new IllegalArgumentException("error.vehiculoNoExiste"));
        vehiculoRepository.delete(vehiculo);
    }
}
