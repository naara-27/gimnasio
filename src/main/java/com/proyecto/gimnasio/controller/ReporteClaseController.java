package com.proyecto.gimnasio.controller;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.proyecto.gimnasio.model.ReporteClaseResultado;
import com.proyecto.gimnasio.service.ReporteClaseService;

/**
 * Muestra en pantalla el Reporte 1 de clases por rango de fechas.
 * Solo accesible para {@code ADMIN} y {@code ENTRENADOR} a través de
 * {@code SecurityConfig} (ruta {@code /reportes/**}).
 */
@Controller
@RequestMapping("/reportes")
public class ReporteClaseController {

    private final ReporteClaseService reporteService;

    public ReporteClaseController(ReporteClaseService reporteService) {
        this.reporteService = reporteService;
    }

    /**
     * Muestra el formulario del reporte o la tabla de resultados.
     *
     * @param fechaInicial fecha inicial del filtro (opcional)
     * @param fechaFinal fecha final del filtro (opcional)
     * @param model datos de la vista
     * @return vista de reportes/clases
     */
    @GetMapping("/clases")
    public String verReporte(
            @RequestParam(name = "fechaInicial", required = false) String fechaInicialStr,
            @RequestParam(name = "fechaFinal", required = false) String fechaFinalStr,
            Model model) {

        model.addAttribute("fechaInicial", fechaInicialStr);
        model.addAttribute("fechaFinal", fechaFinalStr);

        // Sin parámetros: formulario vacío, sin filas
        if (fechaInicialStr == null || fechaFinalStr == null
                || fechaInicialStr.isBlank() || fechaFinalStr.isBlank()) {
            model.addAttribute("resumen", List.of());
            return "reportes/clases";
        }

        LocalDate fechaInicial;
        LocalDate fechaFinal;
        try {
            fechaInicial = LocalDate.parse(fechaInicialStr);
            fechaFinal = LocalDate.parse(fechaFinalStr);
        } catch (DateTimeParseException e) {
            model.addAttribute("error", "Las fechas no tienen un formato válido.");
            model.addAttribute("resumen", List.of());
            return "reportes/clases";
        }

        try {
            List<ReporteClaseResultado> resumen =
                    reporteService.generar(fechaInicial, fechaFinal);
            model.addAttribute("resumen", resumen);
        } catch (IllegalArgumentException e) {
            model.addAttribute("error", e.getMessage());
            model.addAttribute("resumen", List.of());
        }

        return "reportes/clases";
    }
}
