package com.mycompany.proyecto.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * HU17 y HU18: solicitud de un repuesto que no está en el catálogo.
 * Estados: PENDIENTE -> RESPONDIDO (con precio y días) o NO_DISPONIBLE (con nota);
 * una vez respondido, el cliente lo pasa a ACEPTADO o RECHAZADO.
 */
@Data
@Entity
@Table(name = "encargo")
public class Encargo implements Serializable {
    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @ManyToOne
    @JoinColumn(name = "marca_id", nullable = false)
    private Marca marca;

    @Column(nullable = false, length = 60)
    private String modelo;

    @Column(nullable = false)
    private int anio;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String descripcion;

    @Column(nullable = false, length = 20)
    private String estado = "PENDIENTE";

    @Column(precision = 10, scale = 2)
    private BigDecimal precio;

    @Column(name = "dias_entrega")
    private Integer diasEntrega;

    @Column(length = 255)
    private String nota;

    @Column(nullable = false)
    private LocalDateTime fecha;

    @Column(name = "fecha_respuesta")
    private LocalDateTime fechaRespuesta;
}
