
/*
* Universidad Central
* Curso: Programación de Lenguajes de Cuarta Generación
* Proyecto: Sistema de Reserva de Clases de Gimnasio
* Integrantes: Andrés Esteban Gómez Rojas (119140351), Asly Tatiana Rodriguez Murillo (208500681), Naara Taborda Herrera (118300188)
* Archivo: MonitoreoReservaIntegrationTest.java
* Descripción: Prueba de integración del monitoreo de reservas.
* Fecha: 15/12/2026
*/
package com.proyecto.gimnasio.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import com.proyecto.gimnasio.model.ClaseGimnasio;
import com.proyecto.gimnasio.model.EstadoReserva;
import com.proyecto.gimnasio.model.Pago;
import com.proyecto.gimnasio.model.Reservacion;
import com.proyecto.gimnasio.model.TipoMembresia;
import com.proyecto.gimnasio.model.Usuario;
import com.proyecto.gimnasio.repository.ClaseGimnasioRepository;
import com.proyecto.gimnasio.repository.PagoRepository;
import com.proyecto.gimnasio.repository.UsuarioRepository;

/**
 * Clase de pruebas de integración que verifica el monitoreo de reservaciones,
 * los filtros por clase y estado, y la actualización de los resultados
 * después de cancelar una reservación.
 */
@SpringBootTest
@Transactional
class MonitoreoReservaIntegrationTest {

    @Autowired
    private MonitoreoReservaService monitoreoReservaService;

    @Autowired
    private ReservacionService reservacionService;

    @Autowired
    private CancelacionReservaService cancelacionReservaService;

    @Autowired
    private PagoRepository pagoRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private ClaseGimnasioRepository claseRepository;

    private Usuario cliente;
    private ClaseGimnasio clase;

    @BeforeEach
    void setUp() {
        Usuario entrenador = crearUsuario(
                "Entrenador Monitoreo", "92000002", "monitoreo.entrenador@test.com", "ENTRENADOR");
        cliente = crearUsuario(
                "Cliente Monitoreo", "92000001", "monitoreo.cliente@test.com", "CLIENTE");

        LocalDate hoy = LocalDate.now();
        pagoRepository.save(new Pago(
                cliente, TipoMembresia.MENSUAL, hoy, new BigDecimal("25000.00"), hoy.plusDays(30)));

        clase = new ClaseGimnasio();
        clase.setNombre("Clase Monitoreo");
        clase.setTipo("Prueba");
        clase.setEntrenador(entrenador);
        clase.setFecha(hoy.plusDays(1));
        clase.setHoraInicio(LocalTime.of(9, 0));
        clase.setCupoMaximo(5);
        clase = claseRepository.save(clase);
    }

    @Test
    void filtraReservasPorClaseYEstado() {
        Reservacion reservacion = reservacionService.reservar(cliente.getId(), clase.getId());

        List<Reservacion> todas = monitoreoReservaService.monitorearReservas(null, null);
        assertEquals(1, todas.size());

        List<Reservacion> activas = monitoreoReservaService.monitorearReservas(
                clase.getId(), "ACTIVA");
        assertEquals(1, activas.size());

        List<Reservacion> canceladas = monitoreoReservaService.monitorearReservas(
                clase.getId(), "CANCELADA");
        assertTrue(canceladas.isEmpty());

        cancelacionReservaService.cancelarComoAdmin(reservacion.getId());

        List<Reservacion> canceladasDespues = monitoreoReservaService.monitorearReservas(
                clase.getId(), "CANCELADA");
        assertEquals(1, canceladasDespues.size());
        assertEquals(EstadoReserva.CANCELADA, canceladasDespues.get(0).getEstado());
    }

    @Test
    void estadoTODOSNoAplicaFiltro() {
        reservacionService.reservar(cliente.getId(), clase.getId());

        List<Reservacion> resultado = monitoreoReservaService.monitorearReservas(
                clase.getId(), "TODOS");

        assertEquals(1, resultado.size());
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
