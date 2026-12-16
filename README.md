# Gimnasio - Sistema de Gestión de Reservas de Clases

Sistema web de gestión para gimnasios desarrollado con **Java Spring Boot**, **Spring Security**, **Spring Data JPA**, **Thymeleaf** y **H2**. Permite administrar usuarios, clases, pagos/membresías y reservaciones con autenticación y autorización basada en roles. Sigue una arquitectura basada en capas (Controlador, Servicio, Repositorio, Modelo) y valida las reglas de negocio **en la capa service**, devolviendo mensajes claros al usuario.

**Versión actual:** 3.0 (Entrega final)

---

## 📋 Introducción

Este proyecto es una aplicación web para la gestión integral de un gimnasio universitario. Incorpora:

- Gestión de usuarios con roles `ADMIN`, `ENTRENADOR` y `CLIENTE`.
- Autenticación y autorización por roles con Spring Security.
- Gestión de clases con cupo y validación de horarios.
- Matrícula de clases con reglas de negocio **R1–R9** (validadas en la capa service).
- Gestión de pagos y morosidad (calculada a partir del último pago).
- Monitoreo de reservas para personal administrativo.
- Historial propio de reservas para cada cliente.
- **Reporte 1**: reporte por clase en un rango de fechas, con exportación a Excel y PDF.

---

## 👥 Roles del sistema

| Rol | Descripción |
|-----|-------------|
| `ADMIN` | Gestión total: usuarios, clases, tarifas, pagos, monitoreo, reportes y cancelación administrativa. |
| `ENTRENADOR` | Gestión de sus propias clases, monitoreo de reservas, reportes y consulta de clientes morosos. |
| `CLIENTE` | Consulta clases disponibles, matrícula, reservas activas, historial propio, estado de membresía e historial de pagos. |

---

## 🛠️ Tecnologías utilizadas

- **Java 27**
- **Spring Boot 4.1.3**
- **Spring Security** (autenticación y autorización por roles)
- **Spring Data JPA** (persistencia con base de datos H2)
- **Thymeleaf** (motor de plantillas HTML)
- **Bootstrap 5.3.3** (estilos y componentes visuales)
- **Apache POI** 5.4.1 (exportación a Excel)
- **OpenPDF** 2.0.3 (exportación a PDF)
- **Maven** (gestión de dependencias y construcción)
- **H2 Database** (base de datos embebida en desarrollo)
- **JUnit 5** (pruebas unitarias y de integración)

---

## 🚀 Cómo ejecutar el proyecto

### Requisitos previos

- JDK 27 instalado
- Maven (o usar `./mvnw` incluido)

### Pasos

1. Clonar el repositorio.
2. Ejecutar la aplicación:
   ```bash
   ./mvnw spring-boot:run
   ```
   En PowerShell:
   ```powershell
   .\mvnw.cmd spring-boot:run
   ```
3. Acceder en el navegador: `http://localhost:8080`

### Base de datos y datos de prueba

- La aplicación usa una base H2 embebida en `./data/gimnasio` con `ddl-auto=update`.
- Al iniciar, la aplicación **asegura** los usuarios, pagos y clases de demostración que falten (sembrado idempotente): no duplica registros existentes y no borra datos.
- Las clases de demostración se identifican por nombre y se les refresca la programación en cada arranque, para que los casos C1–C8 sigan siendo ejecutables.
- Si desea empezar totalmente desde cero, detenga la aplicación, **elimine** el directorio `data/` y vuelva a iniciarla.

---

## 🔑 Credenciales de prueba

| Rol | Correo | Contraseña |
|-----|--------|------------|
| ADMIN | `admin@gimnasio.com` | `admin123` |
| ENTRENADOR | `carlos@gimnasio.com` | `carlos123` |
| CLIENTE (al día) | `maria@gimnasio.com` | `maria123` |
| CLIENTE (al día) | `pedro@gimnasio.com` | `pedro123` |
| CLIENTE (moroso) | `juan@gimnasio.com` | `juan123` |
| CLIENTE (moroso) | `ana@gimnasio.com` | `ana123` |

> Estas son contraseñas de demostración cargadas por `DataInitializer`. No son secretos de producción.

---

## 📌 Reglas de negocio de la matrícula (R1–R9)

Todas se validan en la capa **service** y, al incumplirse, el usuario recibe un mensaje específico.

