package com.mycompany.proyecto.repository;

import com.mycompany.proyecto.domain.Vehiculo;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/** HU14: vehículos del garaje de cada cliente. */
public interface VehiculoRepository extends JpaRepository<Vehiculo, Long> {

    List<Vehiculo> findByUsuarioCorreoOrderByIdAsc(String correo);

    // Solo encuentra vehículos del cliente que inició sesión
    Optional<Vehiculo> findByIdAndUsuarioCorreo(Long id, String correo);

    long countByUsuarioCorreo(String correo);
}
