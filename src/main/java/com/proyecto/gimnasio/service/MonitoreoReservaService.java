package com.proyecto.gimnasio.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.proyecto.gimnasio.model.ClaseGimnasio;
import com.proyecto.gimnasio.model.Reservacion;
import com.proyecto.gimnasio.repository.ClaseGimnasioRepository;
import com.proyecto.gimnasio.repository.ReservacionConsultaRepository;

@Service
@Transactional(readOnly = true)
public class MonitoreoReservaService {

    private final ReservacionConsultaRepository reservacionConsultaRepository;
    private final ClaseGimnasioRepository claseGimnasioRepository;

    public MonitoreoReservaService(
            ReservacionConsultaRepository reservacionConsultaRepository,
            ClaseGimnasioRepository claseGimnasioRepository) {
        this.reservacionConsultaRepository = reservacionConsultaRepository;
        this.claseGimnasioRepository = claseGimnasioRepository;
    }

    // Vista de reservas activas del cliente
    public List<Reservacion> obtenerReservasActivasCliente(Long clienteId) {
        return reservacionConsultaRepository.buscarActivasPorCliente(clienteId);
    }

    // Vista de historial del cliente 
    public List<Reservacion> obtenerHistorialCliente(Long clienteId) {
        return reservacionConsultaRepository.buscarHistorialPorCliente(clienteId);
    }

    // Vista de monitoreo de reservas con filtros opcionales por clase y estado
    public List<Reservacion> monitorearReservas(Long claseId, String estado) {
        Long filtroClase = (claseId != null && claseId > 0) ? claseId : null;
        String filtroEstado = (estado != null && !estado.isBlank() && !"TODOS".equalsIgnoreCase(estado))
                ? estado.trim().toUpperCase()
                : null;
        return reservacionConsultaRepository.buscarConFiltros(filtroClase, filtroEstado);
    }

    // Lista de clases para poblar el selector de filtro en la vista de monitoreo
    public List<ClaseGimnasio> listarClasesParaFiltro() {
        return claseGimnasioRepository.findAll();
    }
}