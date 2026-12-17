
/*
* Universidad Central
* Curso: Programación de Lenguajes de Cuarta Generación
* Proyecto: Sistema de Reserva de Clases de Gimnasio
* Integrantes: Andrés Esteban Gómez Rojas (119140351), Asly Tatiana Rodriguez Murillo (208500681), Naara Taborda Herrera (118300188)
* Archivo: CancelacionReservaController.java
* Descripción: Controla la cancelación de reservas por cliente y administrador.
* Fecha: 15/12/2026
*/
package com.proyecto.gimnasio.controller;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.proyecto.gimnasio.exception.ReglaCancelacionException;
import com.proyecto.gimnasio.model.Usuario;
import com.proyecto.gimnasio.repository.UsuarioRepository;
import com.proyecto.gimnasio.service.CancelacionReservaService;

/**
 * Controlador encargado de gestionar la cancelación de reservaciones
 * por parte de clientes y administradores.
 */
@Controller
public class CancelacionReservaController {

    private final CancelacionReservaService cancelacionReservaService;
    private final UsuarioRepository usuarioRepository;

    /**
     * Inicializa el controlador con las dependencias necesarias.
     * @param cancelacionReservaService servicio de cancelación de reservas
     * @param usuarioRepository repositorio de usuarios
     */
    public CancelacionReservaController(
            CancelacionReservaService cancelacionReservaService,
            UsuarioRepository usuarioRepository) {
        this.cancelacionReservaService = cancelacionReservaService;
        this.usuarioRepository = usuarioRepository;
    }

    /**
     * Cancela una reservación del cliente autenticado, aplicando
     * las reglas de cancelación correspondientes en el servicio.
     * @param reservacionId identificador de la reservación
     * @param authentication usuario autenticado
     * @param flash mensajes de resultado
     * @return redirección a la vista de reservas activas
     */
    @PostMapping("/reservas/{id}/cancelar-cliente")
    public String cancelarComoCliente(
            @PathVariable("id") Long reservacionId,
            Authentication authentication,
            RedirectAttributes flash) {
        try {
            Usuario cliente = obtenerCliente(authentication);
            cancelacionReservaService.cancelarComoCliente(reservacionId, cliente.getId());
            flash.addFlashAttribute("ok", "Reservación cancelada correctamente.");
        } catch (ReglaCancelacionException e) {
            flash.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/reservas/activas";
    }

    /**
     * Cancela una reservación por parte del administrador,
     * sin la restricción de tiempo aplicada al cliente.
     * @param reservacionId identificador de la reservación
     * @param flash mensajes de resultado
     * @return redirección a la vista de monitoreo de reservas
     */
    @PostMapping("/admin/reservas/{id}/cancelar")
    public String cancelarComoAdmin(
            @PathVariable("id") Long reservacionId,
            RedirectAttributes flash) {
        try {
            cancelacionReservaService.cancelarComoAdmin(reservacionId);
            flash.addFlashAttribute("ok", "Reservación cancelada por administración.");
        } catch (ReglaCancelacionException e) {
            flash.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/monitoreo/reservas";
    }

    private Usuario obtenerCliente(Authentication authentication) {
        if (authentication == null || authentication.getName() == null) {
            throw new ReglaCancelacionException("Debe iniciar sesión para continuar.");
        }
        return usuarioRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new ReglaCancelacionException("No se encontró el usuario autenticado."));
    }
}
