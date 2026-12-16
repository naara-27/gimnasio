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

    @GetMapping("/reservas/activas")
    public String verReservasActivas(Authentication authentication, Model model) {
        Usuario cliente = obtenerCliente(authentication);
        model.addAttribute("reservas", monitoreoReservaService.obtenerReservasActivasCliente(cliente.getId()));
        model.addAttribute("cliente", cliente);
        return "reservas/activas";
    }

    @PreAuthorize("hasAnyRole('CLIENTE', 'ADMIN', 'ENTRENADOR')")
    @GetMapping("/reservas/historial")
    public String verHistorial(Authentication authentication, Model model) {
        Usuario cliente = obtenerCliente(authentication);
        model.addAttribute("reservas", monitoreoReservaService.obtenerHistorialCliente(cliente.getId()));
        model.addAttribute("cliente", cliente);
        return "reservas/historial";
    }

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

