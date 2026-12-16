/*
* Universidad Central
* Curso: Programación de Lenguajes de Cuarta Generación
* Proyecto: Sistema de Reserva de Clases de Gimnasio
* Integrantes: Andrés Esteban Gómez Rojas (119140351), Asly Tatiana Rodriguez Murillo (208500681), Naara Taborda Herrera(118300188)
* Archivo: LoginController.java
* Descripción: Controla el inicio de sesión y la redirección según el rol del usuario.
* Fecha: 15/12/2026
*/
package com.proyecto.gimnasio.controller;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Controla el inicio de sesión y la redirección del usuario según su rol
 * después de autenticarse.
 */
@Controller
public class LoginController {

    /**
     * Muestra la página de inicio de sesión.
     * @return vista de login
     */
    @GetMapping("/login")
    public String login() {
        return "login";
    }

    /**
     * Redirige al usuario autenticado a su módulo según su rol.
     * @param authentication usuario autenticado
     * @return redirección al módulo correspondiente
     */
    @GetMapping("/")
    public String inicio(Authentication authentication) {

        if (authentication == null) {
            return "redirect:/login";
        }

        if (tieneRol(authentication, "ROLE_ADMIN")) {
            return "redirect:/usuarios";
        }

        if (tieneRol(authentication, "ROLE_ENTRENADOR")) {
            return "redirect:/clases";
        }

        return "redirect:/reservaciones/nueva";
    }

    private boolean tieneRol(Authentication authentication, String rol) {
        return authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals(rol));
    }
}
