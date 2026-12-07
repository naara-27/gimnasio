package com.proyecto.gimnasio.service;

import java.time.LocalTime;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.proyecto.gimnasio.exception.ReglaCancelacionException;
import com.proyecto.gimnasio.model.ClaseGimnasio;
import com.proyecto.gimnasio.repository.ClaseGimnasioRepository;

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

    // Listar todas las clases
    public List<ClaseGimnasio> listar() {
        return repository.findAll();
    }

    // Buscar una clase por su identificador
    public ClaseGimnasio buscarPorId(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new RuntimeException("No se encontró la clase"));
    }

    // Buscar clases por nombre o tipo
    public List<ClaseGimnasio> buscar(String q) {
        if (q == null || q.isBlank()) {
            return repository.findAll();
        }

        return repository
                .findByNombreContainingIgnoreCaseOrTipoContainingIgnoreCase(q, q);
    }

    // Guardar una clase
    @Transactional
    public ClaseGimnasio guardar(ClaseGimnasio clase) {

        validarHorario(clase);

        clase.calcularHoraFinalizacion();

        return repository.save(clase);
    }

    // Cancelar una clase sin borrar su historial y cancelar reservas activas (R9)
    @Transactional
    public int cancelarClase(Long id) {
        ClaseGimnasio clase = repository.findById(id)
                .orElseThrow(() -> new ReglaCancelacionException("No se encontró la clase"));

        // Conserva la clase en la base de datos sin borrar su historial.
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

    // Eliminar una clase
    @Transactional
    public void eliminar(Long id) {
        ClaseGimnasio clase = buscarPorId(id);
        repository.delete(clase);
    }
}

