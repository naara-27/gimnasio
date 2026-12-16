/*
* Universidad Central
* Curso: Programación de Lenguajes de Cuarta Generación
* Proyecto: Sistema de Reserva de Clases de Gimnasio
* Integrantes: Andrés Esteban Gómez Rojas (119140351), Asly Tatiana Rodriguez Murillo (208500681), Naara Taborda Herrera(118300188)
* Archivo: ReporteClaseService.java
* Descripción: Genera el Reporte 1 de clases por rango de fechas.
* Fecha: 15/12/2026
*/
package com.proyecto.gimnasio.service;

import java.time.LocalDate;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.proyecto.gimnasio.model.ReporteClaseResultado;
import com.proyecto.gimnasio.model.Usuario;
import com.proyecto.gimnasio.repository.ClaseGimnasioRepository;
import com.proyecto.gimnasio.repository.ReservacionRepository;

/**
 * Genera el Reporte 1 de clases por rango de fechas.
 *
 * La fecha inicial no puede ser posterior a la final porque el rango no tendría
 * sentido y no devolvería filas coherentes. Los matriculados son solo reservas
 * {@code ACTIVA} (ocupan cupo) y las cancelaciones son reservas
 * {@code CANCELADA}, todo alineado a {@link com.proyecto.gimnasio.model.EstadoReserva}.
 * El servicio devuelve datos ya listos para la vista y para la exportación, por
 * lo que la exportación no recalcula ni lanza una segunda consulta.
 */
@Service
@Transactional(readOnly = true)
public class ReporteClaseService {

    private final ClaseGimnasioRepository claseRepository;
    private final ReservacionRepository reservacionRepository;

    public ReporteClaseService(
            ClaseGimnasioRepository claseRepository,
            ReservacionRepository reservacionRepository) {
        this.claseRepository = claseRepository;
        this.reservacionRepository = reservacionRepository;
    }

    /**
     * Genera el reporte de clases para un rango de fechas válido.
     *
     * @param fechaInicial fecha inicial del rango, inclusive
     * @param fechaFinal fecha final del rango, inclusive
     * @return lista de clases del rango con conteos y matriculados, ordenada por
     *         fecha y hora de inicio. Incluye clases sin reservas.
     * @throws IllegalArgumentException si alguna fecha es nula o la inicial es
     *         posterior a la final
     */
    public List<ReporteClaseResultado> generar(LocalDate fechaInicial, LocalDate fechaFinal) {

        if (fechaInicial == null || fechaFinal == null) {
            throw new IllegalArgumentException(
                    "Debe indicar fecha inicial y fecha final.");
        }

        if (fechaInicial.isAfter(fechaFinal)) {
            throw new IllegalArgumentException(
                    "La fecha inicial no puede ser posterior a la fecha final.");
        }

        List<com.proyecto.gimnasio.model.ClaseGimnasio> clases =
                claseRepository.buscarPorRangoFechas(fechaInicial, fechaFinal);

        return clases.stream().map(clase -> {

            // Carga los clientes con reserva ACTIVA dentro de la transacción activa
            List<Usuario> matriculados =
                    reservacionRepository.buscarMatriculadosPorClase(clase.getId());

            int cancelaciones = (int) reservacionRepository.contarCanceladasPorClase(
                    clase.getId());

            List<ReporteClaseResultado.Matriculado> listaMatriculados =
                    matriculados.stream()
                            .map(u -> new ReporteClaseResultado.Matriculado(
                                    u.getNombre(), u.getCedula()))
                            .toList();

            return new ReporteClaseResultado(
                    clase.getId(),
                    clase.getNombre(),
                    clase.getTipo(),
                    clase.getEntrenador() != null ? clase.getEntrenador().getNombre()
                            : null,
                    clase.getFecha(),
                    clase.getHoraInicio(),
                    clase.getCupoMaximo(),
                    listaMatriculados.size(),
                    cancelaciones,
                    listaMatriculados);
        }).toList();
    }
}
