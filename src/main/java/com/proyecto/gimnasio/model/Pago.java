/*
* Universidad Central
* Curso: Programación de Lenguajes de Cuarta Generación
* Proyecto: Sistema de Reserva de Clases de Gimnasio
* Integrantes: Andrés Esteban Gómez Rojas (119140351), Asly Tatiana Rodriguez Murillo (208500681), Naara Taborda Herrera(118300188)
* Archivo: Pago.java
* Descripción: Representa los pagos de membresías realizados por los clientes.
* Fecha: 15/12/2026
*/
package com.proyecto.gimnasio.model;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

/**
 * Representa los pagos de membresías realizados por los clientes.
 */
@Entity
@Table(name = "pagos")
public class Pago {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull(message = "Debe seleccionar un cliente")
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cliente_id", nullable = false)
    private Usuario cliente;

    // Permite conservar los pagos anteriores sin tipo de membresía
    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_membresia")
    private TipoMembresia tipoMembresia;

    @NotNull(message = "La fecha de pago es requerida")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    @Column(name = "fecha_pago", nullable = false)
    private LocalDate fechaPago;

    // Conserva el monto pagado aunque cambie la tarifa
    @NotNull(message = "El monto es requerido")
    @DecimalMin(value = "0.0", inclusive = false,
            message = "El monto debe ser mayor a cero")
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal monto;

    @NotNull(message = "La fecha de vencimiento es requerida")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    @Column(name = "fecha_vencimiento", nullable = false)
    private LocalDate fechaVencimiento;

    public Pago() {
    }

    public Pago(Usuario cliente, LocalDate fechaPago,
            BigDecimal monto, LocalDate fechaVencimiento) {
        this.cliente = cliente;
        this.fechaPago = fechaPago;
        this.monto = monto;
        this.fechaVencimiento = fechaVencimiento;
    }

    public Pago(Usuario cliente, TipoMembresia tipoMembresia,
            LocalDate fechaPago, BigDecimal monto,
            LocalDate fechaVencimiento) {
        this.cliente = cliente;
        this.tipoMembresia = tipoMembresia;
        this.fechaPago = fechaPago;
        this.monto = monto;
        this.fechaVencimiento = fechaVencimiento;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Usuario getCliente() {
        return cliente;
    }

    public void setCliente(Usuario cliente) {
        this.cliente = cliente;
    }

    public TipoMembresia getTipoMembresia() {
        return tipoMembresia;
    }

    public void setTipoMembresia(TipoMembresia tipoMembresia) {
        this.tipoMembresia = tipoMembresia;
    }

    public LocalDate getFechaPago() {
        return fechaPago;
    }

    public void setFechaPago(LocalDate fechaPago) {
        this.fechaPago = fechaPago;
    }

    public BigDecimal getMonto() {
        return monto;
    }

    public void setMonto(BigDecimal monto) {
        this.monto = monto;
    }

    public LocalDate getFechaVencimiento() {
        return fechaVencimiento;
    }

    public void setFechaVencimiento(LocalDate fechaVencimiento) {
        this.fechaVencimiento = fechaVencimiento;
    }
}