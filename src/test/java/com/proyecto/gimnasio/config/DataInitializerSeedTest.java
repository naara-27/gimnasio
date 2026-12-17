
/*
* Universidad Central
* Curso: Programación de Lenguajes de Cuarta Generación
* Proyecto: Sistema de Reserva de Clases de Gimnasio
* Integrantes: Andrés Esteban Gómez Rojas (119140351), Asly Tatiana Rodriguez Murillo (208500681), Naara Taborda Herrera (118300188)
* Archivo: DataInitializerSeedTest.java
* Descripción: Prueba de inicialización de datos y escenarios de demostración.
* Fecha: 15/12/2026
*/
package com.proyecto.gimnasio.config;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import com.proyecto.gimnasio.model.ClaseGimnasio;
import com.proyecto.gimnasio.model.EstadoReserva;
import com.proyecto.gimnasio.repository.ClaseGimnasioRepository;
import com.proyecto.gimnasio.repository.ReservacionRepository;
import com.proyecto.gimnasio.repository.UsuarioRepository;

/**
 * Clase de pruebas que verifica la inicialización de usuarios, clases
 * y reservaciones necesarios para los escenarios de demostración C1 a C8.
 * Utiliza una base de datos H2 en memoria.
 */
@SpringBootTest(properties = {
        "app.data.init.enabled=true",
        "spring.datasource.url=jdbc:h2:mem:seed-test;DB_CLOSE_DELAY=-1",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class DataInitializerSeedTest {

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private ClaseGimnasioRepository claseRepository;

    @Autowired
    private ReservacionRepository reservacionRepository;

    @Test
    void siembraUsuariosClasesYReservasParaLosCasosC1aC8() {
        // Usuarios base: admin, maria, pedro, juan, ana y carlos.
        assertTrue(usuarioRepository.count() >= 6);
        assertTrue(usuarioRepository.findByEmail("admin@gimnasio.com").isPresent());
        assertTrue(usuarioRepository.findByEmail("maria@gimnasio.com").isPresent());
        assertTrue(usuarioRepository.findByEmail("carlos@gimnasio.com").isPresent());

        // Ocho clases preparadas para los casos.
        List<ClaseGimnasio> clases = claseRepository.findAll();
        assertTrue(clases.size() >= 8);

        // Una clase ya finalizada (C4).
        assertTrue(clases.stream().anyMatch(c -> c.getFecha().isBefore(LocalDate.now())));

        // Clase llena (C3): cupo 1 con una reserva activa.
        ClaseGimnasio spinning = clases.stream()
                .filter(c -> "Spinning".equals(c.getNombre()))
                .findFirst()
                .orElseThrow();
        assertEquals(1, spinning.getCupoMaximo());
        assertEquals(1L, reservacionRepository.contarActivasPorClase(spinning.getId()));

        // Reservas activas precargadas para C5, C6, C7 y C8.
        assertTrue(reservacionRepository.count() >= 5);
        assertEquals(5L, reservacionRepository.findAll().stream()
                .filter(r -> r.getEstado() == EstadoReserva.ACTIVA)
                .count());
    }
}
