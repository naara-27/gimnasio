package com.proyecto.gimnasio.controller;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class LoginController {

    @GetMapping("/login")
    public String login() {
        return "login";
    }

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
