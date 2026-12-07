package com.proyecto.gimnasio.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.proyecto.gimnasio.model.Reservacion;

@Repository
public interface ReservacionConsultaRepository extends JpaRepository<Reservacion, Long> {

    // Reservas activas de un cliente ordenadas por fecha y hora de la clase
    @Query("SELECT r FROM Reservacion r " +
           "WHERE r.cliente.id = :clienteId " +
           "AND r.estado IN ('CONFIRMADA', 'ACTIVA') " +
           "ORDER BY r.clase.fecha ASC, r.clase.horaInicio ASC")
    List<Reservacion> buscarActivasPorCliente(@Param("clienteId") Long clienteId);

    // Historial completo del cliente (confirmadas/activas, canceladas y clases ya realizadas)
    @Query("SELECT r FROM Reservacion r " +
           "WHERE r.cliente.id = :clienteId " +
           "ORDER BY r.clase.fecha DESC, r.clase.horaInicio DESC")
    List<Reservacion> buscarHistorialPorCliente(@Param("clienteId") Long clienteId);

    // Reservas activas de una clase para cuando el entrenador cancela la clase
    @Query("SELECT r FROM Reservacion r " +
           "WHERE r.clase.id = :claseId " +
           "AND r.estado IN ('CONFIRMADA', 'ACTIVA')")
    List<Reservacion> buscarActivasPorClase(@Param("claseId") Long claseId);

    // Cantidad de reservas activas en una clase 
    @Query("SELECT COUNT(r) FROM Reservacion r " +
           "WHERE r.clase.id = :claseId " +
           "AND r.estado IN ('CONFIRMADA', 'ACTIVA')")
    long contarActivasPorClase(@Param("claseId") Long claseId);

    // Monitoreo con filtros opcionales por clase y estado
    @Query("SELECT r FROM Reservacion r " +
           "WHERE (:claseId IS NULL OR r.clase.id = :claseId) " +
           "AND (:estado IS NULL OR :estado = '' OR r.estado = :estado) " +
           "ORDER BY r.clase.fecha DESC, r.clase.horaInicio DESC")
    List<Reservacion> buscarConFiltros(
            @Param("claseId") Long claseId,
            @Param("estado") String estado);
}