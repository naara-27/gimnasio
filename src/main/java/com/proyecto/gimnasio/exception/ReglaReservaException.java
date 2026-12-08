package com.proyecto.gimnasio.exception;

/**
 * Excepción para reglas de negocio incumplidas durante la matrícula.
 */
public class ReglaReservaException extends RuntimeException {

    public ReglaReservaException(String message) {
        super(message);
    }
}
