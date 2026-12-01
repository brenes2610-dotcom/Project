/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.proyecto.service;
import com.mycompany.proyecto.domain.Categoria;
import com.mycompany.proyecto.repository.CategoriaRepository;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 *
 * @author brene
 */
@Service
public class CategoriaService {
    private final CategoriaRepository categoriaRepository;

    public CategoriaService(CategoriaRepository categoriaRepository) {
        this.categoriaRepository = categoriaRepository;
    }

    @Transactional(readOnly = true)
    public List<Categoria> listarActivas() {
        return categoriaRepository.findByActivaTrueOrderByNombreAsc();
    }

    // HU21: gestión de categorías desde administración
    @Transactional(readOnly = true)
    public List<Categoria> listarTodas() {
        return categoriaRepository.findAllByOrderByNombreAsc();
    }

    @Transactional(readOnly = true)
    public Optional<Categoria> buscarPorId(Long id) {
        return categoriaRepository.findById(id);
    }

    @Transactional
    public void guardar(Long id, String nombre) {
        if (nombre == null || nombre.isBlank() || nombre.trim().length() > 60) {
            throw new IllegalArgumentException("error.categoriaNombreObligatorio");
        }
        String limpio = nombre.trim();
        if (categoriaRepository.existsByNombreIgnoreCaseAndIdNot(limpio, id == null ? -1L : id)) {
            throw new IllegalArgumentException("error.categoriaDuplicada");
        }
        Categoria categoria = id == null ? new Categoria()
                : categoriaRepository.findById(id)
                        .orElseThrow(() -> new IllegalArgumentException("error.categoriaNoExiste"));
        categoria.setNombre(limpio);
        categoriaRepository.save(categoria);
    }

    // Una categoría no se borra: se desactiva y deja de salir en el catálogo y en el formulario de repuestos
    @Transactional
    public void cambiarActiva(Long id, boolean activa) {
        Categoria categoria = categoriaRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("error.categoriaNoExiste"));
        categoria.setActiva(activa);
        categoriaRepository.save(categoria);
    }
}
