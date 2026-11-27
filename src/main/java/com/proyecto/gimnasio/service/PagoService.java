package com.proyecto.gimnasio.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.proyecto.gimnasio.model.Pago;
import com.proyecto.gimnasio.model.Usuario;
import com.proyecto.gimnasio.repository.PagoRepository;
import com.proyecto.gimnasio.repository.UsuarioRepository;

@Service
public class PagoService {

    private final PagoRepository pagoRepository;
    private final UsuarioRepository clienteRepository;

    public PagoService(PagoRepository pagoRepository,
            UsuarioRepository clienteRepository) {

        this.pagoRepository = pagoRepository;
        this.clienteRepository = clienteRepository;
    }

    // Listar clientes activos
    public List<Usuario> listarClientes() {
        return clienteRepository.findByRolAndActivoTrue("CLIENTE");
    }

    // Registrar un pago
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

        if (pago.getMonto() == null
                || pago.getMonto().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException(
                    "El monto debe ser mayor a cero");
        }

        if (pago.getFechaPago() == null) {
            throw new IllegalArgumentException(
                    "La fecha de pago es requerida");
        }

        if (pago.getFechaVencimiento() == null) {
            throw new IllegalArgumentException(
                    "La fecha de vencimiento es requerida");
        }

        if (!pago.getFechaVencimiento().isAfter(pago.getFechaPago())) {
            throw new IllegalArgumentException(
                    "La fecha de vencimiento debe ser posterior a la fecha de pago");
        }

        pago.setId(null);
        pago.setCliente(cliente);

        return pagoRepository.save(pago);
    }

    // Consultar el último pago del cliente
    public Optional<Pago> ultimoPago(Long clienteId) {
        return pagoRepository
                .findFirstByClienteIdOrderByFechaPagoDescIdDesc(clienteId);
    }

    // Consultar el historial de pagos del cliente
    public List<Pago> listarPorCliente(Long clienteId) {
        return pagoRepository
                .findByClienteIdOrderByFechaPagoDesc(clienteId);
    }

    // Verificar si el cliente está al día
    public boolean estaAlDia(Long clienteId) {

        Optional<Pago> ultimoPago = ultimoPago(clienteId);

        if (ultimoPago.isEmpty()) {
            return false;
        }

        return !ultimoPago.get().getFechaVencimiento()
                .isBefore(LocalDate.now());
    }

    // Consultar el estado de pago del cliente
    public String estadoPago(Long clienteId) {

        if (estaAlDia(clienteId)) {
            return "AL DÍA";
        }

        return "MOROSO";
    }

    // Listar clientes morosos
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