/*
* Universidad Central
* Curso: Programación de Lenguajes de Cuarta Generación
* Proyecto: Sistema de Reserva de Clases de Gimnasio
* Integrantes: Andrés Esteban Gómez Rojas (119140351), Asly Tatiana Rodriguez Murillo (208500681), Naara Taborda Herrera(118300188)
* Archivo: PagoService.java
* Descripción: Gestiona pagos, membresías, morosidad y reporte de morosos.
* Fecha: 15/12/2026
*/
package com.proyecto.gimnasio.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.proyecto.gimnasio.model.Pago;
import com.proyecto.gimnasio.model.TipoMembresia;
import com.proyecto.gimnasio.model.Usuario;
import com.proyecto.gimnasio.repository.PagoRepository;
import com.proyecto.gimnasio.repository.UsuarioRepository;

/**
 * Gestiona los pagos, la vigencia de las membresías
 * y el reporte de clientes morosos.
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

        return pagoVigente(ultimoPago.get(), LocalDate.now());
    }

    // Centraliza la validación de vigencia para pagos y reportes
    private boolean pagoVigente(Pago pago, LocalDate fecha) {

        // Conserva la vigencia original de los pagos anteriores
        if (pago.getTipoMembresia() == null) {
            return !pago.getFechaVencimiento().isBefore(fecha);
        }

        // Las nuevas membresías vencen al comenzar la fecha de vencimiento
        return fecha.isBefore(pago.getFechaVencimiento());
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

    /**
     * Genera la información del reporte de clientes morosos.
     * @param fechaReporte fecha de generación del reporte
     * @return lista con los datos de los clientes morosos
     */
    @Transactional(readOnly = true)
    public List<Map<String, Object>> generarReporteMorosos(
            LocalDate fechaReporte) {

        List<Map<String, Object>> reporte = new ArrayList<>();

        for (Usuario cliente : listarClientes()) {

            Optional<Pago> ultimo = ultimoPago(cliente.getId());

            // Excluye a los clientes que tienen una membresía vigente
            if (ultimo.isPresent()
                    && pagoVigente(ultimo.get(), fechaReporte)) {
                continue;
            }

            Map<String, Object> fila = new LinkedHashMap<>();

            fila.put("id", cliente.getId());
            fila.put("cedula", cliente.getCedula());
            fila.put("nombre", cliente.getNombre());
            fila.put("email", cliente.getEmail());
            fila.put("telefono", cliente.getTelefono());

            if (ultimo.isPresent()) {

                Pago pago = ultimo.get();

                fila.put("fechaVencimiento",
                        pago.getFechaVencimiento());

                fila.put("diasAtraso",
                        calcularDiasAtraso(pago, fechaReporte));

            } else {

                // Sin pagos no existe una fecha para calcular el atraso
                fila.put("fechaVencimiento", null);
                fila.put("diasAtraso", null);
            }

            reporte.add(fila);
        }

        return reporte;
    }

    // Calcula los días de atraso según la vigencia de cada pago
    private long calcularDiasAtraso(Pago pago, LocalDate fechaReporte) {

        long dias = ChronoUnit.DAYS.between(
                pago.getFechaVencimiento(), fechaReporte);

        // Las nuevas membresías están vencidas desde el primer día
        if (pago.getTipoMembresia() != null) {
            dias++;
        }

        return Math.max(0, dias);
    }
}