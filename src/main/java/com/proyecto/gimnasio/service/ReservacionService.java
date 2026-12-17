
/*
* Universidad Central
* Curso: Programación de Lenguajes de Cuarta Generación
* Proyecto: Sistema de Reserva de Clases de Gimnasio
* Integrantes: Andrés Esteban Gómez Rojas (119140351), Asly Tatiana Rodriguez Murillo (208500681), Naara Taborda Herrera (118300188)
* Archivo: ReservacionService.java
* Descripción: Gestiona la matrícula aplicando las reglas R1 a R5.
* Fecha: 15/12/2026
*/
package com.proyecto.gimnasio.service;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.proyecto.gimnasio.exception.ReglaReservaException;
import com.proyecto.gimnasio.model.ClaseGimnasio;
import com.proyecto.gimnasio.model.EstadoReserva;
import com.proyecto.gimnasio.model.Reservacion;
import com.proyecto.gimnasio.model.Usuario;
import com.proyecto.gimnasio.repository.ClaseGimnasioRepository;
import com.proyecto.gimnasio.repository.ReservacionRepository;
import com.proyecto.gimnasio.repository.UsuarioRepository;

/**
 * Servicio encargado de gestionar las reservaciones del gimnasio,
 * aplicando las reglas de negocio R1 a R5 y verificando la
 * disponibilidad, vigencia de membresías y traslapes de horario.
 */
@Service
public class ReservacionService {

    private final ReservacionRepository reservacionRepository;
    private final UsuarioRepository clienteRepository;
    private final ClaseGimnasioRepository claseRepository;
    private final PagoService pagoService;

    /**
     * Inicializa el servicio con las dependencias necesarias.
     * @param reservacionRepository repositorio de reservaciones
     * @param clienteRepository repositorio de usuarios
     * @param claseRepository repositorio de clases
     * @param pagoService servicio de pagos y membresías
     */
    public ReservacionService(
            ReservacionRepository reservacionRepository,
            UsuarioRepository clienteRepository,
            ClaseGimnasioRepository claseRepository,
            PagoService pagoService) {

        this.reservacionRepository = reservacionRepository;
        this.clienteRepository = clienteRepository;
        this.claseRepository = claseRepository;
        this.pagoService = pagoService;
    }

    /**
     * Consulta todas las reservaciones registradas en el sistema.
     * @return lista de reservaciones
     */
    public List<Reservacion> listar() {
        return reservacionRepository.findAll();
    }

    /**
     * Consulta las reservaciones asociadas a un cliente.
     * @param clienteId identificador del cliente
     * @return lista de reservaciones del cliente
     */
    public List<Reservacion> listarPorCliente(Long clienteId) {
        return reservacionRepository.findByClienteId(clienteId);
    }

    /**
     * Registra una reservación aplicando las reglas de negocio R1 a R5:
     * membresía vigente, cupo disponible, clase no finalizada ni cancelada,
     * ausencia de traslapes de horario y ausencia de reservas duplicadas.
     * @param clienteId identificador del cliente
     * @param claseId identificador de la clase
     * @return reservación registrada
     * @throws ReglaReservaException si los datos no corresponden a un cliente
     * activo y una clase existente, o se incumple alguna regla de reservación
     */
    @Transactional
    public Reservacion reservar(Long clienteId, Long claseId) {

        Usuario cliente = clienteRepository.findById(clienteId)
                .orElseThrow(() -> new ReglaReservaException("No se encontró el cliente."));

        ClaseGimnasio clase = claseRepository.findById(claseId)
                .orElseThrow(() -> new ReglaReservaException("No se encontró la clase."));

        if (!cliente.isActivo()
                || !"CLIENTE".equalsIgnoreCase(cliente.getRol())) {
            throw new ReglaReservaException(
                    "Solo los clientes activos pueden matricularse en clases.");
        }

        // R3: la clase no debe estar cancelada ni haber finalizado.
        if (clase.isCancelada()) {
            throw new ReglaReservaException(
                    "No puedes matricularte en una clase que fue cancelada.");
        }

        if (estaFinalizada(clase)) {
            throw new ReglaReservaException(
                    "No puedes matricularte en una clase que ya finalizó.");
        }

        // R1: el cliente debe estar al día con sus pagos.
        if (!pagoService.estaAlDia(clienteId)) {
            throw new ReglaReservaException(
                    "No puedes matricularte porque tu membresía está vencida o no tiene pagos registrados. "
                            + "Regulariza tu pago para poder reservar.");
        }

        // R5: no puede existir otra reserva activa en la misma clase.
        boolean yaReservo = reservacionRepository
                .existsByClienteIdAndClaseIdAndEstado(
                        clienteId,
                        claseId,
                        EstadoReserva.ACTIVA);

        if (yaReservo) {
            throw new ReglaReservaException(
                    "Ya tienes una reserva activa en esta clase.");
        }

        // R2: la clase debe tener cupo disponible.
        long ocupados = contarOcupados(claseId);
        Integer cupoMaximo = clase.getCupoMaximo();

        if (cupoMaximo == null || ocupados >= cupoMaximo) {
            throw new ReglaReservaException(
                    "No hay cupo disponible para esta clase.");
        }

        // R4: el cliente no puede tener otra reserva activa con horario traslapado.
        long traslapadas = reservacionRepository.contarTraslapadas(
                clienteId,
                clase.getFecha(),
                clase.getHoraInicio(),
                horaFinalizacion(clase));

        if (traslapadas > 0) {
            throw new ReglaReservaException(
                    "Ya tienes otra reserva activa que se traslapa con el horario de esta clase.");
        }

        Reservacion reservacion = new Reservacion();
        reservacion.setCliente(cliente);
        reservacion.setClase(clase);
        reservacion.setEstado(EstadoReserva.ACTIVA);

        return reservacionRepository.save(reservacion);
    }

