/*
* Universidad Central
* Curso: Programación de Lenguajes de Cuarta Generación
* Proyecto: Sistema de Reserva de Clases de Gimnasio
* Integrantes: Andrés Esteban Gómez Rojas (119140351), Asly Tatiana Rodriguez Murillo (208500681), Naara Taborda Herrera(118300188)
* Archivo: TarifaMembresiaService.java
* Descripción: Gestiona las tarifas de membresías.
* Fecha: 15/12/2026
*/
package com.proyecto.gimnasio.service;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.proyecto.gimnasio.model.TarifaMembresia;
import com.proyecto.gimnasio.model.TipoMembresia;
import com.proyecto.gimnasio.repository.TarifaMembresiaRepository;

/**
 * Gestiona las tarifas de las membresías del gimnasio.
 */
@Service
public class TarifaMembresiaService {

    private final TarifaMembresiaRepository repository;

    public TarifaMembresiaService(
            TarifaMembresiaRepository repository) {
        this.repository = repository;
    }

    /**
     * Consulta todas las tarifas registradas.
     *
     * @return lista de tarifas de membresías
     */
    public List<TarifaMembresia> listar() {
        return repository.findAll();
    }

    /**
     * Busca la tarifa de un tipo de membresía.
     *
     * @param tipo tipo de membresía
     * @return tarifa correspondiente
     * @throws IllegalArgumentException si la tarifa no existe
     */
    public TarifaMembresia buscarPorTipo(TipoMembresia tipo) {
        return repository.findByTipo(tipo)
                .orElseThrow(() -> new IllegalArgumentException(
                        "No existe una tarifa para esta membresía"));
    }

    /**
     * Obtiene el monto actual de una membresía.
     *
     * @param tipo tipo de membresía
     * @return monto de la membresía
     * @throws IllegalArgumentException si la tarifa no existe
     */
    public BigDecimal obtenerMonto(TipoMembresia tipo) {
        return buscarPorTipo(tipo).getMonto();
    }

    /**
     * Actualiza el monto de una tarifa existente.
     *
     * @param id identificador de la tarifa
     * @param monto nuevo monto de la tarifa
     * @return tarifa actualizada
     * @throws IllegalArgumentException si la tarifa no existe
     *         o el monto no es válido
     */
    @Transactional
    public TarifaMembresia actualizar(Long id, BigDecimal monto) {

        // Se valida el monto para evitar tarifas gratuitas o negativas
        if (monto == null || monto.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException(
                    "El monto debe ser mayor a cero");
        }

        // Se valida el límite permitido por la base de datos
        if (monto.compareTo(new BigDecimal("99999999.99")) > 0) {
            throw new IllegalArgumentException(
                    "El monto supera el máximo permitido");
        }

        // Se evita guardar montos con más de dos decimales
        if (monto.stripTrailingZeros().scale() > 2) {
            throw new IllegalArgumentException(
                    "El monto debe tener como máximo dos decimales");
        }

        TarifaMembresia tarifa = repository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException(
                        "La tarifa no existe"));

        // Se modifica únicamente el precio para conservar el tipo de membresía
        tarifa.setMonto(monto);

        return repository.save(tarifa);
    }
}