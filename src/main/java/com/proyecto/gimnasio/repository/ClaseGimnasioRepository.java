
/*
* Universidad Central
* Curso: Programación de Lenguajes de Cuarta Generación
* Proyecto: Sistema de Reserva de Clases de Gimnasio
* Integrantes: Andrés Esteban Gómez Rojas (119140351), Asly Tatiana Rodriguez Murillo (208500681), Naara Taborda Herrera (118300188)
* Archivo: ClaseGimnasioRepository.java
* Descripción: Acceso a datos de clases de gimnasio.
* Fecha: 15/12/2026
*/

package com.proyecto.gimnasio.repository;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.proyecto.gimnasio.model.ClaseGimnasio;

/**
 * Repositorio encargado del acceso a los datos de las clases del gimnasio.
 * Permite realizar búsquedas por nombre, tipo, entrenador y rango de fechas,
 * además de verificar cruces de horario.
 */
public interface ClaseGimnasioRepository extends JpaRepository<ClaseGimnasio, Long> {

    List<ClaseGimnasio> findByNombreContainingIgnoreCaseOrTipoContainingIgnoreCase(
            String nombre, String tipo);

    // Clases de un entrenador, con búsqueda opcional por nombre o tipo
    @Query("""
        SELECT c
        FROM ClaseGimnasio c
        WHERE c.entrenador.id = :entrenadorId
        AND (:q IS NULL OR :q = ''
             OR LOWER(c.nombre) LIKE LOWER(CONCAT('%', :q, '%'))
             OR LOWER(c.tipo) LIKE LOWER(CONCAT('%', :q, '%')))
        ORDER BY c.fecha ASC, c.horaInicio ASC
        """)
    List<ClaseGimnasio> buscarPorEntrenador(
            @Param("entrenadorId") Long entrenadorId,
            @Param("q") String q);

    // Detectar cruces de horario para evitar asignaciones simultáneas al entrenador
    @Query("""
        SELECT COUNT(c)
        FROM ClaseGimnasio c
        WHERE c.entrenador.id = :entrenadorId
        AND c.fecha = :fecha
        AND (:claseId IS NULL OR c.id <> :claseId)
        AND c.horaInicio < :horaFinal
        AND c.horaFinalizacion > :horaInicio
        """)
    long contarCrucesHorario(
            @Param("entrenadorId") Long entrenadorId,
            @Param("fecha") LocalDate fecha,
            @Param("horaInicio") LocalTime horaInicio,
            @Param("horaFinal") LocalTime horaFinal,
            @Param("claseId") Long claseId);

    // Clases en un rango de fechas (ambas inclusive), ordenadas por fecha y hora de inicio
    @Query("""
            SELECT c
            FROM ClaseGimnasio c
            WHERE c.fecha BETWEEN :fechaInicial AND :fechaFinal
            ORDER BY c.fecha ASC, c.horaInicio ASC
            """)
    List<ClaseGimnasio> buscarPorRangoFechas(
            @Param("fechaInicial") LocalDate fechaInicial,
            @Param("fechaFinal") LocalDate fechaFinal);
}
