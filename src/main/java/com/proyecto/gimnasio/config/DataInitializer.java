package com.proyecto.gimnasio.config;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.proyecto.gimnasio.model.Pago;
import com.proyecto.gimnasio.model.Usuario;
import com.proyecto.gimnasio.repository.UsuarioRepository;
import com.proyecto.gimnasio.service.PagoService;
import com.proyecto.gimnasio.service.UsuarioService;

@Configuration
public class DataInitializer {

    @Bean
    CommandLineRunner cargarUsuarios(
            UsuarioRepository repo,
            UsuarioService service,
            PagoService pagoService) {

        return args -> {

            if (repo.count() == 0) {

                // Administrador
                service.crear(new Usuario(
                        "Administrador",
                        "101010101",
                        "admin@gimnasio.com",
                        "admin123",
                        "ADMIN",
                        "88888888",
                        true));

                // Cliente con membresía vigente
                Usuario maria = service.crear(new Usuario(
                        "Maria",
                        "202020202",
                        "maria@gimnasio.com",
                        "maria123",
                        "CLIENTE",
                        "77777777",
                        true));

                // Cliente con membresía vencida
                Usuario juan = service.crear(new Usuario(
                        "Juan",
                        "303030303",
                        "juan@gimnasio.com",
                        "juan123",
                        "CLIENTE",
                        "66666666",
                        true));

                // Cliente sin pagos registrados
                service.crear(new Usuario(
                        "Ana",
                        "404040404",
                        "ana@gimnasio.com",
                        "ana123",
                        "CLIENTE",
                        "55555555",
                        true));

                // Entrenador
                service.crear(new Usuario(
                        "Carlos",
                        "505050505",
                        "carlos@gimnasio.com",
                        "carlos123",
                        "ENTRENADOR",
                        "44444444",
                        true));

                LocalDate hoy = LocalDate.now();

                // Pago anterior de Maria
                pagoService.registrar(new Pago(
                        maria,
                        hoy.minusDays(35),
                        new BigDecimal("25000.00"),
                        hoy.minusDays(5)));

                // Pago vigente de Maria
                pagoService.registrar(new Pago(
                        maria,
                        hoy.minusDays(5),
                        new BigDecimal("25000.00"),
                        hoy.plusDays(25)));

                // Pago vencido de Juan
                pagoService.registrar(new Pago(
                        juan,
                        hoy.minusDays(40),
                        new BigDecimal("25000.00"),
                        hoy.minusDays(10)));
            }
        };
    }
}