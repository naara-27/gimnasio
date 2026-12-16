/*
* Universidad Central
* Curso: Programación de Lenguajes de Cuarta Generación
* Proyecto: Sistema de Reserva de Clases de Gimnasio
* Integrantes: Andrés Esteban Gómez Rojas (119140351), Asly Tatiana Rodriguez Murillo (208500681), Naara Taborda Herrera(118300188)
* Archivo: MonitoreoReservaController.java
* Descripción: Controla el monitoreo de reservas y el historial propio del cliente.
* Fecha: 15/12/2026
*/
package com.proyecto.gimnasio.controller;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.proyecto.gimnasio.exception.ReglaCancelacionException;
import com.proyecto.gimnasio.model.Usuario;
import com.proyecto.gimnasio.repository.UsuarioRepository;
import com.proyecto.gimnasio.service.MonitoreoReservaService;

/**
 * Controla el monitoreo de reservas (para ADMIN y ENTRENADOR) y el historial
 * propio de reservas del cliente (CLIENTE, ADMIN y ENTRENADOR).
 */
@Controller
public class MonitoreoReservaController {

    private final MonitoreoReservaService monitoreoReservaService;
    private final UsuarioRepository usuarioRepository;

    public MonitoreoReservaController(
            MonitoreoReservaService monitoreoReservaService,
            UsuarioRepository usuarioRepository) {
        this.monitoreoReservaService = monitoreoReservaService;
        this.usuarioRepository = usuarioRepository;
    }

    /**
     * Muestra las reservas activas del usuario autenticado.
     * @param authentication usuario autenticado
     * @param model datos de la vista
     * @return vista de reservas activas
     */
    @GetMapping("/reservas/activas")
    public String verReservasActivas(Authentication authentication, Model model) {
        Usuario cliente = obtenerCliente(authentication);
        model.addAttribute("reservas", monitoreoReservaService.obtenerReservasActivasCliente(cliente.getId()));
        model.addAttribute("cliente", cliente);
        return "reservas/activas";
    }

    /**
     * Muestra el historial propio de reservas del usuario autenticado
     * (activas y canceladas).
     * @param authentication usuario autenticado
     * @param model datos de la vista
     * @return vista de historial de reservas
     */
    @PreAuthorize("hasAnyRole('CLIENTE', 'ADMIN', 'ENTRENADOR')")
    @GetMapping("/reservas/historial")
    public String verHistorial(Authentication authentication, Model model) {
        Usuario cliente = obtenerCliente(authentication);
        model.addAttribute("reservas", monitoreoReservaService.obtenerHistorialCliente(cliente.getId()));
        model.addAttribute("cliente", cliente);
        return "reservas/historial";
    }

    /**
     * Muestra el monitoreo de reservas filtrable por clase y estado
     * (solo ADMIN y ENTRENADOR).
     * @param claseId identificador opcional de la clase para filtrar
     * @param estado estado opcional de la reservación para filtrar
     * @param model datos de la vista
     * @return vista de monitoreo de reservas
     */
    @GetMapping("/monitoreo/reservas")
    public String verMonitoreo(
            @RequestParam(name = "claseId", required = false) Long claseId,
            @RequestParam(name = "estado", required = false) String estado,
            Model model) {
        model.addAttribute("reservas", monitoreoReservaService.monitorearReservas(claseId, estado));
        model.addAttribute("clases", monitoreoReservaService.listarClasesParaFiltro());
        model.addAttribute("claseIdSeleccionada", claseId);
        model.addAttribute("estadoSeleccionado", estado);
        return "monitoreo/reservas";
    }

    private Usuario obtenerCliente(Authentication authentication) {
        if (authentication == null || authentication.getName() == null) {
            throw new ReglaCancelacionException("Debe iniciar sesión para continuar.");
        }
        return usuarioRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new ReglaCancelacionException("No se encontró el usuario autenticado."));
    }
}

