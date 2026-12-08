package com.proyecto.gimnasio.service;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.proyecto.gimnasio.exception.ReglaCancelacionException;
import com.proyecto.gimnasio.model.ClaseGimnasio;
import com.proyecto.gimnasio.model.EstadoReserva;
import com.proyecto.gimnasio.model.Reservacion;
import com.proyecto.gimnasio.repository.ReservacionRepository;

@Service
public class CancelacionReservaService {

    private static final long MINUTOS_LIMITE = 15L;

    private final ReservacionRepository reservacionRepository;

    public CancelacionReservaService(ReservacionRepository reservacionRepository) {
        this.reservacionRepository = reservacionRepository;
    }

    private boolean esEstadoCancelable(EstadoReserva estado) {
        return estado == EstadoReserva.ACTIVA;
    }

    // Cliente cancela su propia reserva
    @Transactional
    public void cancelarComoCliente(Long reservacionId, Long clienteId) {
        Reservacion reservacion = reservacionRepository.findById(reservacionId)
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

        // R7: el cliente puede cancelar hasta 15 minutos después del inicio de la clase.
        // Transcurridos esos 15 minutos, ya no se permite cancelar.
        LocalDateTime limiteCancelacion = inicioClase.plusMinutes(MINUTOS_LIMITE);
        LocalDateTime ahora = LocalDateTime.now();

        if (!ahora.isBefore(limiteCancelacion)) {
            throw new ReglaCancelacionException(
                    "El plazo para cancelar venció: solo puedes cancelar hasta 15 minutos después del inicio de la clase.");
        }

        reservacion.setEstado(EstadoReserva.CANCELADA);
        reservacionRepository.save(reservacion);
    }

    // Administrador cancela cualquier reserva
    @Transactional
    public void cancelarComoAdmin(Long reservacionId) {
        Reservacion reservacion = reservacionRepository.findById(reservacionId)
                .orElseThrow(() -> new ReglaCancelacionException("La reservación no existe."));

        if (!esEstadoCancelable(reservacion.getEstado())) {
            throw new ReglaCancelacionException(
                    "La reservación ya no está activa y no puede cancelarse nuevamente.");
        }

        reservacion.setEstado(EstadoReserva.CANCELADA);
        reservacionRepository.save(reservacion);
    }

    // Cancela todas las reservas activas de una clase sin eliminar su historial
    @Transactional
    public int cancelarReservasPorClase(Long claseId) {
        List<Reservacion> activas = reservacionRepository.buscarActivasPorClase(claseId);
        for (Reservacion r : activas) {
            r.setEstado(EstadoReserva.CANCELADA);
        }
        reservacionRepository.saveAll(activas);
        return activas.size();
    }
}
