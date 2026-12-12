package com.proyecto.gimnasio.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.proyecto.gimnasio.model.TarifaMembresia;
import com.proyecto.gimnasio.model.TipoMembresia;

/**
 * Repositorio para la gestión de tarifas de membresías.
 */
public interface TarifaMembresiaRepository
        extends JpaRepository<TarifaMembresia, Long> {

    // Busca la tarifa correspondiente al tipo de membresía
    Optional<TarifaMembresia> findByTipo(TipoMembresia tipo);

    // Verifica si el tipo de membresía ya tiene una tarifa registrada
    boolean existsByTipo(TipoMembresia tipo);
}