/*
* Universidad Central
* Curso: Programación de Lenguajes de Cuarta Generación
* Proyecto: Sistema de Reserva de Clases de Gimnasio
* Integrantes: Andrés Esteban Gómez Rojas (119140351), Asly Tatiana Rodriguez Murillo (208500681), Naara Taborda Herrera(118300188)
* Archivo: EstadoReserva.java
* Descripción: Enumera los estados posibles de una reservación.
* Fecha: 15/12/2026
*/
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
