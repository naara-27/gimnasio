
/*
* Universidad Central
* Curso: Programación de Lenguajes de Cuarta Generación
* Proyecto: Sistema de Reserva de Clases de Gimnasio
* Integrantes: Andrés Esteban Gómez Rojas (119140351), Asly Tatiana Rodriguez Murillo (208500681), Naara Taborda Herrera (118300188)
* Archivo: Reservacion.java
* Descripción: Entidad que representa una reservación de una clase por un cliente.
* Fecha: 15/12/2026
*/

package com.proyecto.gimnasio.model;

import java.time.LocalDateTime;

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
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotNull;

/**
 * Entidad que representa la reservación de una clase por parte de un
 * cliente, incluyendo su estado, fecha de registro y clase asociada.
 */
@Entity
@Table(name = "reservaciones")
public class Reservacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull(message = "Debe seleccionar un cliente")
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cliente_id", nullable = false)
    private Usuario cliente;

    @NotNull(message = "Debe seleccionar una clase")
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "clase_id", nullable = false)
    private ClaseGimnasio clase;

    @Column(name = "nombre_clase", nullable = false)
    private String nombreClase;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EstadoReserva estado = EstadoReserva.ACTIVA;

    @Column(name = "fecha_reservacion", nullable = false)
    private LocalDateTime fechaReservacion;

    public Reservacion() {
    }

    // Asignar la fecha de registro y normalizar el nombre de la clase antes de guardar.
    @PrePersist
    public void antesDeGuardar() {
        if (fechaReservacion == null) {
            fechaReservacion = LocalDateTime.now();
        }

        if (clase != null) {
            nombreClase = clase.getNombre().trim().toLowerCase();
        }
    }

    public Long getId() {
        return id;
    }

    public Usuario getCliente() {
        return cliente;
    }

    public void setCliente(Usuario cliente) {
        this.cliente = cliente;
    }

    public ClaseGimnasio getClase() {
        return clase;
    }

    public void setClase(ClaseGimnasio clase) {
        this.clase = clase;
        if (clase != null && clase.getNombre() != null) {
            this.nombreClase = clase.getNombre().trim().toLowerCase();
        }
    }

    public String getNombreClase() {
        return nombreClase;
    }

    public EstadoReserva getEstado() {
        return estado;
    }

    public void setEstado(EstadoReserva estado) {
        this.estado = estado;
    }

    public LocalDateTime getFechaReservacion() {
        return fechaReservacion;
    }
}
