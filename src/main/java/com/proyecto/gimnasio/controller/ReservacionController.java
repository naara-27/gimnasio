
package com.proyecto.gimnasio.controller;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.proyecto.gimnasio.exception.ReglaCancelacionException;
import com.proyecto.gimnasio.model.ClaseGimnasio;
import com.proyecto.gimnasio.model.Usuario;
import com.proyecto.gimnasio.repository.ClaseGimnasioRepository;
import com.proyecto.gimnasio.repository.UsuarioRepository;
import com.proyecto.gimnasio.service.CancelacionReservaService;
import com.proyecto.gimnasio.service.PagoService;
import com.proyecto.gimnasio.service.ReservacionService;

@Controller
public class ReservacionController {

    private final ReservacionService service;
    private final CancelacionReservaService cancelacionReservaService;
    private final PagoService pagoService;
    private final UsuarioRepository clienteRepository;
    private final ClaseGimnasioRepository claseRepository;

    public ReservacionController(
            ReservacionService service,
            CancelacionReservaService cancelacionReservaService,
            PagoService pagoService,
            UsuarioRepository clienteRepository,
            ClaseGimnasioRepository claseRepository) {

        this.service = service;
        this.cancelacionReservaService = cancelacionReservaService;
        this.pagoService = pagoService;
        this.clienteRepository = clienteRepository;
        this.claseRepository = claseRepository;
    }

    // Lista todas las reservaciones (administrador)
    @GetMapping("/reservaciones")
    public String listar(Model model) {
        model.addAttribute("reservaciones", service.listar());
        return "reservaciones/lista";
    }

    // Lista únicamente las reservaciones del usuario autenticado
    @GetMapping("/reservaciones/mis-reservaciones")
    public String misReservaciones(
            Authentication authentication, Model model) {

        Usuario cliente = clienteRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new RuntimeException("No se encontró el cliente"));

        model.addAttribute(
                "reservaciones",
                service.listarPorCliente(cliente.getId()));

        return "reservaciones/lista";
    }

    // Muestra las clases disponibles para reservar
    @GetMapping("/reservaciones/nueva")
    public String nueva(Authentication authentication, Model model) {

        Usuario cliente = clienteRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new RuntimeException("No se encontró el cliente"));

        var todasLasClases = claseRepository.findAll();

        var clasesDisponibles = todasLasClases.stream()
                .filter(service::esVisibleEnOferta)
                .toList();

        // Clases finalizadas o canceladas: se muestran aparte para poder
        // demostrar C4 (intento de matrícula en clase finalizada) desde la UI.
        List<ClaseGimnasio> clasesNoDisponibles = todasLasClases.stream()
                .filter(clase -> !service.esVisibleEnOferta(clase))
                .toList();

        Map<Long, String> motivosNoDisponibles = new HashMap<>();
        for (var clase : clasesNoDisponibles) {
            motivosNoDisponibles.put(
                    clase.getId(),
                    clase.isCancelada() ? "Cancelada" : "Ya finalizó");
        }

        model.addAttribute("clases", clasesDisponibles);
        model.addAttribute("clasesNoDisponibles", clasesNoDisponibles);
        model.addAttribute("motivosNoDisponibles", motivosNoDisponibles);

        model.addAttribute(
                "cuposDisponibles",
                clasesDisponibles.stream().collect(
                        java.util.stream.Collectors.toMap(
                                clase -> clase.getId(),
                                clase -> service.contarDisponibles(clase))));

        model.addAttribute(
                "cuposOcupados",
                clasesDisponibles.stream().collect(
                        java.util.stream.Collectors.toMap(
                                clase -> clase.getId(),
                                clase -> service.contarOcupados(clase.getId()))));

        model.addAttribute("estadoPago", pagoService.estadoPago(cliente.getId()));

        return "reservaciones/nueva";
    }

    // Reserva una clase utilizando el cliente que inició sesión
    @PostMapping("/reservaciones/guardar")
    public String reservar(
            @RequestParam Long claseId,
            Authentication authentication,
            RedirectAttributes flash) {

        try {
            Usuario cliente = clienteRepository.findByEmail(authentication.getName())
                    .orElseThrow(() -> new RuntimeException("No se encontró el cliente"));

            service.reservar(cliente.getId(), claseId);

            flash.addFlashAttribute(
                    "ok",
                    "¡Tu cupo fue reservado correctamente!");

        } catch (RuntimeException e) {
            flash.addFlashAttribute("error", e.getMessage());
        }

        return "redirect:/reservaciones/mis-reservaciones";
    }

    // Cancela una reservación
    @PostMapping("/reservaciones/{id}/cancelar")
    public String cancelar(
            @PathVariable Long id,
            Authentication authentication,
            RedirectAttributes flash) {

        boolean esAdministrador = authentication.getAuthorities()
                .stream()
                .anyMatch(autoridad -> autoridad.getAuthority().equals("ROLE_ADMIN"));

        try {
            if (esAdministrador) {
                // R8: el administrador puede cancelar cualquier reserva sin límite de tiempo.
                cancelacionReservaService.cancelarComoAdmin(id);
            } else {
                // R7: el cliente solo cancela sus propias reservas hasta 15 minutos después del inicio.
                Usuario cliente = clienteRepository.findByEmail(authentication.getName())
                        .orElseThrow(() -> new ReglaCancelacionException(
                                "No se encontró el usuario autenticado."));

                cancelacionReservaService.cancelarComoCliente(id, cliente.getId());
            }

            flash.addFlashAttribute(
                    "ok",
                    "Reservación cancelada correctamente");

        } catch (RuntimeException e) {
            flash.addFlashAttribute("error", e.getMessage());
        }

        if (esAdministrador) {
            return "redirect:/reservaciones";
        }

        return "redirect:/reservaciones/mis-reservaciones";
    }

}
