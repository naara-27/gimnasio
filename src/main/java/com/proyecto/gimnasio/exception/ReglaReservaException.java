/*
* Universidad Central
* Curso: Programación de Lenguajes de Cuarta Generación
* Proyecto: Sistema de Reserva de Clases de Gimnasio
* Integrantes: Andrés Esteban Gómez Rojas (119140351), Asly Tatiana Rodriguez Murillo (208500681), Naara Taborda Herrera(118300188)
* Archivo: ReglaReservaException.java
* Descripción: Excepción para reglas de negocio de matrícula de clases.
* Fecha: 15/12/2026
*/
package com.proyecto.gimnasio.exception;

/**
 * Excepción para reglas de negocio incumplidas durante la matrícula.
 */
public class ReglaReservaException extends RuntimeException {

    public ReglaReservaException(String message) {
        super(message);
    }
}
