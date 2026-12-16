/*
* Universidad Central
* Curso: Programación de Lenguajes de Cuarta Generación
* Proyecto: Sistema de Reserva de Clases de Gimnasio
* Integrantes: Andrés Esteban Gómez Rojas (119140351), Asly Tatiana Rodriguez Murillo (208500681), Naara Taborda Herrera(118300188)
* Archivo: PagoController.java
* Descripción: Controla el registro y consulta de pagos y el reporte de clientes morosos.
* Fecha: 15/12/2026
*/
package com.proyecto.gimnasio.controller;

import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.lowagie.text.Document;
import com.lowagie.text.Paragraph;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import com.proyecto.gimnasio.model.Pago;
import com.proyecto.gimnasio.model.Usuario;
import com.proyecto.gimnasio.service.PagoService;
import com.proyecto.gimnasio.service.TarifaMembresiaService;
import com.proyecto.gimnasio.service.UsuarioService;

import jakarta.servlet.http.HttpServletResponse;

/**
 * Controla el registro y la consulta de pagos de membresías
 * y la generación del reporte de clientes morosos.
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
     * Genera el reporte de clientes morosos a la fecha actual.
     * @param model datos de la vista
     * @return vista del reporte de clientes morosos
     */
    @GetMapping("/morosos")
    public String morosos(Model model) {

        LocalDate fechaReporte = LocalDate.now();

        List<Map<String, Object>> reporte =
                service.generarReporteMorosos(fechaReporte);

        model.addAttribute("clientes", reporte);
        model.addAttribute("fechaReporte", fechaReporte);
        model.addAttribute("totalMorosos", reporte.size());

        return "pagos/morosos";
    }

    /**
     * Exporta el reporte de clientes morosos a Excel.
     * @param response respuesta HTTP para descargar el archivo
     * @throws IOException si ocurre un error al generar el archivo
     */
    @GetMapping("/morosos/excel")
    public void exportarMorososExcel(
            HttpServletResponse response) throws IOException {

        LocalDate fechaReporte = LocalDate.now();

        // Utiliza los mismos criterios que el reporte en pantalla
        List<Map<String, Object>> reporte =
                service.generarReporteMorosos(fechaReporte);

        DateTimeFormatter formato =
                DateTimeFormatter.ofPattern("dd/MM/yyyy");

        response.setContentType(
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");

        response.setHeader(
                "Content-Disposition",
                "attachment; filename=Reporte_Morosos_"
                        + fechaReporte + ".xlsx");

        try (XSSFWorkbook libro = new XSSFWorkbook()) {

            Sheet hoja = libro.createSheet("Clientes morosos");

            Font fuenteNegrita = libro.createFont();
            fuenteNegrita.setBold(true);

            CellStyle estiloEncabezado = libro.createCellStyle();
            estiloEncabezado.setFont(fuenteNegrita);

            Row titulo = hoja.createRow(0);
            titulo.createCell(0)
                    .setCellValue("Reporte de clientes morosos");

            titulo.getCell(0).setCellStyle(estiloEncabezado);

            Row fecha = hoja.createRow(1);
            fecha.createCell(0).setCellValue("Fecha del reporte");
            fecha.createCell(1)
                    .setCellValue(fechaReporte.format(formato));

            Row total = hoja.createRow(2);
            total.createCell(0).setCellValue("Total de morosos");
            total.createCell(1).setCellValue(reporte.size());

            String[] encabezados = {
                "Cédula",
                "Nombre completo",
                "Correo electrónico",
                "Teléfono",
                "Fecha de vencimiento",
                "Días de atraso"
            };

            Row encabezado = hoja.createRow(4);

            for (int i = 0; i < encabezados.length; i++) {

                encabezado.createCell(i)
                        .setCellValue(encabezados[i]);

                encabezado.getCell(i)
                        .setCellStyle(estiloEncabezado);
            }

            int numeroFila = 5;

            for (Map<String, Object> cliente : reporte) {

                Row fila = hoja.createRow(numeroFila++);

                fila.createCell(0).setCellValue(
                        (String) cliente.get("cedula"));

                fila.createCell(1).setCellValue(
                        (String) cliente.get("nombre"));

                fila.createCell(2).setCellValue(
                        (String) cliente.get("email"));

                fila.createCell(3).setCellValue(
                        (String) cliente.get("telefono"));

                LocalDate vencimiento =
                        (LocalDate) cliente.get("fechaVencimiento");

                Number diasAtraso =
                        (Number) cliente.get("diasAtraso");

                // Los clientes sin pagos no tienen una fecha de atraso
                if (vencimiento == null) {

                    fila.createCell(4)
                            .setCellValue("Sin pagos");

                    fila.createCell(5)
                            .setCellValue("No aplica");

                } else {

                    fila.createCell(4)
                            .setCellValue(vencimiento.format(formato));

                    fila.createCell(5)
                            .setCellValue(diasAtraso.doubleValue());
                }
            }

            for (int i = 0; i < encabezados.length; i++) {
                hoja.autoSizeColumn(i);
            }

            libro.write(response.getOutputStream());
        }
    }

    /**
     * Exporta el reporte de clientes morosos a PDF.
     *
     * @param response respuesta HTTP para descargar el archivo
     * @throws IOException si ocurre un error al generar el archivo
     */
    @GetMapping("/morosos/pdf")
    public void exportarMorososPdf(HttpServletResponse response) throws IOException {

        LocalDate fechaReporte = LocalDate.now();

        // Utiliza los mismos criterios que el reporte en pantalla y Excel
        List<Map<String, Object>> reporte =
                service.generarReporteMorosos(fechaReporte);

        response.setContentType("application/pdf");
        response.setHeader(
                "Content-Disposition",
                "attachment; filename=Reporte_Morosos_" + fechaReporte + ".pdf");

        try (Document documento = new Document()) {

            PdfWriter.getInstance(documento, response.getOutputStream());

            documento.open();

            DateTimeFormatter formato =
                    DateTimeFormatter.ofPattern("dd/MM/yyyy");

            documento.add(new Paragraph("Reporte de Clientes Morosos"));
            documento.add(new Paragraph("Fecha del reporte: "
                    + fechaReporte.format(formato)));
            documento.add(new Paragraph("Total de clientes morosos: "
                    + reporte.size()));
            documento.add(new Paragraph(" "));

            PdfPTable tabla = new PdfPTable(7);
            tabla.setWidthPercentage(100);

            String[] encabezados = {
                    "ID", "Cédula", "Nombre", "Email", "Teléfono",
                    "Fecha de vencimiento", "Días de atraso"
            };

            for (String encabezado : encabezados) {
                tabla.addCell(encabezado);
            }

            for (Map<String, Object> cliente : reporte) {

                tabla.addCell(cliente.get("id") != null
                        ? cliente.get("id").toString() : "");
                tabla.addCell(cliente.get("cedula") != null
                        ? cliente.get("cedula").toString() : "");
                tabla.addCell(cliente.get("nombre") != null
                        ? cliente.get("nombre").toString() : "");
                tabla.addCell(cliente.get("email") != null
                        ? cliente.get("email").toString() : "");
                tabla.addCell(cliente.get("telefono") != null
                        ? cliente.get("telefono").toString() : "");

                Object vencimiento = cliente.get("fechaVencimiento");
                tabla.addCell(vencimiento != null
                        ? ((LocalDate) vencimiento).format(formato)
                        : "Sin pagos");

                Object diasAtraso = cliente.get("diasAtraso");
                tabla.addCell(diasAtraso != null
                        ? diasAtraso.toString() : "No aplica");
            }

            documento.add(tabla);

            documento.close();
        }
    }
}