| Regla | Descripción | Dónde se valida |
|-------|-------------|-----------------|
| **R1** | Un cliente moroso no puede matricularse (sí puede iniciar sesión y ver clases). | `ReservacionService.reservar()` |
| **R2** | Solo se reserva si las reservas activas son menores que el cupo máximo. | `ReservacionService.reservar()` |
| **R3** | No se reserva en clases finalizadas ni canceladas. | `ReservacionService.reservar()` |
| **R4** | No se permite otra reserva activa con horario traslapado. | `ReservacionService.reservar()` |
| **R5** | No se permite otra reserva activa en la misma clase. | `ReservacionService.reservar()` |
| **R6** | Una reserva es `ACTIVA` o `CANCELADA`; cancelar cambia el estado, no borra el registro. | `EstadoReserva` + services |
| **R7** | El cliente cancela sus reservas y libera cupo. Solo hasta **15 minutos después** del inicio de la clase. | `CancelacionReservaService.cancelarComoCliente()` |
| **R8** | El administrador cancela cualquier reserva sin el límite de 15 minutos. | `CancelacionReservaService.cancelarComoAdmin()` |
| **R9** | Al cancelar una clase, sus reservas activas pasan automáticamente a `CANCELADA`. | `ClaseGimnasioService.cancelarClase()` |

> **Nota técnica:** una reserva cancelada conserva su registro para el historial; el cupo se libera automáticamente porque los cupos se calculan contando únicamente reservas `ACTIVA`.

---

## 🔐 Seguridad y control de acceso

| Ruta | Rol requerido | Descripción |
|------|---------------|-------------|
| `/login`, `/css/**`, `/js/**`, `/images/**` | Público | Acceso público y recursos estáticos |
| `/perfil`, `/usuarios/perfil` | CLIENTE, ADMIN, ENTRENADOR | Perfil propio |
| `/usuarios`, `/usuarios/{id}` | Autenticado | Consulta de usuarios |
| `/usuarios/nuevo`, `/usuarios/*/editar`, etc. | ADMIN | Gestión de usuarios |
| `/pagos/nuevo`, `/pagos/guardar` | ADMIN | Registro de pagos |
| `/pagos/morosos`, `/pagos/morosos/**` | ADMIN, ENTRENADOR | Clientes morosos |
| `/pagos/morosos/excel`, `/pagos/morosos/pdf` | ADMIN, ENTRENADOR | Exportación de reporte de morosos |
| `/pagos/estado`, `/pagos/historial` | CLIENTE | Estado e historial de pagos |
| `/reservaciones/nueva`, `/reservaciones/guardar`, `/reservaciones/mis-reservaciones` | CLIENTE | Matrícula y reservas propias |
| `/reservaciones`, `/reservaciones/*/cancelar` | ADMIN, CLIENTE | Gestión de reservaciones |
| `/reservas/activas`, `/reservas/historial`, `/reservas/*/cancelar-cliente` | CLIENTE, ADMIN, ENTRENADOR | Reservas propias del cliente |
| `/admin/reservas/**` | ADMIN | Cancelación administrativa |
| `/monitoreo/reservas` | ADMIN, ENTRENADOR | Monitoreo de reservas |
| `/reportes/clases`, `/reportes/clases/excel`, `/reportes/clases/pdf` | ADMIN, ENTRENADOR | Reporte de clases y exportaciones |
| `/clases`, `/clases/**` | ADMIN, ENTRENADOR | Gestión de clases |

> `/reservas/historial` muestra únicamente el historial del usuario autenticado (activas y canceladas), no el listado global del gimnasio.

---

## 🧪 Guía de demostración de casos C1–C8

Los datos se siembran relativos a la fecha de inicio de la aplicación. Clases preparadas:

| Clase | Programación | Uso en la demo |
|-------|--------------|----------------|
| Yoga Suave | mañana 09:00, cupo 10 | Matrícula normal (C1/C2) |
| Spinning | dentro de 2 días 10:00, **cupo 1** (ocupado por Maria) | C3 clase llena |
| Body Pump | ayer 08:00 | C4 clase finalizada |
| CrossFit A | dentro de 3 días 18:00 (reserva de Maria) | C5 primer horario |
| CrossFit B | dentro de 3 días 18:30 | C5 horario traslapado |
| Pilates | mañana 11:00 (reserva de Maria) | C6 cancelar antes del límite |
| Funcional | comenzó hace 20 minutos (reserva de Maria) | C7 cancelar después del límite |
| Meditación | dentro de 4 días 16:00 (reserva de Maria) | C8 cancelación por admin |

