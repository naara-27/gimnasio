
/*
* Universidad Central
* Curso: Programación de Lenguajes de Cuarta Generación
* Proyecto: Sistema de Reserva de Clases de Gimnasio
* Integrantes: Andrés Esteban Gómez Rojas (119140351), Asly Tatiana Rodriguez Murillo (208500681), Naara Taborda Herrera (118300188)
* Archivo: HistorialReservaControllerSecurityTest.java
* Descripción: Prueba de seguridad del historial propio de reservas del cliente.
* Fecha: 15/12/2026
*/
package com.proyecto.gimnasio.controller;

import java.time.LocalDate;
import java.time.LocalTime;

import static org.hamcrest.Matchers.hasSize;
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
 * Clase de pruebas que verifica la seguridad del historial de reservaciones,
 * el acceso de los usuarios autenticados según su rol y la restricción
 * del historial del cliente a sus propias reservaciones.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class HistorialReservaControllerSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private ClaseGimnasioRepository claseRepository;

    @Autowired
    private ReservacionRepository reservacionRepository;

    private Usuario cliente;
    private Usuario otroCliente;
    private ClaseGimnasio clase;

    @BeforeEach
    void setUp() {
        cliente = crearUsuario(
                "Cliente Historial", "91000001", "cliente.historial@test.com", "CLIENTE");
        otroCliente = crearUsuario(
                "Otro Cliente Historial", "91000002", "otro.cliente.historial@test.com", "CLIENTE");

        Usuario entrenador = crearUsuario(
                "Entrenador Historial", "91000003", "entrenador.historial@test.com", "ENTRENADOR");

        clase = new ClaseGimnasio();
        clase.setNombre("Clase Historial");
        clase.setTipo("Prueba");
        clase.setEntrenador(entrenador);
        clase.setFecha(LocalDate.now().plusDays(1));
        clase.setHoraInicio(LocalTime.of(10, 0));
        clase.setCupoMaximo(10);
        clase = claseRepository.save(clase);

        Reservacion reservaCliente = new Reservacion();
        reservaCliente.setCliente(cliente);
        reservaCliente.setClase(clase);
        reservaCliente.setEstado(EstadoReserva.ACTIVA);
        reservacionRepository.save(reservaCliente);

        Reservacion reservaOtro = new Reservacion();
        reservaOtro.setCliente(otroCliente);
        reservaOtro.setClase(clase);
        reservaOtro.setEstado(EstadoReserva.ACTIVA);
        reservacionRepository.save(reservaOtro);
    }

    @Test
    @WithMockUser(username = "cliente.historial@test.com", roles = "CLIENTE")
    void clienteAutenticadoObtiene200YVeSoloSusReservas() throws Exception {
        mockMvc.perform(get("/reservas/historial"))
                .andExpect(status().isOk())
                .andExpect(view().name("reservas/historial"))
                // El historial es propio: solo la reserva del cliente, no el listado global.
                .andExpect(model().attribute("reservas", hasSize(1)));
    }

    @Test
    void anonimoEsRedirigidoAlLogin() throws Exception {
        mockMvc.perform(get("/reservas/historial"))
                .andExpect(status().is3xxRedirection());
    }

    @Test
    @WithMockUser(username = "entrenador.historial@test.com", roles = "ENTRENADOR")
    void entrenadorPuedeVerHistorialPropio() throws Exception {
        mockMvc.perform(get("/reservas/historial"))
                .andExpect(status().isOk())
                .andExpect(view().name("reservas/historial"));
    }

    @Test
    @WithMockUser(username = "admin.historial@test.com", roles = "ADMIN")
    void adminPuedeVerHistorialPropio() throws Exception {
        crearUsuario("Admin Historial", "91000004", "admin.historial@test.com", "ADMIN");

        mockMvc.perform(get("/reservas/historial"))
                .andExpect(status().isOk())
                .andExpect(view().name("reservas/historial"));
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
