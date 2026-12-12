package com.proyecto.gimnasio.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.proyecto.gimnasio.model.Pago;
import com.proyecto.gimnasio.model.TipoMembresia;
import com.proyecto.gimnasio.model.Usuario;
import com.proyecto.gimnasio.repository.PagoRepository;
import com.proyecto.gimnasio.repository.UsuarioRepository;

/**
 * Gestiona los pagos y la vigencia de las membresías.
 */
@Service
public class PagoService {

    private final PagoRepository pagoRepository;
    private final UsuarioRepository clienteRepository;
    private final TarifaMembresiaService tarifaService;

    public PagoService(PagoRepository pagoRepository,
            UsuarioRepository clienteRepository,
            TarifaMembresiaService tarifaService) {

        this.pagoRepository = pagoRepository;
        this.clienteRepository = clienteRepository;
        this.tarifaService = tarifaService;
    }

    /**
     * Lista los clientes activos.
     * @return lista de clientes activos
     */
    public List<Usuario> listarClientes() {
        return clienteRepository.findByRolAndActivoTrue("CLIENTE");
    }

    /**
     * Registra un pago de membresía.
     * @param pago pago que se desea registrar
     * @return pago registrado
     * @throws IllegalArgumentException si los datos no son válidos
     */
    @Transactional
    public Pago registrar(Pago pago) {

        if (pago.getCliente() == null
                || pago.getCliente().getId() == null) {
            throw new IllegalArgumentException(
                    "Debe seleccionar un cliente");
        }

        Usuario cliente = clienteRepository
                .findById(pago.getCliente().getId())
                .orElseThrow(() -> new IllegalArgumentException(
                        "No se encontró el cliente"));

        if (!cliente.isActivo()
                || !"CLIENTE".equalsIgnoreCase(cliente.getRol())) {
            throw new IllegalArgumentException(
                    "Solo se pueden registrar pagos de clientes activos");
        }

        if (pago.getTipoMembresia() == null) {
            throw new IllegalArgumentException(
                    "Debe seleccionar un tipo de membresía");
        }

        // Evita que el cliente pierda días de una membresía vigente
        if (estaAlDia(cliente.getId())) {
            throw new IllegalArgumentException(
                    "El cliente ya cuenta con una membresía vigente");
        }

        // La fecha de pago siempre corresponde al día actual
        LocalDate fechaPago = LocalDate.now();

        // El monto se obtiene de la tarifa registrada en la BD
        BigDecimal monto = tarifaService.obtenerMonto(
                pago.getTipoMembresia());

        LocalDate fechaVencimiento = calcularVencimiento(
                fechaPago, pago.getTipoMembresia());

        pago.setId(null);
        pago.setCliente(cliente);
        pago.setFechaPago(fechaPago);
        pago.setMonto(monto);
        pago.setFechaVencimiento(fechaVencimiento);

        return pagoRepository.save(pago);
    }

    // Calcula el primer día en que la membresía deja de estar vigente
    private LocalDate calcularVencimiento(LocalDate fechaPago,
            TipoMembresia tipo) {

        switch (tipo) {

            case DIARIA:
                return fechaPago.plusDays(1);

            case MENSUAL:
                return fechaPago.plusMonths(1);

            case TRIMESTRAL:
                return fechaPago.plusMonths(3);

            case ANUAL:
                return fechaPago.plusYears(1);

            default:
                throw new IllegalArgumentException(
                        "Tipo de membresía no válido");
        }
    }

    /**
     * Consulta el último pago del cliente.
     * @param clienteId identificador del cliente
     * @return último pago registrado, si existe
     */
    public Optional<Pago> ultimoPago(Long clienteId) {
        return pagoRepository
                .findFirstByClienteIdOrderByFechaPagoDescIdDesc(clienteId);
    }

    /**
     * Consulta el historial de pagos del cliente.
     * @param clienteId identificador del cliente
     * @return historial de pagos
     */
    public List<Pago> listarPorCliente(Long clienteId) {
        return pagoRepository
                .findByClienteIdOrderByFechaPagoDesc(clienteId);
    }

    /**
     * Verifica si el cliente tiene una membresía vigente.
     * @param clienteId identificador del cliente
     * @return true si la membresía está vigente
     */
    public boolean estaAlDia(Long clienteId) {

        Optional<Pago> ultimoPago = ultimoPago(clienteId);

        if (ultimoPago.isEmpty()) {
            return false;
        }

        Pago pago = ultimoPago.get();

        // Conserva la vigencia original de los pagos anteriores
        if (pago.getTipoMembresia() == null) {
            return !pago.getFechaVencimiento()
                    .isBefore(LocalDate.now());
        }

        // Las nuevas membresías vencen al comenzar la fecha de vencimiento
        return LocalDate.now()
                .isBefore(pago.getFechaVencimiento());
    }

    /**
     * Consulta el estado de la membresía del cliente.
     * @param clienteId identificador del cliente
     * @return estado de la membresía
     */
    public String estadoPago(Long clienteId) {

        if (estaAlDia(clienteId)) {
            return "AL DÍA";
        }

        return "MOROSO";
    }

    /**
     * Lista los clientes activos con membresías vencidas o sin pagos.
     * @return lista de clientes morosos
     */
    public List<Usuario> listarMorosos() {

        List<Usuario> clientes = listarClientes();
        List<Usuario> morosos = new ArrayList<>();

        for (Usuario cliente : clientes) {

            if (!estaAlDia(cliente.getId())) {
                morosos.add(cliente);
            }
        }

        return morosos;
    }
}