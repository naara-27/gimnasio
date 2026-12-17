
/*
* Universidad Central
* Curso: Programación de Lenguajes de Cuarta Generación
* Proyecto: Sistema de Reserva de Clases de Gimnasio
* Integrantes: Andrés Esteban Gómez Rojas (119140351), Asly Tatiana Rodriguez Murillo (208500681), Naara Taborda Herrera (118300188)
* Archivo: ReporteClaseControllerTest.java
* Descripción: Prueba del reporte de clases en pantalla.
* Fecha: 15/12/2026
*/
package com.proyecto.gimnasio.controller;

import java.time.LocalDate;
import java.time.LocalTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;
import org.springframework.transaction.annotation.Transactional;

import com.proyecto.gimnasio.model.ClaseGimnasio;
import com.proyecto.gimnasio.model.EstadoReserva;
import com.proyecto.gimnasio.model.Reservacion;
import com.proyecto.gimnasio.model.Usuario;
import com.proyecto.gimnasio.repository.ClaseGimnasioRepository;
import com.proyecto.gimnasio.repository.ReservacionRepository;
import com.proyecto.gimnasio.repository.UsuarioRepository;

/**
 * Clase de pruebas que verifica la generación del reporte de clases
 * en pantalla, la validación del rango de fechas y los permisos
 * de acceso según el rol del usuario.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ReporteClaseControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private ClaseGimnasioRepository claseRepository;

    @Autowired
    private ReservacionRepository reservacionRepository;

    private Usuario entrenador;
    private Usuario cliente;

    @BeforeEach
    void setUp() {
        entrenador = crearUsuario("Entrenador Reporte", "93000001",
                "entrenador.reporte@test.com", "ENTRENADOR");
        cliente = crearUsuario("Cliente Reporte", "93000002",
                "cliente.reporte@test.com", "CLIENTE");

        LocalDate hoy = LocalDate.now();

        // Clase con reservas activas y canceladas dentro del rango
        ClaseGimnasio claseConReservas = new ClaseGimnasio();
        claseConReservas.setNombre("Yoga Suave");
        claseConReservas.setTipo("Relajación");
        claseConReservas.setEntrenador(entrenador);
        claseConReservas.setFecha(hoy.plusDays(1));
        claseConReservas.setHoraInicio(LocalTime.of(9, 0));
        claseConReservas.setCupoMaximo(10);
        claseConReservas = claseRepository.save(claseConReservas);

        Reservacion activa = new Reservacion();
        activa.setCliente(cliente);
        activa.setClase(claseConReservas);
        activa.setEstado(EstadoReserva.ACTIVA);
        reservacionRepository.save(activa);

        Reservacion cancelada = new Reservacion();
        cancelada.setCliente(cliente);
        cancelada.setClase(claseConReservas);
        cancelada.setEstado(EstadoReserva.CANCELADA);
        reservacionRepository.save(cancelada);

        // Clase dentro del rango sin reservas
        ClaseGimnasio claseSinReservas = new ClaseGimnasio();
        claseSinReservas.setNombre("Pilates");
        claseSinReservas.setTipo("Flexibilidad");
        claseSinReservas.setEntrenador(entrenador);
        claseSinReservas.setFecha(hoy.plusDays(2));
        claseSinReservas.setHoraInicio(LocalTime.of(11, 0));
        claseSinReservas.setCupoMaximo(5);
        claseRepository.save(claseSinReservas);
    }

    @Test
    @WithMockUser(username = "admin@test.com", roles = "ADMIN")
    void rangoValidoMuestraClasesConConteosYMatriculados() throws Exception {
        LocalDate hoy = LocalDate.now();
        String inicial = hoy.plusDays(1).toString();
        String final_ = hoy.plusDays(3).toString();

        mockMvc.perform(get("/reportes/clases")
                        .param("fechaInicial", inicial)
                        .param("fechaFinal", final_))
                .andExpect(status().isOk())
                .andExpect(view().name("reportes/clases"))
                .andExpect(model().attributeExists("resumen"))
                // Yoga Suave: 1 activo, 1 cancelada
                .andExpect(model().attribute("resumen", org.hamcrest.Matchers.hasSize(2)));
    }

    @Test
    @WithMockUser(username = "entrenador@test.com", roles = "ENTRENADOR")
    void entrenadorPuedeVerReporte() throws Exception {
        LocalDate hoy = LocalDate.now();
        String inicial = hoy.plusDays(1).toString();
        String final_ = hoy.plusDays(3).toString();

        mockMvc.perform(get("/reportes/clases")
                        .param("fechaInicial", inicial)
                        .param("fechaFinal", final_))
                .andExpect(status().isOk())
                .andExpect(view().name("reportes/clases"));
    }

    @Test
    @WithMockUser(username = "cliente@test.com", roles = "CLIENTE")
    void clienteRecibe403() throws Exception {
        LocalDate hoy = LocalDate.now();
        mockMvc.perform(get("/reportes/clases")
                        .param("fechaInicial", hoy.toString())
                        .param("fechaFinal", hoy.plusDays(1).toString()))
                .andExpect(status().isForbidden());
    }

    @Test
    void anonimoEsRedirigidoAlLogin() throws Exception {
        LocalDate hoy = LocalDate.now();
        mockMvc.perform(get("/reportes/clases")
                        .param("fechaInicial", hoy.toString())
                        .param("fechaFinal", hoy.plusDays(1).toString()))
                .andExpect(status().is3xxRedirection());
    }

    @Test
    @WithMockUser(username = "admin@test.com", roles = "ADMIN")
    void rangoInvertidoMuestraErrorYSinFilas() throws Exception {
        LocalDate hoy = LocalDate.now();
        mockMvc.perform(get("/reportes/clases")
                        .param("fechaInicial", hoy.plusDays(2).toString())
                        .param("fechaFinal", hoy.plusDays(1).toString()))
                .andExpect(status().isOk())
                .andExpect(view().name("reportes/clases"))
                .andExpect(model().attribute("error",
                        "La fecha inicial no puede ser posterior a la fecha final."))
                .andExpect(model().attribute("resumen", org.hamcrest.Matchers.hasSize(0)));
    }

    @Test
    @WithMockUser(username = "admin@test.com", roles = "ADMIN")
    void fechasVeltasNoConsultan() throws Exception {
        mockMvc.perform(get("/reportes/clases"))
                .andExpect(status().isOk())
                .andExpect(view().name("reportes/clases"))
                .andExpect(model().attribute("resumen", org.hamcrest.Matchers.hasSize(0)));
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
