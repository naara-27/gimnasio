
/*
* Universidad Central
* Curso: Programación de Lenguajes de Cuarta Generación
* Proyecto: Sistema de Reserva de Clases de Gimnasio
* Integrantes: Andrés Esteban Gómez Rojas (119140351), Asly Tatiana Rodriguez Murillo (208500681), Naara Taborda Herrera (118300188)
* Archivo: UsuarioRepository.java
* Descripción: Acceso a datos de usuarios.
* Fecha: 15/12/2026
*/
package com.proyecto.gimnasio.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.proyecto.gimnasio.model.Usuario;

/**
 * Repositorio encargado del acceso a los datos de usuarios del sistema.
 * Permite realizar búsquedas por correo electrónico, cédula y nombre,
 * verificar registros existentes y consultar usuarios activos según su rol.
 */
public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    Optional<Usuario> findByEmail(String email);

    boolean existsByEmail(String email);

    boolean existsByCedula(String cedula);

    Optional<Usuario> findByCedula(String cedula);

    List<Usuario> findByNombreContainingIgnoreCaseOrCedulaContainingIgnoreCase(String nombre, String cedula);

    List<Usuario> findByRolAndActivoTrue(String rol);
}
