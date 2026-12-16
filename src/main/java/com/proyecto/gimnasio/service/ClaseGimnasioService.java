/*
* Universidad Central
* Curso: Programación de Lenguajes de Cuarta Generación
* Proyecto: Sistema de Reserva de Clases de Gimnasio
* Integrantes: Andrés Esteban Gómez Rojas (119140351), Asly Tatiana Rodriguez Murillo (208500681), Naara Taborda Herrera(118300188)
* Archivo: ClaseGimnasioService.java
* Descripción: Gestiona las clases y la cancelación de clase (R9).
* Fecha: 15/12/2026
*/
package com.proyecto.gimnasio.service;

import java.time.LocalTime;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.proyecto.gimnasio.exception.ReglaCancelacionException;
import com.proyecto.gimnasio.model.ClaseGimnasio;
import com.proyecto.gimnasio.repository.ClaseGimnasioRepository;

/**
 * Gestiona las clases del gimnasio y la cancelación de clase (R9): al cancelar
 * una clase, sus reservas activas pasan automáticamente a CANCELADA sin borrar
 * el registro.
 */
@Service
public class ClaseGimnasioService {

    private final ClaseGimnasioRepository repository;
    private final CancelacionReservaService cancelacionReservaService;

    public ClaseGimnasioService(
            ClaseGimnasioRepository repository,
            CancelacionReservaService cancelacionReservaService) {
        this.repository = repository;
        this.cancelacionReservaService = cancelacionReservaService;
    }

    /**
     * Lista todas las clases del gimnasio.
     * @return lista de clases
     */
    public List<ClaseGimnasio> listar() {
        return repository.findAll();
    }

    /**
     * Busca una clase por su identificador.
     * @param id identificador de la clase
     * @return clase encontrada
     * @throws RuntimeException si la clase no existe
     */
    public ClaseGimnasio buscarPorId(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new RuntimeException("No se encontró la clase"));
    }

    /**
     * Busca clases por nombre o tipo.
     * @param q texto de búsqueda (nombre o tipo)
     * @return lista de clases coincidentes, o todas si q está vacío
     */
    public List<ClaseGimnasio> buscar(String q) {
        if (q == null || q.isBlank()) {
            return repository.findAll();
        }

        return repository
                .findByNombreContainingIgnoreCaseOrTipoContainingIgnoreCase(q, q);
    }

    /**
     * Busca las clases asignadas a un entrenador, con búsqueda opcional por
     * nombre o tipo.
     * @param entrenadorId identificador del entrenador
     * @param q texto opcional de búsqueda
     * @return lista de clases del entrenador
     */
    public List<ClaseGimnasio> buscarPorEntrenador(Long entrenadorId, String q) {
        return repository.buscarPorEntrenador(entrenadorId, q);
    }

    /**
     * Guarda una clase validando que el entrenador no tenga horarios cruzados.
     * @param clase clase a guardar
     * @return clase guardada
     * @throws RuntimeException si los datos son inválidos o hay cruce de horario
     */
    @Transactional
    public ClaseGimnasio guardar(ClaseGimnasio clase) {

        validarHorario(clase);

        clase.calcularHoraFinalizacion();

        return repository.save(clase);
    }

    /**
     * Cancela una clase y sus reservas activas (R9). La clase se conserva en el
     * historial marcada como cancelada y ya no recibe nuevas matrículas.
     * @param id identificador de la clase
     * @return cantidad de reservas activas canceladas
     */
    @Transactional
    public int cancelarClase(Long id) {
        ClaseGimnasio clase = repository.findById(id)
                .orElseThrow(() -> new ReglaCancelacionException("No se encontró la clase"));

        // La clase se conserva para el historial, pero queda marcada como cancelada
        // y ya no puede recibir nuevas matrículas.
        clase.setCancelada(true);
        repository.save(clase);

        return cancelacionReservaService.cancelarReservasPorClase(id);
    }

    // Validar que el entrenador no tenga horarios cruzados
    private void validarHorario(ClaseGimnasio clase) {

        if (clase.getFecha() == null) {
            throw new RuntimeException("Debe indicar la fecha de la clase");
        }

        if (clase.getHoraInicio() == null) {
            throw new RuntimeException("Debe indicar la hora de inicio");
        }

        if (clase.getEntrenador() == null) {
            throw new RuntimeException("Debe seleccionar un entrenador");
        }

        LocalTime horaInicio = clase.getHoraInicio();
        LocalTime horaFinal = horaInicio.plusHours(1);

        // Evitar que una clase pase al día siguiente
        if (!horaFinal.isAfter(horaInicio)) {
            throw new RuntimeException(
                    "La clase no puede finalizar en el día siguiente");
        }

        Long idClase = clase.getId();

        long cruces = repository.contarCrucesHorario(
                clase.getEntrenador().getId(),
                clase.getFecha(),
                horaInicio,
                horaFinal,
                idClase
        );

        if (cruces > 0) {
            throw new RuntimeException(
                    "El entrenador ya tiene otra clase asignada en ese horario");
        }
    }

    /**
     * Elimina una clase.
     * @param id identificador de la clase
     */
    @Transactional
    public void eliminar(Long id) {
        ClaseGimnasio clase = buscarPorId(id);
        repository.delete(clase);
    }
}