    /**
     * Calcula los espacios ocupados de una clase considerando
     * únicamente las reservaciones activas.
     * @param claseId identificador de la clase
     * @return cantidad de espacios ocupados
     */
    public long contarOcupados(Long claseId) {
        return reservacionRepository.contarActivasPorClase(claseId);
    }

    /**
     * Calcula los espacios disponibles de una clase a partir
     * de su cupo máximo y la cantidad de reservaciones activas.
     * @param clase clase del gimnasio
     * @return cantidad de espacios disponibles
     */
    public long contarDisponibles(ClaseGimnasio clase) {
        Integer cupoMaximo = clase.getCupoMaximo();
        if (cupoMaximo == null || clase.getId() == null) {
            return 0;
        }

        long ocupados = contarOcupados(clase.getId());
        return Math.max(0, cupoMaximo - ocupados);
    }

    /**
     * Verifica si una clase ya finalizó según su fecha y hora
     * de finalización, considerando el cruce de medianoche
     * cuando corresponde.
     * @param clase clase del gimnasio
     * @return true si la clase finalizó o no tiene fecha u hora de inicio;
     * false en caso contrario
     */
    public boolean estaFinalizada(ClaseGimnasio clase) {
        if (clase.getFecha() == null || clase.getHoraInicio() == null) {
            return true;
        }

        LocalDateTime fin = LocalDateTime.of(clase.getFecha(), horaFinalizacion(clase));

        // Corrección de cruce de medianoche: si la clase termina después de
        // medianoche (hora de finalización menor que la de inicio), la
        // finalización se sitúa al día siguiente.
        if (clase.getHoraFinalizacion() != null
                && clase.getHoraFinalizacion().isBefore(clase.getHoraInicio())) {
            fin = fin.plusDays(1);
        }

        return !LocalDateTime.now().isBefore(fin);
    }

    /**
     * Determina si una clase puede mostrarse en la oferta de matrícula,
     * incluyendo aquellas que no tienen cupos disponibles.
     * @param clase clase del gimnasio
     * @return true si la clase no está cancelada ni finalizada;
     * false en caso contrario
     */
    public boolean esVisibleEnOferta(ClaseGimnasio clase) {
        // Incluye clases llenas para mostrar el mensaje específico de R2
        // cuando el cliente intenta matricularse (caso C3).
        return !clase.isCancelada() && !estaFinalizada(clase);
    }

    /**
     * Verifica si una clase está disponible para matrícula según
     * su estado, horario y cupo disponible.
     * @param clase clase del gimnasio
     * @return true si la clase es visible y tiene cupos disponibles;
     * false en caso contrario
     */
    public boolean esReservable(ClaseGimnasio clase) {
        return esVisibleEnOferta(clase) && contarDisponibles(clase) > 0;
    }

    private LocalTime horaFinalizacion(ClaseGimnasio clase) {
        if (clase.getHoraFinalizacion() != null) {
            return clase.getHoraFinalizacion();
        }
        return clase.getHoraInicio().plusHours(1);
    }
}
