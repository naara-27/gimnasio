/*
* Universidad Central
* Curso: Programación de Lenguajes de Cuarta Generación
* Proyecto: Sistema de Reserva de Clases de Gimnasio
* Integrantes: Andrés Esteban Gómez Rojas (119140351), Asly Tatiana Rodriguez Murillo (208500681), Naara Taborda Herrera(118300188)
* Archivo: ReporteClaseController.java
* Descripción: Muestra en pantalla el reporte de clases por rango de fechas y sus exportaciones.
* Fecha: 15/12/2026
*/
package com.proyecto.gimnasio.controller;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.lowagie.text.Document;
import com.lowagie.text.Paragraph;
import com.lowagie.text.pdf.PdfWriter;
import com.proyecto.gimnasio.model.ReporteClaseResultado;
import com.proyecto.gimnasio.service.ReporteClaseService;

import jakarta.servlet.http.HttpServletResponse;

/**
 * Muestra en pantalla el Reporte 1 de clases por rango de fechas y permite
 * exportarlo a Excel y PDF. Solo accesible para {@code ADMIN} y
 * {@code ENTRENADOR} a través de {@code SecurityConfig} (ruta
 * {@code /reportes/**}).
 * Ambos formatos se generan a partir de {@link ReporteClaseService#generar},
 * sin lanzar una segunda consulta.
 */
@Controller
@RequestMapping("/reportes")
public class ReporteClaseController {

    private static final DateTimeFormatter FECHA_ARCHIVO = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private final ReporteClaseService reporteService;

    public ReporteClaseController(ReporteClaseService reporteService) {
        this.reporteService = reporteService;
    }

    /**
     * Muestra el formulario del reporte o la tabla de resultados.
     *
     * @param fechaInicial fecha inicial del filtro (opcional)
     * @param fechaFinal   fecha final del filtro (opcional)
     * @param error        mensaje de validación opcional (viene de las
     *                     exportaciones)
     * @param model        datos de la vista
     * @return vista de reportes/clases
     */
    @GetMapping("/clases")
    public String verReporte(
            @RequestParam(name = "fechaInicial", required = false) String fechaInicialStr,
            @RequestParam(name = "fechaFinal", required = false) String fechaFinalStr,
            @RequestParam(name = "error", required = false) String errorParam,
            Model model) {

        model.addAttribute("fechaInicial", fechaInicialStr);
        model.addAttribute("fechaFinal", fechaFinalStr);

        if (errorParam != null && !errorParam.isBlank()) {
            model.addAttribute("error", errorParam);
        }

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
            List<ReporteClaseResultado> resumen = reporteService.generar(fechaInicial, fechaFinal);
            model.addAttribute("resumen", resumen);
        } catch (IllegalArgumentException e) {
            model.addAttribute("error", e.getMessage());
            model.addAttribute("resumen", List.of());
        }

