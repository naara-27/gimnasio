
/*
* Universidad Central
* Curso: Programación de Lenguajes de Cuarta Generación
* Proyecto: Sistema de Reserva de Clases de Gimnasio
* Integrantes: Andrés Esteban Gómez Rojas (119140351), Asly Tatiana Rodriguez Murillo (208500681), Naara Taborda Herrera (118300188)
* Archivo: ReglaCancelacionException.java
* Descripción: Excepción para reglas de negocio de cancelación de reservas.
* Fecha: 15/12/2026
*/
package com.proyecto.gimnasio.exception;

/**
 * Excepción utilizada cuando se incumple una regla de negocio
 * relacionada con la cancelación de reservaciones.
 */
public class ReglaCancelacionException extends RuntimeException {

    /**
     * Crea una excepción con el mensaje de la regla incumplida.
     * @param message mensaje descriptivo del error
     */
    public ReglaCancelacionException(String message) {
        super(message);
    }
}
