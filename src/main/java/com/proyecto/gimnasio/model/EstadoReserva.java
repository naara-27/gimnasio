package com.proyecto.gimnasio.model;

/**
 * Estados posibles de una reservación.
 *
 * Una reservación activa ocupa cupo. Una reservación cancelada libera el cupo
 * pero se conserva en el historial.
 */
public enum EstadoReserva {
    ACTIVA,
    CANCELADA
}
