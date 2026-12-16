/*
* Universidad Central
* Curso: Programación de Lenguajes de Cuarta Generación
* Proyecto: Sistema de Reserva de Clases de Gimnasio
* Integrantes: Andrés Esteban Gómez Rojas (119140351), Asly Tatiana Rodriguez Murillo (208500681), Naara Taborda Herrera(118300188)
* Archivo: MonitoreoReservaService.java
* Descripción: Gestiona las vistas de reservas activas, historial y monitoreo.
* Fecha: 15/12/2026
*/
package com.proyecto.gimnasio.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.proyecto.gimnasio.model.ClaseGimnasio;
import com.proyecto.gimnasio.model.EstadoReserva;
import com.proyecto.gimnasio.model.Reservacion;
import com.proyecto.gimnasio.repository.ClaseGimnasioRepository;
import com.proyecto.gimnasio.repository.ReservacionRepository;

/**
 * Gestiona las vistas de reservas activas del cliente, el historial propio del
 * cliente y el monitoreo de reservas con filtros (para ADMIN y ENTRENADOR).
 */
@Service
@Transactional(readOnly = true)
public class MonitoreoReservaService {

    private final ReservacionRepository reservacionRepository;
    private final ClaseGimnasioRepository claseGimnasioRepository;

    public MonitoreoReservaService(
            ReservacionRepository reservacionRepository,
            ClaseGimnasioRepository claseGimnasioRepository) {
        this.reservacionRepository = reservacionRepository;
        this.claseGimnasioRepository = claseGimnasioRepository;
    }

    /**
     * Obtiene las reservas activas de un cliente.
     * @param clienteId identificador del cliente
     * @return lista de reservas activas del cliente
     */
    public List<Reservacion> obtenerReservasActivasCliente(Long clienteId) {
        return reservacionRepository.buscarActivasPorCliente(clienteId);
    }

    /**
     * Obtiene el historial completo (activas y canceladas) de un cliente.
     * @param clienteId identificador del cliente
     * @return lista de reservas del cliente
     */
    public List<Reservacion> obtenerHistorialCliente(Long clienteId) {
        return reservacionRepository.buscarHistorialPorCliente(clienteId);
    }

    /**
     * Obtiene reservas con filtros opcionales por clase y estado para el
     * monitoreo del gimnasio.
     * @param claseId identificador opcional de la clase
     * @param estado estado opcional de la reservación
     * @return lista de reservas filtradas
     */
    public List<Reservacion> monitorearReservas(Long claseId, String estado) {
        Long filtroClase = (claseId != null && claseId > 0) ? claseId : null;
        EstadoReserva filtroEstado = parsearEstado(estado);
        return reservacionRepository.buscarConFiltros(filtroClase, filtroEstado);
    }

    /**
     * Lista todas las clases para poblar el selector de filtro en la vista de
     * monitoreo.
     * @return lista de clases
     */
    public List<ClaseGimnasio> listarClasesParaFiltro() {
        return claseGimnasioRepository.findAll();
    }

    private EstadoReserva parsearEstado(String estado) {
        if (estado == null || estado.isBlank() || "TODOS".equalsIgnoreCase(estado)) {
            return null;
        }

        try {
            return EstadoReserva.valueOf(estado.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }
}
