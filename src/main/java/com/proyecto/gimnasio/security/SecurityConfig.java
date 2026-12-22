/*
* Universidad Central
* Curso: Programación de Lenguajes de Cuarta Generación
* Proyecto: Sistema de Reserva de Clases de Gimnasio
* Integrantes: Andrés Esteban Gómez Rojas (119140351), Asly Tatiana Rodriguez Murillo (208500681), Naara Taborda Herrera(118300188)
* Archivo: SecurityConfig.java
* Descripción: Configura la seguridad y los permisos de acceso del sistema.
* Fecha: 15/12/2026
*/
package com.proyecto.gimnasio.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Configura la seguridad y los permisos de acceso del sistema.
 */
@Configuration
public class SecurityConfig {

        @Value("${app.security.enabled:true}")
        private boolean securityEnabled;

        @Bean
        public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {

                if (!securityEnabled) {
                        http
                                        .authorizeHttpRequests(auth -> auth.anyRequest().permitAll())
                                        .csrf(csrf -> csrf.disable())
                                        .headers(h -> h.frameOptions(f -> f.sameOrigin()));

                        return http.build();
                }

                http
                                .authorizeHttpRequests(auth -> auth

                                                // Acceso público
                                                .requestMatchers("/login", "/error", "/h2-console/**",
                                                                "/recuperar-password", "/usuarios/recuperar-password",
                                                                "/reset-password", "/usuarios/reset-password",
                                                                "/css/**", "/js/**", "/images/**")
                                                .permitAll()

                                                // Módulo 5: Cancelación de clases (entrenador y administrador)
                                                .requestMatchers("/clases/*/cancelar")
                                                .hasAnyRole("ADMIN", "ENTRENADOR")

                                                // Módulo 5: Monitoreo de reservas (administrador y entrenador)
                                                .requestMatchers(
                                                                "/monitoreo/reservas",
                                                                "/monitoreo/reservas/**")
                                                .hasAnyRole("ADMIN", "ENTRENADOR")

                                                // Módulo 5: Cancelación administrativa sin límite de 15 min
                                                .requestMatchers("/admin/reservas/**")
                                                .hasRole("ADMIN")

                                                // Módulo 5: Reservas activas, historial propio del cliente y cancelación del cliente
                                                .requestMatchers(
                                                                "/reservas/activas",
                                                                "/reservas/historial",
                                                                "/reservas/*/cancelar-cliente")
                                                .hasAnyRole("CLIENTE", "ADMIN", "ENTRENADOR")

                                                // Módulo 6: Reportes exclusivos para administrador y entrenador
                                                .requestMatchers(
                                                                "/reportes",
                                                                "/reportes/**",
                                                                "/pagos/morosos",
                                                                "/pagos/morosos/**")
                                                .hasAnyRole("ADMIN", "ENTRENADOR")

                                                // Reservaciones: administrador
                                                .requestMatchers("/reservaciones").hasRole("ADMIN")

                                                .requestMatchers("/reservaciones/*/cancelar")
                                                .hasAnyRole("ADMIN", "CLIENTE")

                                                // Gestión de clases: solo administrador crea, edita o elimina
                                                .requestMatchers(
                                                                "/clases/nuevo",
                                                                "/clases/guardar",
                                                                "/clases/*/editar",
                                                                "/clases/*/actualizar",
                                                                "/clases/*/eliminar")
                                                .hasRole("ADMIN")

                                                // Consulta y cancelación de clases: administrador y entrenador
                                                .requestMatchers("/clases", "/clases/**")
                                                .hasAnyRole("ADMIN", "ENTRENADOR")

                                                // Reservaciones: cliente
                                                .requestMatchers(
                                                                "/reservaciones/nueva",
                                                                "/reservaciones/guardar",
                                                                "/reservaciones/mis-reservaciones")
                                                .hasRole("CLIENTE")

                                                // Gestión de tarifas de membresías: administrador
                                                .requestMatchers("/tarifas", "/tarifas/**")
                                                .hasRole("ADMIN")

                                                // Registro de pagos: administrador
                                                .requestMatchers(
                                                                "/pagos/nuevo",
                                                                "/pagos/guardar")
                                                .hasRole("ADMIN")

                                                // Estado e historial de pagos: cliente
                                                .requestMatchers(
                                                                "/pagos/estado",
                                                                "/pagos/historial")
                                                .hasRole("CLIENTE")

                                                // Restringir otras rutas de pagos
                                                .requestMatchers("/pagos", "/pagos/**")
                                                .denyAll()

                                                // Perfil del usuario autenticado
                                                .requestMatchers("/perfil", "/usuarios/perfil",
                                                                "/perfil/actualizar", "/usuarios/perfil/actualizar")
                                                .hasAnyRole("CLIENTE", "ADMIN", "ENTRENADOR")

                                                // Gestión de usuarios: administrador
                                                .requestMatchers(
                                                                "/usuarios",
                                                                "/usuarios/guardar",
                                                                "/usuarios/nuevo",
                                                                "/usuarios/*/editar",
                                                                "/usuarios/*/actualizar",
                                                                "/usuarios/*/eliminar",
                                                                "/usuarios/*")
                                                .hasRole("ADMIN")

                                                // Cualquier otra ruta requiere autenticación
                                                .anyRequest().authenticated())

                                // Inicio de sesión
                                .formLogin(form -> form
                                                .loginPage("/login")
                                                .defaultSuccessUrl("/", true)
                                                .failureUrl("/login?error")
                                                .permitAll())

                                // Cierre de sesión
                                .logout(logout -> logout
                                                .logoutSuccessUrl("/login?logout")
                                                .permitAll());

                return http.build();
        }

        @Bean
        public PasswordEncoder passwordEncoder() {
                return new BCryptPasswordEncoder();
        }

}