package com.proyecto.gimnasio.model;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/**
 * Resultado del reporte de clases por rango de fechas.
 *
 * Contiene los datos ya listos para mostrar en pantalla y exportar, de modo
 * que la vista y la exportación no accedan a entidades perezosas fuera de la
 * transacción del servicio. Los conteos se alinean a {@link EstadoReserva}:
 * matriculados son reservas {@code ACTIVA} y cancelaciones son reservas
 * {@code CANCELADA}.
 */
public record ReporteClaseResultado(
        Long claseId,
        String nombre,
        String tipo,
        String entrenador,
        LocalDate fecha,
        LocalTime horaInicio,
        Integer cupoMaximo,
        int cantidadMatriculados,
        int cantidadCancelaciones,
        List<Matriculado> matriculados
) {

    /**
     * Cliente matriculado en una clase (reserva {@code ACTIVA}).
     */
    public record Matriculado(String nombre, String cedula) {
    }
}
