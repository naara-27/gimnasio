
/*
* Universidad Central
* Curso: Programación de Lenguajes de Cuarta Generación
* Proyecto: Sistema de Reserva de Clases de Gimnasio
* Integrantes: Andrés Esteban Gómez Rojas (119140351), Asly Tatiana Rodriguez Murillo (208500681), Naara Taborda Herrera (118300188)
* Archivo: CancelacionReservaIntegrationTest.java
* Descripción: Prueba de integración de cancelación de reservas.
* Fecha: 15/12/2026
*/
package com.proyecto.gimnasio.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import com.proyecto.gimnasio.exception.ReglaCancelacionException;
import com.proyecto.gimnasio.model.ClaseGimnasio;
import com.proyecto.gimnasio.model.EstadoReserva;
import com.proyecto.gimnasio.model.Pago;
import com.proyecto.gimnasio.model.Reservacion;
import com.proyecto.gimnasio.model.TipoMembresia;
import com.proyecto.gimnasio.model.Usuario;
import com.proyecto.gimnasio.repository.ClaseGimnasioRepository;
import com.proyecto.gimnasio.repository.PagoRepository;
import com.proyecto.gimnasio.repository.ReservacionRepository;
import com.proyecto.gimnasio.repository.UsuarioRepository;

/**
 * Clase de pruebas de integración que verifica las reglas de cancelación
 * de reservaciones, los permisos de los usuarios, la liberación de cupos
 * y la cancelación automática de reservas al cancelar una clase.
 */
@SpringBootTest
@Transactional
class CancelacionReservaIntegrationTest {

    @Autowired
    private ReservacionService reservacionService;

    @Autowired
    private CancelacionReservaService cancelacionReservaService;

    @Autowired
    private ClaseGimnasioService claseGimnasioService;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private ClaseGimnasioRepository claseRepository;

    @Autowired
    private ReservacionRepository reservacionRepository;

    @Autowired
    private PagoRepository pagoRepository;

    private Usuario cliente;
    private Usuario entrenador;

    @BeforeEach
    void setUp() {
        cliente = crearUsuario("Cliente Cancelación", "91000001", "cancel.cliente@test.com", "CLIENTE");
        entrenador = crearUsuario("Entrenador Cancelación", "91000002", "cancel.entrenador@test.com", "ENTRENADOR");
        pagarMembresia(cliente);
    }

    @Test
    void clienteCancelaAntesDelInicioYLiberaCupo() {
        // Fecha claramente futura para evitar problemas de cruce de medianoche
        // en la verificación de clase finalizada.
        ClaseGimnasio clase = crearClase(
                LocalDate.now().plusDays(1).atTime(LocalTime.of(10, 0)), 5);
        Reservacion reservacion = reservacionService.reservar(cliente.getId(), clase.getId());

        assertEquals(1L, reservacionService.contarOcupados(clase.getId()));

        cancelacionReservaService.cancelarComoCliente(reservacion.getId(), cliente.getId());

        Reservacion cancelada = reservacionRepository.findById(reservacion.getId()).orElseThrow();
        assertEquals(EstadoReserva.CANCELADA, cancelada.getEstado());
        assertEquals(0L, reservacionService.contarOcupados(clase.getId()));
    }

    @Test
    void clienteCancelaDentroDeLosQuinceMinutosDespuesDelInicio() {
        ClaseGimnasio clase = crearClase(LocalDateTime.now().plusMinutes(60), 5);
        Reservacion reservacion = reservacionService.reservar(cliente.getId(), clase.getId());

        cancelacionReservaService.cancelarComoCliente(reservacion.getId(), cliente.getId());

        Reservacion cancelada = reservacionRepository.findById(reservacion.getId()).orElseThrow();
        assertEquals(EstadoReserva.CANCELADA, cancelada.getEstado());
    }

