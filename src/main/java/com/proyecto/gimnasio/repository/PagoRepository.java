package com.proyecto.gimnasio.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.proyecto.gimnasio.model.Pago;

public interface PagoRepository extends JpaRepository<Pago, Long> {

    Optional<Pago> findFirstByClienteIdOrderByFechaPagoDescIdDesc(Long clienteId);

    List<Pago> findByClienteIdOrderByFechaPagoDesc(Long clienteId);
}