
/*
* Universidad Central
* Curso: Programación de Lenguajes de Cuarta Generación
* Proyecto: Sistema de Reserva de Clases de Gimnasio
* Integrantes: Andrés Esteban Gómez Rojas (119140351), Asly Tatiana Rodriguez Murillo (208500681), Naara Taborda Herrera (118300188)
* Archivo: ReservacionRepository.java
* Descripción: Acceso a datos de reservaciones.
* Fecha: 15/12/2026
*/
package com.proyecto.gimnasio.repository;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.proyecto.gimnasio.model.EstadoReserva;
import com.proyecto.gimnasio.model.Reservacion;
import com.proyecto.gimnasio.model.Usuario;

/**
 * Repositorio encargado del acceso a los datos de reservaciones.
 * Permite consultar reservas activas e históricas, verificar cupos,
 * duplicados y traslapes de horario, además de obtener información
 * para el monitoreo y la generación de reportes.
 */
public interface ReservacionRepository extends JpaRepository<Reservacion, Long> {

    // Reservaciones de un cliente (activas e históricas)
    List<Reservacion> findByClienteId(Long clienteId);

    // R5: verificar duplicado activo en la misma clase
    boolean existsByClienteIdAndClaseIdAndEstado(
            Long clienteId,
            Long claseId,
            EstadoReserva estado);

    // Verificar si el cliente ya tiene cualquier reserva (para el sembrado de demo)
    boolean existsByClienteIdAndClaseId(Long clienteId, Long claseId);

    // R2: cantidad de reservas activas de una clase
    @Query("""
            SELECT COUNT(r)
            FROM Reservacion r
            WHERE r.clase.id = :claseId
            AND r.estado = com.proyecto.gimnasio.model.EstadoReserva.ACTIVA
            """)
    long contarActivasPorClase(@Param("claseId") Long claseId);

    // R4: reservas activas del cliente que se traslapan con un horario
    @Query("""
            SELECT COUNT(r)
            FROM Reservacion r
            WHERE r.cliente.id = :clienteId
            AND r.estado = com.proyecto.gimnasio.model.EstadoReserva.ACTIVA
            AND r.clase.fecha = :fecha
            AND r.clase.horaInicio < :horaFin
            AND r.clase.horaFinalizacion > :horaInicio
            """)
    long contarTraslapadas(
            @Param("clienteId") Long clienteId,
            @Param("fecha") LocalDate fecha,
            @Param("horaInicio") LocalTime horaInicio,
            @Param("horaFin") LocalTime horaFin);

    // Reservas activas de un cliente ordenadas por fecha y hora de la clase
    @Query("""
            SELECT r
            FROM Reservacion r
            WHERE r.cliente.id = :clienteId
            AND r.estado = com.proyecto.gimnasio.model.EstadoReserva.ACTIVA
            ORDER BY r.clase.fecha ASC, r.clase.horaInicio ASC
            """)
    List<Reservacion> buscarActivasPorCliente(@Param("clienteId") Long clienteId);

    // Historial completo del cliente (activas y canceladas)
    @Query("""
            SELECT r
            FROM Reservacion r
            WHERE r.cliente.id = :clienteId
            ORDER BY r.clase.fecha DESC, r.clase.horaInicio DESC
            """)
    List<Reservacion> buscarHistorialPorCliente(@Param("clienteId") Long clienteId);

    // Reservas activas de una clase para cuando se cancela la clase (R9)
    @Query("""
            SELECT r
            FROM Reservacion r
            WHERE r.clase.id = :claseId
            AND r.estado = com.proyecto.gimnasio.model.EstadoReserva.ACTIVA
            """)
    List<Reservacion> buscarActivasPorClase(@Param("claseId") Long claseId);

    // Monitoreo con filtros opcionales por clase y estado
    @Query("""
            SELECT r
            FROM Reservacion r
            WHERE (:claseId IS NULL OR r.clase.id = :claseId)
            AND (:estado IS NULL OR r.estado = :estado)
            ORDER BY r.clase.fecha DESC, r.clase.horaInicio DESC
            """)
    List<Reservacion> buscarConFiltros(
            @Param("claseId") Long claseId,
            @Param("estado") EstadoReserva estado);

    // Historial general ordenado por fecha y hora descendente
    @Query("""
            SELECT r
            FROM Reservacion r
            ORDER BY r.clase.fecha DESC, r.clase.horaInicio DESC
            """)
    List<Reservacion> buscarTodasOrdenadas();

    // Cantidad de reservas canceladas de una clase (alineado a EstadoReserva.CANCELADA)
    @Query("""
            SELECT COUNT(r)
            FROM Reservacion r
            WHERE r.clase.id = :claseId
            AND r.estado = com.proyecto.gimnasio.model.EstadoReserva.CANCELADA
            """)
    long contarCanceladasPorClase(@Param("claseId") Long claseId);

    // Clientes con reserva activa en una clase (alineado a EstadoReserva.ACTIVA)
    @Query("""
            SELECT r.cliente
            FROM Reservacion r
            WHERE r.clase.id = :claseId
            AND r.estado = com.proyecto.gimnasio.model.EstadoReserva.ACTIVA
            ORDER BY r.cliente.nombre ASC
            """)
    List<Usuario> buscarMatriculadosPorClase(@Param("claseId") Long claseId);
}
