package com.proyecto.gimnasio.service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.proyecto.gimnasio.exception.ReglaCancelacionException;
import com.proyecto.gimnasio.model.ClaseGimnasio;
import com.proyecto.gimnasio.model.Reservacion;
import com.proyecto.gimnasio.repository.ReservacionConsultaRepository;

@Service
public class CancelacionReservaService {

    private static final long MINUTOS_LIMITE = 15L;

    public static final String ESTADO_ACTIVA = "CONFIRMADA";
    public static final String ESTADO_CANCELADA_CLIENTE = "CANCELADA_CLIENTE";
    public static final String ESTADO_CANCELADA_ADMIN = "CANCELADA_ADMIN";
    public static final String ESTADO_CANCELADA_CLASE = "CANCELADA_POR_CLASE";

    private final ReservacionConsultaRepository reservacionConsultaRepository;

    public CancelacionReservaService(ReservacionConsultaRepository reservacionConsultaRepository) {
        this.reservacionConsultaRepository = reservacionConsultaRepository;
    }

    private boolean esEstadoCancelable(String estado) {
        return "CONFIRMADA".equalsIgnoreCase(estado) || "ACTIVA".equalsIgnoreCase(estado);
    }

    // Cliente cancela su propia reserva
    @Transactional
    public void cancelarComoCliente(Long reservacionId, Long clienteId) {
        Reservacion reservacion = reservacionConsultaRepository.findById(reservacionId)
                .orElseThrow(() -> new ReglaCancelacionException("La reservación no existe."));

        if (reservacion.getCliente() == null || !reservacion.getCliente().getId().equals(clienteId)) {
            throw new ReglaCancelacionException("Solo puedes cancelar tus propias reservaciones.");
        }

        if (!esEstadoCancelable(reservacion.getEstado())) {
            throw new ReglaCancelacionException(
                    "No se puede cancelar una reservación que ya fue cancelada o finalizada.");
        }

        ClaseGimnasio clase = reservacion.getClase();
        LocalDateTime inicioClase = LocalDateTime.of(clase.getFecha(), clase.getHoraInicio());
        LocalDateTime ahora = LocalDateTime.now();

        if (!ahora.isBefore(inicioClase)) {
            throw new ReglaCancelacionException(
                    "No puedes cancelar la reservación porque la clase ya comenzó.");
        }

        long minutosRestantes = Duration.between(ahora, inicioClase).toMinutes();
        if (minutosRestantes < MINUTOS_LIMITE) {
            throw new ReglaCancelacionException(
                    "La cancelación del cliente debe hacerse al menos 15 minutos antes del inicio de la clase.");
        }

        reservacion.setEstado(ESTADO_CANCELADA_CLIENTE);
        reservacionConsultaRepository.save(reservacion);
    }

    //Administrador cancela cualquier reserva 
    @Transactional
    public void cancelarComoAdmin(Long reservacionId) {
        Reservacion reservacion = reservacionConsultaRepository.findById(reservacionId)
                .orElseThrow(() -> new ReglaCancelacionException("La reservación no existe."));

        if (!esEstadoCancelable(reservacion.getEstado())) {
            throw new ReglaCancelacionException(
                    "La reservación ya no está activa y no puede cancelarse nuevamente.");
        }

        reservacion.setEstado(ESTADO_CANCELADA_ADMIN);
        reservacionConsultaRepository.save(reservacion);
    }

    // Cancela todas las reservas activas de una clase sin eliminar su historial
    @Transactional
    public int cancelarReservasPorClase(Long claseId) {
        List<Reservacion> activas = reservacionConsultaRepository.buscarActivasPorClase(claseId);
        for (Reservacion r : activas) {
            r.setEstado(ESTADO_CANCELADA_CLASE);
        }
        reservacionConsultaRepository.saveAll(activas);
        return activas.size();
    }
}