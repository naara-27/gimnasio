/*
* Universidad Central
* Curso: Programación de Lenguajes de Cuarta Generación
* Proyecto: Sistema de Reserva de Clases de Gimnasio
* Integrantes: Andrés Esteban Gómez Rojas (119140351), Asly Tatiana Rodriguez Murillo (208500681), Naara Taborda Herrera(118300188)
* Archivo: DataInitializer.java
* Descripción: Inicializa los datos y escenarios de demostración del sistema.
* Fecha: 15/12/2026
*/
package com.proyecto.gimnasio.config;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;

import com.proyecto.gimnasio.model.ClaseGimnasio;
import com.proyecto.gimnasio.model.EstadoReserva;
import com.proyecto.gimnasio.model.Pago;
import com.proyecto.gimnasio.model.Reservacion;
import com.proyecto.gimnasio.model.TarifaMembresia;
import com.proyecto.gimnasio.model.TipoMembresia;
import com.proyecto.gimnasio.model.Usuario;
import com.proyecto.gimnasio.repository.ClaseGimnasioRepository;
import com.proyecto.gimnasio.repository.PagoRepository;
import com.proyecto.gimnasio.repository.ReservacionRepository;
import com.proyecto.gimnasio.repository.TarifaMembresiaRepository;
import com.proyecto.gimnasio.repository.UsuarioRepository;
import com.proyecto.gimnasio.service.PagoService;
import com.proyecto.gimnasio.service.UsuarioService;

/**
 * Inicializa los datos y escenarios de demostración del sistema.
 */
@Configuration
@ConditionalOnProperty(name = "app.data.init.enabled", havingValue = "true", matchIfMissing = true)
public class DataInitializer {

        private static final BigDecimal MONTO_MEMBRESIA = new BigDecimal("25000.00");

        @Value("${app.data.reset-demo:true}")
        private boolean resetDemo;

        @Bean
        CommandLineRunner cargarDatosIniciales(
                        UsuarioRepository repo,
                        UsuarioService service,
                        PagoService pagoService,
                        ClaseGimnasioRepository claseRepository,
                        ReservacionRepository reservacionRepository,
                        PagoRepository pagoRepository,
                        TarifaMembresiaRepository tarifaRepository,
                        JdbcTemplate jdbcTemplate) {

                return args -> {

                        migrarEstadosLegacy(jdbcTemplate);

                        LocalDate hoy = LocalDate.now();

                        // Inicializar las tarifas sin modificar los precios existentes.
                        cargarTarifasIniciales(tarifaRepository);

                        // Usuarios base: se crean solo si no existen (idempotente).
                        asegurarUsuario(repo, service,
                                        "Administrador", "101010101", "admin@gimnasio.com", "admin123",
                                        "ADMIN", "88888888");

                        Usuario maria = asegurarUsuario(repo, service,
                                        "Maria", "202020202", "maria@gimnasio.com", "maria123",
                                        "CLIENTE", "77777777");

                        Usuario pedro = asegurarUsuario(repo, service,
                                        "Pedro", "606060606", "pedro@gimnasio.com", "pedro123",
                                        "CLIENTE", "33333333");

                        Usuario juan = asegurarUsuario(repo, service,
                                        "Juan", "303030303", "juan@gimnasio.com", "juan123",
                                        "CLIENTE", "66666666");

                        Usuario ana = asegurarUsuario(repo, service,
                                        "Ana", "404040404", "ana@gimnasio.com", "ana123",
                                        "CLIENTE", "55555555");

                        Usuario carlos = asegurarUsuario(repo, service,
                                        "Carlos", "505050505", "carlos@gimnasio.com", "carlos123",
                                        "ENTRENADOR", "44444444");

                        Usuario laura = asegurarUsuario(repo, service,
                                        "Laura", "707070707", "laura@gimnasio.com", "laura123",
                                        "ENTRENADOR", "22222222");

                        // Pagos: garantizan los estados de morosidad usados en la demo.
                        asegurarPagoAlDia(pagoService, pagoRepository, maria, hoy);
                        asegurarPagoAlDia(pagoService, pagoRepository, pedro, hoy);

                        if (resetDemo) {
                                // Deja a Juan nuevamente moroso para poder repetir.
                                reiniciarPagoVencido(pagoService, pagoRepository, juan, hoy);
                        } else {
                                asegurarPagoVencido(pagoService, pagoRepository, juan, hoy);
                        }

                        // Clases y reservas de demostración.
                        cargarClasesYReservasDePrueba(
                                        maria,
                                        pedro,
                                        juan,
                                        ana,
                                        carlos,
                                        laura,
                                        claseRepository,
                                        reservacionRepository);
                };
        }

