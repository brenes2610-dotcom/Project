package com.mycompany.proyecto.repository;

import com.mycompany.proyecto.domain.Encargo;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface EncargoRepository extends JpaRepository<Encargo, Long> {

    List<Encargo> findByUsuarioCorreoOrderByFechaDesc(String correo);

    Optional<Encargo> findByIdAndUsuarioCorreo(Long id, String correo);

    // Para el administrador: primero los pendientes, después el resto, del más reciente al más antiguo
    @Query("SELECT e FROM Encargo e "
            + "ORDER BY CASE WHEN e.estado = 'PENDIENTE' THEN 0 ELSE 1 END, e.fecha DESC")
    List<Encargo> listarPendientesPrimero();
}
