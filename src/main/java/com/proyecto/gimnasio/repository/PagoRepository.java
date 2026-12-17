
/*
* Universidad Central
* Curso: Programación de Lenguajes de Cuarta Generación
* Proyecto: Sistema de Reserva de Clases de Gimnasio
* Integrantes: Andrés Esteban Gómez Rojas (119140351), Asly Tatiana Rodriguez Murillo (208500681), Naara Taborda Herrera (118300188)
* Archivo: PagoRepository.java
* Descripción: Acceso a datos de pagos.
* Fecha: 15/12/2026
*/
package com.proyecto.gimnasio.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.proyecto.gimnasio.model.Pago;

/**
 * Repositorio encargado del acceso a los datos de pagos del gimnasio.
 * Permite consultar el último pago de un cliente y su historial de pagos.
 */
public interface PagoRepository extends JpaRepository<Pago, Long> {

    Optional<Pago> findFirstByClienteIdOrderByFechaPagoDescIdDesc(Long clienteId);

    List<Pago> findByClienteIdOrderByFechaPagoDesc(Long clienteId);
}
