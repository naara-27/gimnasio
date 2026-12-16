/*
* Universidad Central
* Curso: Programación de Lenguajes de Cuarta Generación
* Proyecto: Sistema de Reserva de Clases de Gimnasio
* Integrantes: Andrés Esteban Gómez Rojas (119140351), Asly Tatiana Rodriguez Murillo (208500681), Naara Taborda Herrera(118300188)
* Archivo: ReporteClaseResultado.java
* Descripción: Resultado del reporte de clases por rango de fechas.
* Fecha: 15/12/2026
*/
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
