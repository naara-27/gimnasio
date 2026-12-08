package com.proyecto.gimnasio.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.proyecto.gimnasio.model.ClaseGimnasio;
import com.proyecto.gimnasio.model.EstadoReserva;
import com.proyecto.gimnasio.model.Reservacion;
import com.proyecto.gimnasio.repository.ClaseGimnasioRepository;
import com.proyecto.gimnasio.repository.ReservacionRepository;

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

    // Vista de reservas activas del cliente
    public List<Reservacion> obtenerReservasActivasCliente(Long clienteId) {
        return reservacionRepository.buscarActivasPorCliente(clienteId);
    }

    // Vista de historial del cliente
    public List<Reservacion> obtenerHistorialCliente(Long clienteId) {
        return reservacionRepository.buscarHistorialPorCliente(clienteId);
    }

    // Vista de monitoreo de reservas con filtros opcionales por clase y estado
    public List<Reservacion> monitorearReservas(Long claseId, String estado) {
        Long filtroClase = (claseId != null && claseId > 0) ? claseId : null;
        EstadoReserva filtroEstado = parsearEstado(estado);
        return reservacionRepository.buscarConFiltros(filtroClase, filtroEstado);
    }

    // Lista de clases para poblar el selector de filtro en la vista de monitoreo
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