        // Carga los precios iniciales de las cuatro membresías.
        private void cargarTarifasIniciales(
                        TarifaMembresiaRepository repository) {

                asegurarTarifa(repository, TipoMembresia.DIARIA,
                                new BigDecimal("3000.00"));

                asegurarTarifa(repository, TipoMembresia.MENSUAL,
                                new BigDecimal("25000.00"));

                asegurarTarifa(repository, TipoMembresia.TRIMESTRAL,
                                new BigDecimal("65000.00"));

                asegurarTarifa(repository, TipoMembresia.ANUAL,
                                new BigDecimal("240000.00"));
        }

        // Evita sobrescribir las tarifas modificadas por el administrador.
        private void asegurarTarifa(
                        TarifaMembresiaRepository repository,
                        TipoMembresia tipo,
                        BigDecimal monto) {

                if (!repository.existsByTipo(tipo)) {
                        repository.save(new TarifaMembresia(tipo, monto));
                }
        }

        private Usuario asegurarUsuario(
                        UsuarioRepository repo,
                        UsuarioService service,
                        String nombre,
                        String cedula,
                        String email,
                        String password,
                        String rol,
                        String telefono) {

                return repo.findByEmail(email)
                                .orElseGet(() -> service.crear(new Usuario(
                                                nombre, cedula, email, password, rol, telefono, true)));
        }

        private void asegurarPagoAlDia(
                        PagoService pagoService,
                        PagoRepository pagoRepository,
                        Usuario usuario,
                        LocalDate hoy) {

                if (pagoService.estaAlDia(usuario.getId())) {
                        return;
                }

                // Los pagos históricos de prueba requieren fechas anteriores.
                if (pagoService.listarPorCliente(usuario.getId()).isEmpty()) {

                        LocalDate fechaAnterior = hoy.minusMonths(1).minusDays(5);

                        pagoRepository.save(new Pago(
                                        usuario,
                                        TipoMembresia.MENSUAL,
                                        fechaAnterior,
                                        MONTO_MEMBRESIA,
                                        fechaAnterior.plusMonths(1)));
                }

                LocalDate fechaPago = hoy.minusDays(5);

                pagoRepository.save(new Pago(
                                usuario,
                                TipoMembresia.MENSUAL,
                                fechaPago,
                                MONTO_MEMBRESIA,
                                fechaPago.plusMonths(1)));
        }

        private void asegurarPagoVencido(
                        PagoService pagoService,
                        PagoRepository pagoRepository,
                        Usuario usuario,
                        LocalDate hoy) {

                if (!pagoService.listarPorCliente(usuario.getId()).isEmpty()) {
                        return;
                }

                LocalDate fechaPago = hoy.minusMonths(1).minusDays(10);

                pagoRepository.save(new Pago(
                                usuario,
                                TipoMembresia.MENSUAL,
                                fechaPago,
                                MONTO_MEMBRESIA,
                                fechaPago.plusMonths(1)));
        }

        private void reiniciarPagoVencido(
                        PagoService pagoService,
                        PagoRepository pagoRepository,
                        Usuario usuario,
                        LocalDate hoy) {

                pagoRepository.deleteAll(pagoService.listarPorCliente(usuario.getId()));

                asegurarPagoVencido(
                                pagoService,
                                pagoRepository,
                                usuario,
                                hoy);
        }

