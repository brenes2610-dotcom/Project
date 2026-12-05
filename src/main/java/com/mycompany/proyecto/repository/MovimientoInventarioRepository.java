/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Interface.java to edit this template
 */
package com.mycompany.proyecto.repository;

/**
 *
 * @author jurge
 */

import com.mycompany.proyecto.domain.MovimientoInventario;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MovimientoInventarioRepository
        extends JpaRepository<MovimientoInventario, Long> {

    List<MovimientoInventario> findAllByOrderByFechaDesc();

    // HU20: cada filtro en null se ignora. La referencia llega como patrón en minúscula ("%pedido #12%")
    @Query("SELECT m FROM MovimientoInventario m WHERE "
            + "(:productoId IS NULL OR m.producto.id = :productoId) "
            + "AND (:tipo IS NULL OR m.tipo = :tipo) "
            + "AND (:inicio IS NULL OR m.fecha >= :inicio) "
            + "AND (:fin IS NULL OR m.fecha <= :fin) "
            + "AND (:referencia IS NULL OR LOWER(m.referencia) LIKE :referencia) "
            + "ORDER BY m.fecha DESC, m.id DESC")
    List<MovimientoInventario> filtrar(@Param("productoId") Long productoId,
                                       @Param("tipo") String tipo,
                                       @Param("inicio") LocalDateTime inicio,
                                       @Param("fin") LocalDateTime fin,
                                       @Param("referencia") String referencia);
}
