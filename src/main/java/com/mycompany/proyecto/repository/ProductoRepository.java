/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Interface.java to edit this template
 */
package com.mycompany.proyecto.repository;

import com.mycompany.proyecto.domain.Producto;
import jakarta.persistence.LockModeType;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
/**
 *
 * @author brene
 */
public interface ProductoRepository extends JpaRepository<Producto, Long>{
    Optional<Producto> findByIdAndActivoTrue(Long id);

    // HU11: texto busca en nombre o código. HU12: modelo y año del vehículo.
    // texto y modelo llegan como patrón en minúscula ("%hilux%"); null = sin ese filtro.
    // Un repuesto sin modelo sirve para cualquier modelo de su marca: sale si se eligió esa marca.
    // Un repuesto sin año desde/hasta no tiene ese límite.
    @Query("SELECT p FROM Producto p WHERE p.activo = true "
            + "AND (:texto IS NULL OR LOWER(p.nombre) LIKE :texto OR LOWER(p.codigo) LIKE :texto) "
            + "AND (:idCategoria IS NULL OR p.categoria.id = :idCategoria) "
            + "AND (:idMarca IS NULL OR p.marca.id = :idMarca) "
            + "AND (:modelo IS NULL OR LOWER(p.modelo) LIKE :modelo "
            + "     OR (p.modelo IS NULL AND :idMarca IS NOT NULL)) "
            + "AND (:anio IS NULL OR ((p.anioDesde IS NULL OR p.anioDesde <= :anio) "
            + "     AND (p.anioHasta IS NULL OR p.anioHasta >= :anio))) "
            + "AND (:precioMin IS NULL OR p.precio >= :precioMin) "
            + "AND (:precioMax IS NULL OR p.precio <= :precioMax) "
            + "ORDER BY p.nombre ASC")
    List<Producto> filtrar(@Param("texto") String texto,
                           @Param("idCategoria") Long idCategoria,
                           @Param("idMarca") Long idMarca,
                           @Param("modelo") String modelo,
                           @Param("anio") Integer anio,
                           @Param("precioMin") BigDecimal precioMin,
                           @Param("precioMax") BigDecimal precioMax);

    // HU20: stock actual leído de la BD (no de la entidad en memoria), justo después de un UPDATE masivo
    @Query("SELECT p.stock FROM Producto p WHERE p.id = :id")
    int consultarStock(@Param("id") Long id);

    // Descuenta solo si alcanza el stock; la BD lo hace en un paso, así dos compras simultáneas no venden de más
    @Modifying
    @Query("UPDATE Producto p SET p.stock = p.stock - :cantidad "
            + "WHERE p.id = :id AND p.activo = true AND p.stock >= :cantidad")
    int descontarStock(@Param("id") Long id, @Param("cantidad") int cantidad);

    // Devuelve al inventario las unidades de un pedido cancelado
    @Modifying
    @Query("UPDATE Producto p SET p.stock = p.stock + :cantidad WHERE p.id = :id")
    int devolverStock(@Param("id") Long id, @Param("cantidad") int cantidad);

    // Bloquea la fila (SELECT ... FOR UPDATE) hasta que termine la transacción
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Producto> findParaActualizarById(Long id);
}
