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
import com.proyecto.gimnasio.service.TarifaMembresiaService;
import com.proyecto.gimnasio.service.UsuarioService;

/**
 * Controla el registro y la consulta de pagos de membresías.
 */
@Controller
@RequestMapping("/pagos")
public class PagoController {

    private final PagoService service;
    private final UsuarioService usuarioService;
    private final TarifaMembresiaService tarifaService;

    public PagoController(PagoService service,
            UsuarioService usuarioService,
            TarifaMembresiaService tarifaService) {

        this.service = service;
        this.usuarioService = usuarioService;
        this.tarifaService = tarifaService;
    }

    /**
     * Muestra el formulario de registro de pagos.
     * @param model datos de la vista
     * @return formulario de pagos
     */
    @GetMapping("/nuevo")
    public String nuevo(Model model) {

        Pago pago = new Pago();
        pago.setFechaPago(LocalDate.now());

        model.addAttribute("pago", pago);

        cargarFormulario(model);

        return "pagos/formulario";
    }

    /**
     * Registra un pago de membresía.
     * @param pago datos del pago
     * @param errores errores del formulario
     * @param model datos de la vista
     * @param flash mensajes de confirmación
     * @return formulario o redirección
     */
    @PostMapping("/guardar")
    public String guardar(
            @ModelAttribute("pago") Pago pago,
            BindingResult errores,
            Model model,
            RedirectAttributes flash) {

        if (errores.hasErrors()) {

            cargarFormulario(model);

            model.addAttribute("error",
                    "Revise los datos seleccionados");

            return "pagos/formulario";
        }

        try {

            // El servicio calcula el monto y las fechas automáticamente
            service.registrar(pago);

            flash.addFlashAttribute(
                    "mensaje",
                    "Pago registrado correctamente");

            return "redirect:/pagos/nuevo";

        } catch (IllegalArgumentException e) {

            cargarFormulario(model);
            model.addAttribute("error", e.getMessage());

            return "pagos/formulario";
        }
    }

    // Carga los datos necesarios para mostrar el formulario
    private void cargarFormulario(Model model) {

        model.addAttribute("clientes", service.listarClientes());
        model.addAttribute("tarifas", tarifaService.listar());
        model.addAttribute("fechaActual", LocalDate.now());
    }

    /**
     * Consulta el estado de membresía del cliente.
     * @param authentication usuario autenticado
     * @param model datos de la vista
     * @return vista del estado de membresía
     */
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

    /**
     * Consulta el historial de pagos del cliente.
     * @param authentication usuario autenticado
     * @param model datos de la vista
     * @return vista del historial de pagos
     */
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

    /**
     * Consulta los clientes morosos.
     * @param model datos de la vista
     * @return vista de clientes morosos
     */
    @GetMapping("/morosos")
    public String morosos(Model model) {

        model.addAttribute("clientes", service.listarMorosos());

        return "pagos/morosos";
    }
}