        private void cargarClasesYReservasDePrueba(
                        Usuario maria,
                        Usuario pedro,
                        Usuario juan,
                        Usuario ana,
                        Usuario carlos,
                        Usuario laura,
                        ClaseGimnasioRepository claseRepository,
                        ReservacionRepository reservacionRepository) {

                LocalDate hoy = LocalDate.now();
                LocalDateTime ahora = LocalDateTime.now();

                // Clase con cupo disponible para matrícula normal.
                asegurarClase(claseRepository, "Yoga Suave", "Relajación", carlos,
                                hoy.plusDays(1), LocalTime.of(9, 0), 10);

                // Clase llena (cupo 1) ocupada por Maria.
                ClaseGimnasio spinning = asegurarClase(claseRepository, "Spinning", "Cardio", carlos,
                                hoy.plusDays(2), LocalTime.of(10, 0), 1);

                // Clases ya finalizadas.
                asegurarClase(claseRepository, "Body Pump", "Fuerza", carlos,
                                hoy.minusDays(1), LocalTime.of(8, 0), 10);
                asegurarClase(claseRepository, "Zumba", "Cardio", laura,
                                hoy.minusDays(2), LocalTime.of(17, 0), 12);
                asegurarClase(claseRepository, "Boxeo", "Funcional", carlos,
                                hoy.minusDays(3), LocalTime.of(19, 0), 10);

                // Clases con horarios traslapados. Maria ya tiene CrossFit A.
                ClaseGimnasio crossFitA = asegurarClase(claseRepository, "CrossFit A", "Fuerza", carlos,
                                hoy.plusDays(3), LocalTime.of(18, 0), 10);
                asegurarClase(claseRepository, "CrossFit B", "Fuerza", laura,
                                hoy.plusDays(3), LocalTime.of(18, 30), 10);
                ClaseGimnasio pilates = asegurarClase(claseRepository, "Pilates", "Flexibilidad", carlos,
                                hoy.plusDays(1), LocalTime.of(11, 0), 10);
                LocalDateTime inicioFuncional = ahora.minusMinutes(20);
                ClaseGimnasio funcional = asegurarClase(claseRepository, "Funcional", "Funcional", carlos,
                                inicioFuncional.toLocalDate(), inicioFuncional.toLocalTime(), 10);
                ClaseGimnasio meditacion = asegurarClase(claseRepository, "Meditación", "Relajación", carlos,
                                hoy.plusDays(4), LocalTime.of(16, 0), 10);

                if (resetDemo) {
                        for (Usuario cliente : List.of(maria, pedro, juan, ana)) {
                                reservacionRepository.deleteAll(
                                                reservacionRepository.findByClienteId(cliente.getId()));
                        }
                }

                reservarDePrueba(reservacionRepository, maria, spinning);
                reservarDePrueba(reservacionRepository, maria, crossFitA);
                reservarDePrueba(reservacionRepository, maria, pilates);
                reservarDePrueba(reservacionRepository, maria, funcional);
                reservarDePrueba(reservacionRepository, maria, meditacion);
        }

        private ClaseGimnasio asegurarClase(
                        ClaseGimnasioRepository repository,
                        String nombre,
                        String tipo,
                        Usuario entrenador,
                        LocalDate fecha,
                        LocalTime horaInicio,
                        int cupoMaximo) {

                ClaseGimnasio clase = repository.findAll().stream()
                                .filter(c -> c.getNombre() != null
                                                && c.getNombre().trim().equalsIgnoreCase(nombre))
                                .findFirst()
                                .orElseGet(ClaseGimnasio::new);

                clase.setNombre(nombre);
                clase.setTipo(tipo);
                clase.setEntrenador(entrenador);
                clase.setFecha(fecha);
                clase.setHoraInicio(horaInicio);
                clase.setCupoMaximo(cupoMaximo);

                if (resetDemo) {
                        clase.setCancelada(false);
                }

                return repository.save(clase);
        }

        private void reservarDePrueba(
                        ReservacionRepository repository,
                        Usuario cliente,
                        ClaseGimnasio clase) {

                if (repository.existsByClienteIdAndClaseId(cliente.getId(), clase.getId())) {
                        return;
                }

                Reservacion reservacion = new Reservacion();
                reservacion.setCliente(cliente);
                reservacion.setClase(clase);
                reservacion.setEstado(EstadoReserva.ACTIVA);
                repository.save(reservacion);
        }

        private void migrarEstadosLegacy(JdbcTemplate jdbcTemplate) {
                try {
                        jdbcTemplate.update(
                                        "UPDATE reservaciones SET estado = 'ACTIVA' "
                                                        + "WHERE UPPER(estado) IN ('CONFIRMADA', 'ACTIVA')");

                        jdbcTemplate.update(
                                        "UPDATE reservaciones SET estado = 'CANCELADA' "
                                                        + "WHERE UPPER(estado) LIKE 'CANCELADA%'");

                        jdbcTemplate.update(
                                        "UPDATE reservaciones SET estado = 'ACTIVA' "
                                                        + "WHERE estado IS NULL OR UPPER(estado) NOT IN ('ACTIVA', 'CANCELADA')");

                        jdbcTemplate.update(
                                        "UPDATE clases SET cancelada = FALSE WHERE cancelada IS NULL");
                } catch (DataAccessException ex) {
                }
        }
}