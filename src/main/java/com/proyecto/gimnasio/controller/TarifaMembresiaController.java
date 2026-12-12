package com.proyecto.gimnasio.controller;

import java.math.BigDecimal;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.proyecto.gimnasio.service.TarifaMembresiaService;

/**
 * Controla la consulta y actualización de tarifas de membresías.
 */
@Controller
@RequestMapping("/tarifas")
public class TarifaMembresiaController {

    private final TarifaMembresiaService service;

    public TarifaMembresiaController(
            TarifaMembresiaService service) {

        this.service = service;
    }

    /**
     * Muestra las tarifas de membresías.
     * @param model datos de la vista
     * @return formulario de tarifas
     */
    @GetMapping
    public String listar(Model model) {

        model.addAttribute("tarifas", service.listar());

        return "tarifas/formulario";
    }

    /**
     * Actualiza el monto de una membresía.
     * @param id identificador de la tarifa
     * @param monto nuevo precio
     * @param flash mensajes del resultado
     * @return redirección al formulario
     */
    @PostMapping("/actualizar")
    public String actualizar(
            @RequestParam("id") Long id,
            @RequestParam("monto") String monto,
            RedirectAttributes flash) {

        try {

            service.actualizar(id, new BigDecimal(monto));

            flash.addFlashAttribute(
                    "mensaje",
                    "Tarifa actualizada correctamente");

        } catch (NumberFormatException e) {

            flash.addFlashAttribute(
                    "error",
                    "Debe ingresar un monto válido");

        } catch (IllegalArgumentException e) {

            flash.addFlashAttribute("error", e.getMessage());
        }

        return "redirect:/tarifas";
    }
}