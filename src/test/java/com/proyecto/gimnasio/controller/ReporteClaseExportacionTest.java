
/*
* Universidad Central
* Curso: Programación de Lenguajes de Cuarta Generación
* Proyecto: Sistema de Reserva de Clases de Gimnasio
* Integrantes: Andrés Esteban Gómez Rojas (119140351), Asly Tatiana Rodriguez Murillo (208500681), Naara Taborda Herrera (118300188)
* Archivo: ReporteClaseExportacionTest.java
* Descripción: Prueba de exportación Excel y PDF del reporte de clases.
* Fecha: 15/12/2026
*/
package com.proyecto.gimnasio.controller;

import java.time.LocalDate;
import java.time.LocalTime;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import org.springframework.transaction.annotation.Transactional;

import com.proyecto.gimnasio.model.ClaseGimnasio;
import com.proyecto.gimnasio.model.EstadoReserva;
import com.proyecto.gimnasio.model.Reservacion;
import com.proyecto.gimnasio.model.Usuario;
import com.proyecto.gimnasio.repository.ClaseGimnasioRepository;
import com.proyecto.gimnasio.repository.ReservacionRepository;
import com.proyecto.gimnasio.repository.UsuarioRepository;

/**
 * Clase de pruebas que verifica la exportación del reporte de clases
 * en formatos Excel y PDF, la validación del rango de fechas
 * y las restricciones de acceso a las descargas.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ReporteClaseExportacionTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private ClaseGimnasioRepository claseRepository;

    @Autowired
    private ReservacionRepository reservacionRepository;

    private Usuario admin;

    @BeforeEach
    void setUp() {
        admin = crearUsuario("Admin Export", "94000001", "admin.export@test.com", "ADMIN");
        Usuario entrenador = crearUsuario("Entrenador Export", "94000002",
                "entrenador.export@test.com", "ENTRENADOR");
        Usuario cliente = crearUsuario("Cliente Export", "94000003",
                "cliente.export@test.com", "CLIENTE");

        LocalDate hoy = LocalDate.now();

        ClaseGimnasio clase = new ClaseGimnasio();
        clase.setNombre("Yoga Suave");
        clase.setTipo("Relajación");
        clase.setEntrenador(entrenador);
        clase.setFecha(hoy.plusDays(1));
        clase.setHoraInicio(LocalTime.of(9, 0));
        clase.setCupoMaximo(10);
        clase = claseRepository.save(clase);

        Reservacion activa = new Reservacion();
        activa.setCliente(cliente);
        activa.setClase(clase);
        activa.setEstado(EstadoReserva.ACTIVA);
        reservacionRepository.save(activa);

        Reservacion cancelada = new Reservacion();
        cancelada.setCliente(cliente);
        cancelada.setClase(clase);
        cancelada.setEstado(EstadoReserva.CANCELADA);
        reservacionRepository.save(cancelada);
    }

    @Test
    void excelRangoValidoDevuelve200YCuerpoNoVacio() throws Exception {
        LocalDate hoy = LocalDate.now();
        mockMvc.perform(get("/reportes/clases/excel")
                        .with(user(admin.getEmail()).roles("ADMIN"))
                        .param("fechaInicial", hoy.plusDays(1).toString())
                        .param("fechaFinal", hoy.plusDays(3).toString()))
                .andExpect(status().isOk())
                .andExpect(content().contentType(
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .andExpect(result -> Assertions.assertTrue(
                        result.getResponse().getContentAsByteArray().length > 0,
                        "El cuerpo del Excel no debe estar vacío"));
    }

    @Test
    void pdfRangoValidoDevuelve200YCuerpoNoVacio() throws Exception {
        LocalDate hoy = LocalDate.now();
        mockMvc.perform(get("/reportes/clases/pdf")
                        .with(user(admin.getEmail()).roles("ADMIN"))
                        .param("fechaInicial", hoy.plusDays(1).toString())
                        .param("fechaFinal", hoy.plusDays(3).toString()))
                .andExpect(status().isOk())
                .andExpect(content().contentType("application/pdf"))
                .andExpect(result -> Assertions.assertTrue(
                        result.getResponse().getContentAsByteArray().length > 0,
                        "El cuerpo del PDF no debe estar vacío"));
    }

    @Test
    void rangoInvertidoNoDescargaYRedirigeConMensaje() throws Exception {
        LocalDate hoy = LocalDate.now();
        mockMvc.perform(get("/reportes/clases/excel")
                        .with(user(admin.getEmail()).roles("ADMIN"))
                        .param("fechaInicial", hoy.plusDays(3).toString())
                        .param("fechaFinal", hoy.plusDays(1).toString()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/reportes/clases?error=La+fecha+inicial+no+puede+ser+posterior+a+la+fecha+final."));
    }

    @Test
    void clienteRecibe403EnExcel() throws Exception {
        LocalDate hoy = LocalDate.now();
        mockMvc.perform(get("/reportes/clases/excel")
                        .with(user("cliente@test.com").roles("CLIENTE"))
                        .param("fechaInicial", hoy.toString())
                        .param("fechaFinal", hoy.plusDays(1).toString()))
                .andExpect(status().isForbidden());
    }

    @Test
    void clienteRecibe403EnPdf() throws Exception {
        LocalDate hoy = LocalDate.now();
        mockMvc.perform(get("/reportes/clases/pdf")
                        .with(user("cliente@test.com").roles("CLIENTE"))
                        .param("fechaInicial", hoy.toString())
                        .param("fechaFinal", hoy.plusDays(1).toString()))
                .andExpect(status().isForbidden());
    }

    @Test
    void anonimoNoDescargaExcel() throws Exception {
        LocalDate hoy = LocalDate.now();
        mockMvc.perform(get("/reportes/clases/excel")
                        .param("fechaInicial", hoy.toString())
                        .param("fechaFinal", hoy.plusDays(1).toString()))
                .andExpect(status().is3xxRedirection());
    }

    private Usuario crearUsuario(String nombre, String cedula, String email, String rol) {
        Usuario usuario = new Usuario();
        usuario.setNombre(nombre);
        usuario.setCedula(cedula);
        usuario.setEmail(email);
        usuario.setPassword("password");
        usuario.setRol(rol);
        usuario.setTelefono("88888888");
        usuario.setActivo(true);
        return usuarioRepository.save(usuario);
    }
}
