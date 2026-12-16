/*
* Universidad Central
* Curso: Programación de Lenguajes de Cuarta Generación
* Proyecto: Sistema de Reserva de Clases de Gimnasio
* Integrantes: Andrés Esteban Gómez Rojas (119140351), Asly Tatiana Rodriguez Murillo (208500681), Naara Taborda Herrera(118300188)
* Archivo: TarifaMembresiaRepository.java
* Descripción: Acceso a datos de tarifas de membresías.
* Fecha: 15/12/2026
*/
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