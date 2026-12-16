/*
* Universidad Central
* Curso: Programación de Lenguajes de Cuarta Generación
* Proyecto: Sistema de Reserva de Clases de Gimnasio
* Integrantes: Andrés Esteban Gómez Rojas (119140351), Asly Tatiana Rodriguez Murillo (208500681), Naara Taborda Herrera(118300188)
* Archivo: CancelacionReservaService.java
* Descripción: Gestiona la cancelación de reservas aplicando R7, R8 y R9.
* Fecha: 15/12/2026
*/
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

/**
 * Gestiona la cancelación de reservas aplicando R7 (cliente, hasta 15 minutos
 * después del inicio), R8 (administrador, sin límite de tiempo) y R9 (al
 * cancelar la clase, sus reservas activas pasan a CANCELADA).
 */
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

    /**
     * Cancela la reserva propia de un cliente.
     * @param reservacionId identificador de la reservación
     * @param clienteId identificador del cliente autenticado
     * @throws ReglaCancelacionException si la reservación no existe, no es propia,
     *         ya no está activa o venció el plazo de 15 minutos (R7)
     */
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

    /**
     * Cancela cualquier reserva (administrador), sin el límite de 15 minutos (R8).
     * @param reservacionId identificador de la reservación
     * @throws ReglaCancelacionException si la reservación no existe o ya no está activa
     */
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

    /**
     * Cancela todas las reservas activas de una clase al cancelar la clase (R9),
     * sin eliminar su historial.
     * @param claseId identificador de la clase
     * @return cantidad de reservas activas canceladas
     */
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