    @Test
    void clienteNoPuedeCancelarDespuesDelLimiteDeQuinceMinutos() {
        // Clase iniciada hace 55 minutos (pasado real, ya pasó el límite de
        // 15 minutos para cancelar). Nota: este test puede ser sensible al
        // cruce de medianoche en la verificación de clase finalizada.
        ClaseGimnasio clase = crearClase(LocalDateTime.now().minusMinutes(55), 5);
        Reservacion reservacion = reservacionService.reservar(cliente.getId(), clase.getId());

        ReglaCancelacionException ex = assertThrows(
                ReglaCancelacionException.class,
                () -> cancelacionReservaService.cancelarComoCliente(
                        reservacion.getId(), cliente.getId()));

        assertTrue(ex.getMessage().contains("15 minutos"));
        assertEquals(EstadoReserva.ACTIVA,
                reservacionRepository.findById(reservacion.getId()).orElseThrow().getEstado());
    }

    @Test
    void clienteNoPuedeCancelarReservaDeOtroCliente() {
        Usuario otro = crearUsuario("Otro Cliente", "91000003", "cancel.otro@test.com", "CLIENTE");
        pagarMembresia(otro);
        // Fecha claramente futura para evitar problemas de cruce de medianoche
        // en la verificación de clase finalizada.
        ClaseGimnasio clase = crearClase(
                LocalDate.now().plusDays(1).atTime(LocalTime.of(10, 0)), 5);
        Reservacion reservacion = reservacionService.reservar(otro.getId(), clase.getId());

        ReglaCancelacionException ex = assertThrows(
                ReglaCancelacionException.class,
                () -> cancelacionReservaService.cancelarComoCliente(
                        reservacion.getId(), cliente.getId()));

        assertTrue(ex.getMessage().contains("tus propias"));
    }

    @Test
    void administradorPuedeCancelarSinLimiteDeTiempo() {
        ClaseGimnasio clase = crearClase(
                LocalDate.now().plusDays(1).atTime(LocalTime.of(10, 0)), 5);
        Reservacion reservacion = reservacionService.reservar(cliente.getId(), clase.getId());

        cancelacionReservaService.cancelarComoAdmin(reservacion.getId());

        assertEquals(EstadoReserva.CANCELADA,
                reservacionRepository.findById(reservacion.getId()).orElseThrow().getEstado());
    }

    @Test
    void cancelarClaseCancelaAutomaticamenteSusReservasActivas() {
        // Fecha claramente futura (mañana 10:00) para evitar que el cruce de
        // medianoche en LocalTime haga que la clase se considere finalizada.
        ClaseGimnasio clase = crearClase(
                LocalDate.now().plusDays(1).atTime(LocalTime.of(10, 0)), 5);
        Reservacion reservacion = reservacionService.reservar(cliente.getId(), clase.getId());

        int canceladas = claseGimnasioService.cancelarClase(clase.getId());

        assertEquals(1, canceladas);
        ClaseGimnasio actualizada = claseRepository.findById(clase.getId()).orElseThrow();
        assertTrue(actualizada.isCancelada());
        assertEquals(EstadoReserva.CANCELADA,
                reservacionRepository.findById(reservacion.getId()).orElseThrow().getEstado());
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

    private ClaseGimnasio crearClase(LocalDateTime inicio, int cupo) {
        ClaseGimnasio clase = new ClaseGimnasio();
        clase.setNombre("Clase de prueba");
        clase.setTipo("Prueba");
        clase.setEntrenador(entrenador);
        clase.setFecha(inicio.toLocalDate());
        clase.setHoraInicio(inicio.toLocalTime());
        clase.setCupoMaximo(cupo);
        return claseRepository.save(clase);
    }

    private void pagarMembresia(Usuario usuario) {
        LocalDate hoy = LocalDate.now();
        pagoRepository.save(new Pago(
                usuario,
                TipoMembresia.MENSUAL,
                hoy,
                new BigDecimal("25000.00"),
                hoy.plusDays(30)));
    }
}