        return "reportes/clases";
    }

    /**
     * Exporta el Reporte 1 a Excel.
     *
     * @param fechaInicial fecha inicial del filtro
     * @param fechaFinal   fecha final del filtro
     * @param response     respuesta HTTP para descargar el archivo
     * @throws IOException si ocurre un error al generar el archivo
     */
    @GetMapping("/clases/excel")
    public void exportarExcel(
            @RequestParam(name = "fechaInicial") String fechaInicialStr,
            @RequestParam(name = "fechaFinal") String fechaFinalStr,
            HttpServletResponse response) throws IOException {

        LocalDate fechaInicial;
        LocalDate fechaFinal;
        try {
            fechaInicial = LocalDate.parse(fechaInicialStr);
            fechaFinal = LocalDate.parse(fechaFinalStr);
        } catch (DateTimeParseException | NullPointerException e) {
            redirigirConError(response, "Las fechas no tienen un formato válido.");
            return;
        }

        try {
            reporteService.generar(fechaInicial, fechaFinal);
        } catch (IllegalArgumentException e) {
            redirigirConError(response, e.getMessage());
            return;
        }

        // Se genera una sola vez y se reutiliza para el escritor
        List<ReporteClaseResultado> resumen = reporteService.generar(fechaInicial, fechaFinal);

        response.setContentType(
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setHeader(
                "Content-Disposition",
                "attachment; filename="
                        + nombreArchivo(fechaInicial, fechaFinal, "xlsx"));

        try (Workbook libro = new XSSFWorkbook()) {

            Sheet hoja = libro.createSheet("Reporte de Clases");

            Font fuenteNegrita = libro.createFont();
            fuenteNegrita.setBold(true);

            CellStyle estiloEncabezado = libro.createCellStyle();
            estiloEncabezado.setFont(fuenteNegrita);

            Row filaTitulo = hoja.createRow(0);
            Cell celdaTitulo = filaTitulo.createCell(0);
            celdaTitulo.setCellValue("Reporte de Clases");
            celdaTitulo.setCellStyle(estiloEncabezado);

            Row filaRango = hoja.createRow(1);
            filaRango.createCell(0)
                    .setCellValue("Rango: "
                            + fechaInicial.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
                            + " al "
                            + fechaFinal.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")));

            int numeroFila = 3;
            String[] encabezados = {
                    "Clase",
                    "Tipo",
                    "Entrenador",
                    "Fecha",
                    "Hora",
                    "Cupo Máximo",
                    "Matriculados",
                    "Cancelaciones"
            };

            Row filaEncabezado = hoja.createRow(numeroFila++);
            for (int i = 0; i < encabezados.length; i++) {
                Cell celda = filaEncabezado.createCell(i);
                celda.setCellValue(encabezados[i]);
                celda.setCellStyle(estiloEncabezado);
            }

            for (ReporteClaseResultado clase : resumen) {

                Row filaClase = hoja.createRow(numeroFila++);
                filaClase.createCell(0).setCellValue(clase.nombre());
                filaClase.createCell(1).setCellValue(clase.tipo());
                filaClase.createCell(2).setCellValue(clase.entrenador() != null ? clase.entrenador() : "");
                filaClase.createCell(3).setCellValue(clase.fecha().format(DateTimeFormatter.ofPattern("dd/MM/yyyy")));
                filaClase.createCell(4).setCellValue(clase.horaInicio().toString());
                filaClase.createCell(5).setCellValue(clase.cupoMaximo() != null ? clase.cupoMaximo() : 0);
                filaClase.createCell(6).setCellValue(clase.cantidadMatriculados());
                filaClase.createCell(7).setCellValue(clase.cantidadCancelaciones());

                // Listado de matriculados bajo la clase
                if (clase.matriculados().isEmpty()) {
                    Row filaVacia = hoja.createRow(numeroFila++);
                    filaVacia.createCell(0).setCellValue("  (sin matriculados)");
                } else {
                    for (ReporteClaseResultado.Matriculado m : clase.matriculados()) {
                        Row filaMatriculado = hoja.createRow(numeroFila++);
                        filaMatriculado.createCell(0).setCellValue("  " + m.nombre());
                        filaMatriculado.createCell(1).setCellValue(m.cedula());
                    }
                }

                numeroFila++; // fila en blanco entre clases
            }

            for (int i = 0; i < encabezados.length; i++) {
                hoja.autoSizeColumn(i);
            }

            libro.write(response.getOutputStream());
        }
    }

    /**
     * Exporta el Reporte 1 a PDF.
     *
     * @param fechaInicial fecha inicial del filtro
     * @param fechaFinal   fecha final del filtro
     * @param response     respuesta HTTP para descargar el archivo
     * @throws IOException si ocurre un error al generar el archivo
     */
    @GetMapping("/clases/pdf")
    public void exportarPdf(
            @RequestParam(name = "fechaInicial") String fechaInicialStr,
            @RequestParam(name = "fechaFinal") String fechaFinalStr,
            HttpServletResponse response) throws IOException {

        LocalDate fechaInicial;
        LocalDate fechaFinal;
        try {
            fechaInicial = LocalDate.parse(fechaInicialStr);
            fechaFinal = LocalDate.parse(fechaFinalStr);
        } catch (DateTimeParseException | NullPointerException e) {
            redirigirConError(response, "Las fechas no tienen un formato válido.");
            return;
        }

        try {
            reporteService.generar(fechaInicial, fechaFinal);
        } catch (IllegalArgumentException e) {
            redirigirConError(response, e.getMessage());
            return;
        }

        // Se genera una sola vez y se reutiliza para el escritor
        List<ReporteClaseResultado> resumen = reporteService.generar(fechaInicial, fechaFinal);

        response.setContentType("application/pdf");
        response.setHeader(
                "Content-Disposition",
                "attachment; filename="
                        + nombreArchivo(fechaInicial, fechaFinal, "pdf"));

        try (Document documento = new Document()) {

            PdfWriter.getInstance(documento, response.getOutputStream());

            documento.open();

            documento.add(new Paragraph("Reporte de Clases"));
            documento.add(new Paragraph("Rango: "
                    + fechaInicial.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
                    + " al "
                    + fechaFinal.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))));
            documento.add(new Paragraph(" "));

            for (ReporteClaseResultado clase : resumen) {

                documento.add(new Paragraph(
                        "Clase: " + clase.nombre()
                                + " | Tipo: " + clase.tipo()
                                + " | Entrenador: " + (clase.entrenador() != null ? clase.entrenador() : "")
                                + " | Fecha: " + clase.fecha().format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
                                + " | Hora: " + clase.horaInicio()
                                + " | Cupo máximo: " + (clase.cupoMaximo() != null ? clase.cupoMaximo() : 0)));
                documento.add(new Paragraph(
                        "Matriculados: " + clase.cantidadMatriculados()
                                + " | Cancelaciones: " + clase.cantidadCancelaciones()));

                if (clase.matriculados().isEmpty()) {
                    documento.add(new Paragraph("  Clase sin matriculados."));
                } else {
                    for (ReporteClaseResultado.Matriculado m : clase.matriculados()) {
                        documento.add(new Paragraph("  - " + m.nombre() + " (" + m.cedula() + ")"));
                    }
                }

                documento.add(new Paragraph(" "));
            }

            documento.close();
        }
    }

    // Redirige al formulario con el mensaje de validación, sin escribir bytes.
    private void redirigirConError(HttpServletResponse response, String mensaje) throws IOException {
        String url = "/reportes/clases?error="
                + URLEncoder.encode(mensaje, StandardCharsets.UTF_8);
        response.sendRedirect(url);
    }

    private String nombreArchivo(LocalDate fechaInicial, LocalDate fechaFinal, String extension) {
        return "Reporte_Clases_"
                + fechaInicial.format(FECHA_ARCHIVO) + "_"
                + fechaFinal.format(FECHA_ARCHIVO) + "."
                + extension;
    }
}