| Caso | Acción a ejecutar | Resultado esperado |
|------|-------------------|--------------------|
| **C1** | Iniciar sesión como `juan@gimnasio.com` e intentar matricularse en *Yoga Suave*. | Rechazo con mensaje de morosidad. |
| **C2** | Como `admin@gimnasio.com`, registrar un pago a Juan con vencimiento futuro. Volver a intentar la matrícula en *Yoga Suave* como Juan. | Juan pasa a "al día" y la matrícula se registra. |
| **C3** | Iniciar sesión como `pedro@gimnasio.com` e intentar matricularse en *Spinning*. | Rechazo por falta de cupo. |
| **C4** | Como `maria@gimnasio.com`, intentar matricularse en *Body Pump*. | Rechazo porque la clase ya finalizó. |
| **C5** | Como Maria, intentar matricularse en *CrossFit B* (ya tiene *CrossFit A*). | Rechazo por horario traslapado. |
| **C6** | Como Maria, cancelar su reserva en *Pilates*. | La reserva pasa a `CANCELADA` y el cupo disponible aumenta en 1. |
| **C7** | Como Maria, intentar cancelar su reserva en *Funcional*. | Rechazo: pasaron más de 15 minutos desde el inicio. |
| **C8** | Como admin, ir a *Monitoreo de Reservas* y cancelar la reserva de Maria en *Meditación*. | La reserva queda `CANCELADA` y se ve en el historial de Maria. |

---

## 📊 Reporte 1: reporte de clases por rango de fechas

El Reporte 1 está disponible para `ADMIN` y `ENTRENADOR` en `/reportes/clases`.

### Cómo generarlo

1. Iniciar sesión como `admin@gimnasio.com` o `carlos@gimnasio.com`.
2. En el menú, hacer clic en **"Reporte de Clases"**.
3. Indicar **fecha inicial** y **fecha final**.
4. Hacer clic en **"Consultar"**. Se muestra una tabla con cada clase del rango: nombre, tipo, entrenador, fecha, hora, cupo máximo, cantidad de matriculados, cantidad de cancelaciones y el listado nombre/cédula de los clientes matriculados (reservas `ACTIVA`).
5. Una clase del rango sin reservas aparece con matriculados 0, cancelaciones 0 y listado vacío.
6. Con el rango ya consultado, se habilitan los botones **"Exportar a Excel"** y **"Exportar a PDF"**, que descargan el mismo reporte con los mismos datos y filtros.

### Validaciones

- Si la fecha inicial es posterior a la final, se muestra el mensaje: *"La fecha inicial no puede ser posterior a la fecha final."*
- Si faltan fechas o no se pueden leer, no se consulta ni se muestra error 500.

---

## 🧪 Pruebas automatizadas

El proyecto incluye pruebas unitarias y de integración en `src/test/java`. Se ejecutan con:

```bash
./mvnw test
```

Cobertura destacada:

- **R1–R5:** matrícula de moroso, cupo, clase finalizada/cancelada, traslape y duplicado (`ReservacionServiceIntegrationTest`).
- **R7–R9:** cancelación antes/dentro/después del límite, cancelación por otro cliente, cancelación administrativa y cancelación por clase (`CancelacionReservaIntegrationTest`).
- **Seguridad del perfil:** un cliente no puede editar perfiles ajenos y el admin sí puede (`PerfilControllerSecurityTest`).
- **Datos de demostración:** verificación del sembrado de usuarios, clases y reservas (`DataInitializerSeedTest`).
- **Historial propio:** un cliente autenticado obtiene 200 en `/reservas/historial`, un anónimo es redirigido al login, y la vista no usa el listado global (`HistorialReservaControllerSecurityTest`).
- **Reporte 1:** rango válido con conteos, clase sin reservas, rango invertido, acceso prohibido al cliente (`ReporteClaseControllerTest`).
- **Exportaciones:** Excel y PDF responden 200 con cuerpo no vacío, rango invertido no descarga, cliente recibe 403 (`ReporteClaseExportacionTest`).

Las pruebas usan una base H2 en memoria y no modifican `./data/`.

---

## 📦 Versiones

| Versión | Fecha | Descripción |
|---------|-------|-------------|
| 1.0 | Noviembre 2026 | Versión inicial: usuarios, clases, reservaciones. |
| 2.0 | Diciembre 2026 | Entrega #2: pagos/morosidad, reglas R1–R9, monitoreo de reservas y datos de prueba C1–C8. |
| 3.0 | Diciembre 2026 | Entrega final: historial propio, Reporte 1 con exportación Excel/PDF, rotulado de código y documentación. |

---

Desarrollado con Spring Boot + Thymeleaf 💙
