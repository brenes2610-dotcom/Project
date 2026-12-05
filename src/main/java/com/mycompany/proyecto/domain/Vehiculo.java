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
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

/**
 * HU14: vehículo que el cliente guarda en "Mi garaje" para encontrar rápido
 * los repuestos compatibles.
 */
@Data
@Entity
@Table(name = "vehiculo")
public class Vehiculo implements Serializable {
    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "usuario_id", nullable = false)
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private Usuario usuario;

    @ManyToOne
    @JoinColumn(name = "marca_id", nullable = false)
    private Marca marca;

    @Column(nullable = false, length = 60)
    private String modelo;

    @Column(nullable = false)
    private int anio;

    // Nombre opcional que le pone el cliente, por ejemplo "La Hilux del trabajo"
    @Column(length = 60)
    private String alias;
}
