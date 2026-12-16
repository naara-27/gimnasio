/*
* Universidad Central
* Curso: Programación de Lenguajes de Cuarta Generación
* Proyecto: Sistema de Reserva de Clases de Gimnasio
* Integrantes: Andrés Esteban Gómez Rojas (119140351), Asly Tatiana Rodriguez Murillo (208500681), Naara Taborda Herrera(118300188)
* Archivo: UsuarioDetailsService.java
* Descripción: Carga los detalles de usuario para Spring Security.
* Fecha: 15/12/2026
*/
package com.proyecto.gimnasio.service;

import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import com.proyecto.gimnasio.model.Usuario;
import com.proyecto.gimnasio.repository.UsuarioRepository;

/**
 * Carga los detalles de usuario para Spring Security, autenticando por correo
 * y asignando los roles del usuario.
 */
@Service
public class UsuarioDetailsService implements UserDetailsService {

    private final UsuarioRepository repo;

    public UsuarioDetailsService(UsuarioRepository repo) {
        this.repo = repo;
    }

    /**
     * Carga los detalles de un usuario por su correo electrónico.
     * @param email correo del usuario
     * @return detalles del usuario para Spring Security
     * @throws UsernameNotFoundException si el usuario no existe
     */
    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {

        Usuario c = repo.findByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException("El usuario no existe: " + email));

        return User.withUsername(c.getEmail())
                .password(c.getPassword())
                .roles(c.getRol())
                .disabled(!c.isActivo())
                .build();
    }

}