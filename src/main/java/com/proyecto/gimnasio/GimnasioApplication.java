
/*
* Universidad Central
* Curso: Programación de Lenguajes de Cuarta Generación
* Proyecto: Sistema de Reserva de Clases de Gimnasio
* Integrantes: Andrés Esteban Gómez Rojas (119140351), Asly Tatiana Rodriguez Murillo (208500681), Naara Taborda Herrera (118300188)
* Archivo: GimnasioApplication.java
* Descripción: Clase principal de la aplicación Spring Boot.
* Fecha: 15/12/2026
*/
package com.proyecto.gimnasio;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Clase principal encargada de iniciar la aplicación Spring Boot
 * del Sistema de Reserva de Clases de Gimnasio.
 */
@SpringBootApplication
public class GimnasioApplication {

    public static void main(String[] args) {
        SpringApplication.run(GimnasioApplication.class, args);
    }

}
