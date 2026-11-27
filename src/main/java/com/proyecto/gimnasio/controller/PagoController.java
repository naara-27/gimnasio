package com.proyecto.gimnasio.controller;

import java.time.LocalDate;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.proyecto.gimnasio.model.Pago;
import com.proyecto.gimnasio.model.Usuario;
import com.proyecto.gimnasio.service.PagoService;
import com.proyecto.gimnasio.service.UsuarioService;

import jakarta.validation.Valid;

@Controller
@RequestMapping("/pagos")
public class PagoController {

    private final PagoService service;
    private final UsuarioService usuarioService;

    public PagoController(PagoService service,
            UsuarioService usuarioService) {

        this.service = service;
        this.usuarioService = usuarioService;
    }

    // Mostrar formulario de registro de pagos
    @GetMapping("/nuevo")
    public String nuevo(Model model) {

        Pago pago = new Pago();
        pago.setFechaPago(LocalDate.now());

        model.addAttribute("pago", pago);
        model.addAttribute("clientes", service.listarClientes());

        return "pagos/formulario";
    }

    // Registrar un pago
    @PostMapping("/guardar")
    public String guardar(
            @Valid @ModelAttribute("pago") Pago pago,
            BindingResult errores,
            Model model,
            RedirectAttributes flash) {

        if (errores.hasErrors()) {
            model.addAttribute("clientes", service.listarClientes());
            return "pagos/formulario";
        }

        try {
            service.registrar(pago);

            flash.addFlashAttribute(
                    "mensaje",
                    "Pago registrado correctamente");

            return "redirect:/pagos/nuevo";

        } catch (IllegalArgumentException e) {

            model.addAttribute("clientes", service.listarClientes());
            model.addAttribute("error", e.getMessage());

            return "pagos/formulario";
        }
    }

    // Consultar el estado de pago del cliente autenticado
    @GetMapping("/estado")
    public String estado(
            Authentication authentication,
            Model model) {

        Usuario cliente = usuarioService
                .buscarPorEmail(authentication.getName());

        model.addAttribute("cliente", cliente);

        model.addAttribute(
                "estado",
                service.estadoPago(cliente.getId()));

        model.addAttribute(
                "ultimoPago",
                service.ultimoPago(cliente.getId()).orElse(null));

        return "pagos/estado";
    }

    // Consultar el historial de pagos del cliente autenticado
    @GetMapping("/historial")
    public String historial(
            Authentication authentication,
            Model model) {

        Usuario cliente = usuarioService
                .buscarPorEmail(authentication.getName());

        model.addAttribute("cliente", cliente);

        model.addAttribute(
                "pagos",
                service.listarPorCliente(cliente.getId()));

        return "pagos/historial";
    }

    // Consultar el listado de clientes morosos
    @GetMapping("/morosos")
    public String morosos(Model model) {

        model.addAttribute("clientes", service.listarMorosos());

        return "pagos/morosos";
    }
}