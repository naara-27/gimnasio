
/*
* Universidad Central
* Curso: Programación de Lenguajes de Cuarta Generación
* Proyecto: Sistema de Reserva de Clases de Gimnasio
* Integrantes: Andrés Esteban Gómez Rojas (119140351), Asly Tatiana Rodriguez Murillo (208500681), Naara Taborda Herrera (118300188)
* Archivo: UsuarioControllerSecurityTest.java
* Descripción: Prueba de seguridad y control de acceso a la gestión de usuarios.
* Fecha: 15/12/2026
*/
package com.proyecto.gimnasio.controller;

import java.util.List;

import org.junit.jupiter.api.Test;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.test.context.support.WithMockUser;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.proyecto.gimnasio.model.Usuario;
import com.proyecto.gimnasio.service.UsuarioService;

/**
 * Clase de pruebas que verifica los permisos de acceso a la gestión
 * de usuarios, las restricciones de seguridad y las redirecciones
 * correspondientes a cada rol del sistema.
 */
@SpringBootTest
@AutoConfigureMockMvc
class UsuarioControllerSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UsuarioService service;

    @Test
    @WithMockUser(username = "cliente@test.com", roles = "CLIENTE")
    void clienteNoPuedeListarUsuarios() throws Exception {
        mockMvc.perform(get("/usuarios"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "entrenador@test.com", roles = "ENTRENADOR")
    void entrenadorNoPuedeListarUsuarios() throws Exception {
        mockMvc.perform(get("/usuarios"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "admin@test.com", roles = "ADMIN")
    void adminPuedeListarUsuarios() throws Exception {
        when(service.buscar(any())).thenReturn(List.of());

        mockMvc.perform(get("/usuarios"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(username = "cliente@test.com", roles = "CLIENTE")
    void clienteNoPuedeVerDetalleDeOtroUsuario() throws Exception {
        mockMvc.perform(get("/usuarios/1"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "cliente@test.com", roles = "CLIENTE")
    void clienteNoPuedeCrearUsuarios() throws Exception {
        mockMvc.perform(post("/usuarios/guardar")
                        .with(csrf())
                        .param("nombre", "Intruso")
                        .param("cedula", "12345678")
                        .param("email", "intruso@test.com")
                        .param("telefono", "12345678")
                        .param("password", "secreto")
                        .param("rol", "ADMIN")
                        .param("activo", "true"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "admin@test.com", roles = "ADMIN")
    void adminPuedeCrearUsuarios() throws Exception {
        when(service.crear(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));

        mockMvc.perform(post("/usuarios/guardar")
                        .with(csrf())
                        .param("nombre", "Nuevo Cliente")
                        .param("cedula", "12345678")
                        .param("email", "nuevo@test.com")
                        .param("telefono", "12345678")
                        .param("password", "secreto")
                        .param("rol", "CLIENTE")
                        .param("activo", "true"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/usuarios"));
    }

    @Test
    @WithMockUser(username = "cliente@test.com", roles = "CLIENTE")
    void clienteEsRedirigidoASuPaginaDeReservas() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/reservaciones/nueva"));
    }

    @Test
    @WithMockUser(username = "entrenador@test.com", roles = "ENTRENADOR")
    void entrenadorEsRedirigidoAGestionDeClases() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/clases"));
    }

    @Test
    @WithMockUser(username = "admin@test.com", roles = "ADMIN")
    void adminEsRedirigidoAGestionDeUsuarios() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/usuarios"));
    }

    @Test
    void recuperacionDePasswordYaNoEsPublica() throws Exception {
        mockMvc.perform(get("/usuarios/recuperar-password"))
                .andExpect(status().is3xxRedirection());
    }
}
