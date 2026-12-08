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
import com.proyecto.gimnasio.model.Usuario;
import com.proyecto.gimnasio.repository.ClaseGimnasioRepository;
import com.proyecto.gimnasio.repository.PagoRepository;
import com.proyecto.gimnasio.repository.ReservacionRepository;
import com.proyecto.gimnasio.repository.UsuarioRepository;
import com.proyecto.gimnasio.service.PagoService;
import com.proyecto.gimnasio.service.UsuarioService;

@Configuration
@ConditionalOnProperty(
        name = "app.data.init.enabled",
        havingValue = "true",
        matchIfMissing = true)
public class DataInitializer {

    private static final BigDecimal MONTO_MEMBRESIA = new BigDecimal("25000.00");

    /**
     * Si es true, en cada arranque se restaura el estado inicial de la demo
     * (pagos de Juan, reservas de Maria y clases canceladas). Se puede desactivar
     * con {@code app.data.reset-demo=false} cuando se quiera conservar el avance
     * de una demostración entre reinicios.
     */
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
            JdbcTemplate jdbcTemplate) {

        return args -> {

            migrarEstadosLegacy(jdbcTemplate);

            LocalDate hoy = LocalDate.now();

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
            asegurarPagoAlDia(pagoService, maria, hoy);
            asegurarPagoAlDia(pagoService, pedro, hoy);

            if (resetDemo) {
                // Deja a Juan nuevamente moroso para poder repetir C1 y C2.
                reiniciarPagoVencido(pagoService, pagoRepository, juan, hoy);
            } else {
                asegurarPagoVencido(pagoService, juan, hoy);
            }

            // Clases y reservas de demostración. Se aseguran por nombre para que
            // existan aunque la base ya contenga otras clases, sin duplicarlas.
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
            PagoService pagoService, Usuario usuario, LocalDate hoy) {

        if (pagoService.estaAlDia(usuario.getId())) {
            return;
        }

        // Si nunca tuvo pagos, se deja un historial con un pago anterior.
        if (pagoService.listarPorCliente(usuario.getId()).isEmpty()) {
            pagoService.registrar(new Pago(
                    usuario,
                    hoy.minusDays(35),
                    MONTO_MEMBRESIA,
                    hoy.minusDays(5)));
        }

        pagoService.registrar(new Pago(
                usuario,
                hoy.minusDays(5),
                MONTO_MEMBRESIA,
                hoy.plusDays(25)));
    }

    private void asegurarPagoVencido(
            PagoService pagoService, Usuario usuario, LocalDate hoy) {

        if (!pagoService.listarPorCliente(usuario.getId()).isEmpty()) {
            return;
        }

        pagoService.registrar(new Pago(
                usuario,
                hoy.minusDays(40),
                MONTO_MEMBRESIA,
                hoy.minusDays(10)));
    }

    /**
     * Borra el historial de pagos del cliente de demo y deja uno vencido. Así,
     * después de ejecutar C2 (registrar pago a Juan), un reinicio restaura el
     * estado moroso necesario para repetir C1 y C2.
     */
    private void reiniciarPagoVencido(
            PagoService pagoService,
            PagoRepository pagoRepository,
            Usuario usuario,
            LocalDate hoy) {

        pagoRepository.deleteAll(pagoService.listarPorCliente(usuario.getId()));

        pagoService.registrar(new Pago(
                usuario,
                hoy.minusDays(40),
                MONTO_MEMBRESIA,
                hoy.minusDays(10)));
    }

    /**
     * Asegura las clases y reservas pensadas para demostrar los casos C1-C8.
     * Las clases se identifican por nombre y se refresca su programación en cada
     * arranque para que sigan siendo útiles en la demo. Si {@code resetDemo} está
     * activo, se eliminan las reservas de los clientes de demo y se recrean las
     * reservas canónicas, restaurando el punto de partida de la demostración.
     */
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

        // C1/C2: clase con cupo disponible para matrícula normal.
        asegurarClase(claseRepository, "Yoga Suave", "Relajación", carlos,
                hoy.plusDays(1), LocalTime.of(9, 0), 10);

        // C3: clase llena (cupo 1) ocupada por Maria.
        ClaseGimnasio spinning = asegurarClase(claseRepository, "Spinning", "Cardio", carlos,
                hoy.plusDays(2), LocalTime.of(10, 0), 1);

        // C4: clases ya finalizadas.
        asegurarClase(claseRepository, "Body Pump", "Fuerza", carlos,
                hoy.minusDays(1), LocalTime.of(8, 0), 10);
        asegurarClase(claseRepository, "Zumba", "Cardio", laura,
                hoy.minusDays(2), LocalTime.of(17, 0), 12);
        asegurarClase(claseRepository, "Boxeo", "Funcional", carlos,
                hoy.minusDays(3), LocalTime.of(19, 0), 10);

        // C5: dos clases con horarios traslapados. Maria ya tiene CrossFit A.
        ClaseGimnasio crossFitA = asegurarClase(claseRepository, "CrossFit A", "Fuerza", carlos,
                hoy.plusDays(3), LocalTime.of(18, 0), 10);
        // CrossFit B se asigna a otra entrenadora para no duplicar el horario de
        // Carlos; el traslape que se demuestra en C5 es del cliente, no del entrenador.
        asegurarClase(claseRepository, "CrossFit B", "Fuerza", laura,
                hoy.plusDays(3), LocalTime.of(18, 30), 10);

        // C6: clase futura con reserva de Maria para cancelar antes del límite.
        ClaseGimnasio pilates = asegurarClase(claseRepository, "Pilates", "Flexibilidad", carlos,
                hoy.plusDays(1), LocalTime.of(11, 0), 10);

        // C7: clase que ya comenzó hace 20 minutos (pasado el límite de 15 min).
        LocalDateTime inicioFuncional = ahora.minusMinutes(20);
        ClaseGimnasio funcional = asegurarClase(claseRepository, "Funcional", "Funcional", carlos,
                inicioFuncional.toLocalDate(), inicioFuncional.toLocalTime(), 10);

        // C8: reserva de Maria que el administrador cancelará durante la demo.
        ClaseGimnasio meditacion = asegurarClase(claseRepository, "Meditación", "Relajación", carlos,
                hoy.plusDays(4), LocalTime.of(16, 0), 10);

        if (resetDemo) {
            // Elimina reservas dejadas por ejecuciones anteriores de la demo
            // (por ejemplo, la matrícula de Juan en C2) y las reservas canceladas
            // en C6/C8, para restaurar el estado inicial.
            for (Usuario cliente : List.of(maria, pedro, juan, ana)) {
                reservacionRepository.deleteAll(
                        reservacionRepository.findByClienteId(cliente.getId()));
            }
        }

        reservarDePrueba(reservacionRepository, maria, spinning);   // C3 clase llena
        reservarDePrueba(reservacionRepository, maria, crossFitA);  // C5 primer horario
        reservarDePrueba(reservacionRepository, maria, pilates);    // C6 cancelar antes del límite
        reservarDePrueba(reservacionRepository, maria, funcional);  // C7 cancelar después del límite
        reservarDePrueba(reservacionRepository, maria, meditacion); // C8 cancelación por admin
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

    /**
     * Normaliza estados de reservaciones creados antes de introducir el enum
     * EstadoReserva. Se ejecuta después de que Hibernate actualiza el esquema.
     */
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
            // En una base nueva las tablas se crean vacías; no hay nada que migrar.
        }
    }
}

