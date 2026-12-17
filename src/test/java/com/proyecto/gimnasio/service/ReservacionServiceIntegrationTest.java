
/*
* Universidad Central
* Curso: Programación de Lenguajes de Cuarta Generación
* Proyecto: Sistema de Reserva de Clases de Gimnasio
* Integrantes: Andrés Esteban Gómez Rojas (119140351), Asly Tatiana Rodriguez Murillo (208500681), Naara Taborda Herrera (118300188)
* Archivo: ReservacionServiceIntegrationTest.java
* Descripción: Prueba de integración del servicio de reservación.
* Fecha: 15/12/2026
*/
package com.proyecto.gimnasio.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import com.proyecto.gimnasio.exception.ReglaReservaException;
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
 * Clase de pruebas de integración que verifica las reglas de negocio
 * del servicio de reservación, incluyendo la vigencia de la membresía,
 * la disponibilidad de cupos, el estado de las clases, las reservas
 * duplicadas y los traslapes de horarios.
 */
@SpringBootTest
@Transactional
class ReservacionServiceIntegrationTest {

    @Autowired
    private ReservacionService service;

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
        cliente = crearUsuario("Cliente Prueba", "90000001", "cliente.prueba@test.com", "CLIENTE");
        entrenador = crearUsuario("Entrenador Prueba", "90000002", "entrenador.prueba@test.com", "ENTRENADOR");
    }

    @Test
    void rechazaMatriculaDeClienteMoroso() {
        ClaseGimnasio clase = crearClase(
                LocalDate.now().plusDays(1), LocalTime.of(10, 0), 5);

        ReglaReservaException ex = assertThrows(
                ReglaReservaException.class,
                () -> service.reservar(cliente.getId(), clase.getId()));

        assertTrue(ex.getMessage().contains("membresía"));
    }

    @Test
    void rechazaMatriculaCuandoLaClaseEstaLlena() {
        Usuario otroCliente = crearUsuario(
                "Otro Cliente", "90000003", "otro.cliente@test.com", "CLIENTE");
        ClaseGimnasio clase = crearClase(
                LocalDate.now().plusDays(1), LocalTime.of(10, 0), 1);

        crearReservacion(otroCliente, clase, EstadoReserva.ACTIVA);
        pagarMembresia(cliente);

        ReglaReservaException ex = assertThrows(
                ReglaReservaException.class,
                () -> service.reservar(cliente.getId(), clase.getId()));

        assertTrue(ex.getMessage().contains("cupo"));
    }

    @Test
    void rechazaMatriculaEnClaseCancelada() {
        ClaseGimnasio clase = crearClase(
                LocalDate.now().plusDays(1), LocalTime.of(10, 0), 5);
        clase.setCancelada(true);
        claseRepository.save(clase);
        pagarMembresia(cliente);

        ReglaReservaException ex = assertThrows(
                ReglaReservaException.class,
                () -> service.reservar(cliente.getId(), clase.getId()));

        assertTrue(ex.getMessage().contains("cancelada"));
    }

    @Test
    void rechazaMatriculaEnClaseFinalizada() {
        ClaseGimnasio clase = crearClase(
                LocalDate.now().minusDays(1), LocalTime.of(10, 0), 5);
        pagarMembresia(cliente);

        ReglaReservaException ex = assertThrows(
                ReglaReservaException.class,
                () -> service.reservar(cliente.getId(), clase.getId()));

        assertTrue(ex.getMessage().contains("finalizó"));
    }

    @Test
    void rechazaDuplicadoEnLaMismaClase() {
        ClaseGimnasio clase = crearClase(
                LocalDate.now().plusDays(1), LocalTime.of(10, 0), 5);
        pagarMembresia(cliente);

        service.reservar(cliente.getId(), clase.getId());

        ReglaReservaException ex = assertThrows(
                ReglaReservaException.class,
                () -> service.reservar(cliente.getId(), clase.getId()));

        assertTrue(ex.getMessage().contains("reserva activa en esta clase"));
    }

    @Test
    void rechazaTraslapeDeHorario() {
        ClaseGimnasio primera = crearClase(
                LocalDate.now().plusDays(1), LocalTime.of(10, 0), 5);
        ClaseGimnasio segunda = crearClase(
                LocalDate.now().plusDays(1), LocalTime.of(10, 30), 5);
        pagarMembresia(cliente);

        service.reservar(cliente.getId(), primera.getId());

        ReglaReservaException ex = assertThrows(
                ReglaReservaException.class,
                () -> service.reservar(cliente.getId(), segunda.getId()));

        assertTrue(ex.getMessage().contains("traslapa"));
    }

    @Test
    void registraReservaActivaCuandoCumpleTodasLasReglas() {
        ClaseGimnasio clase = crearClase(
                LocalDate.now().plusDays(1), LocalTime.of(10, 0), 5);
        pagarMembresia(cliente);

        Reservacion reservacion = service.reservar(cliente.getId(), clase.getId());

        assertEquals(EstadoReserva.ACTIVA, reservacion.getEstado());
        assertEquals(cliente.getId(), reservacion.getCliente().getId());
        assertEquals(clase.getId(), reservacion.getClase().getId());
    }

    @Test
    void laOfertaIncluyeClasesLlenasPeroNoLasMarcaReservables() {
        Usuario otroCliente = crearUsuario(
                "Otro Cliente Oferta", "90000004", "otro.oferta@test.com", "CLIENTE");
        ClaseGimnasio clase = crearClase(
                LocalDate.now().plusDays(1), LocalTime.of(12, 0), 1);

        crearReservacion(otroCliente, clase, EstadoReserva.ACTIVA);

        assertTrue(service.esVisibleEnOferta(clase));
        assertFalse(service.esReservable(clase));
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

    private ClaseGimnasio crearClase(LocalDate fecha, LocalTime horaInicio, int cupo) {
        ClaseGimnasio clase = new ClaseGimnasio();
        clase.setNombre("Clase de prueba");
        clase.setTipo("Prueba");
        clase.setEntrenador(entrenador);
        clase.setFecha(fecha);
        clase.setHoraInicio(horaInicio);
        clase.setCupoMaximo(cupo);
        return claseRepository.save(clase);
    }

    private Reservacion crearReservacion(
            Usuario usuario, ClaseGimnasio clase, EstadoReserva estado) {
        Reservacion reservacion = new Reservacion();
        reservacion.setCliente(usuario);
        reservacion.setClase(clase);
        reservacion.setEstado(estado);
        return reservacionRepository.save(reservacion);
    }

    private void pagarMembresia(Usuario usuario) {
        LocalDate hoy = LocalDate.now();
        pagoRepository.save(new Pago(
                usuario, TipoMembresia.MENSUAL,
                hoy,
                new BigDecimal("25000.00"),
                hoy.plusDays(30)));
    }
}
