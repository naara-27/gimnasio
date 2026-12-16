/*
* Universidad Central
* Curso: Programación de Lenguajes de Cuarta Generación
* Proyecto: Sistema de Reserva de Clases de Gimnasio
* Integrantes: Andrés Esteban Gómez Rojas (119140351), Asly Tatiana Rodriguez Murillo (208500681), Naara Taborda Herrera(118300188)
* Archivo: UsuarioController.java
* Descripción: Controla la gestión de usuarios del sistema.
* Fecha: 15/12/2026
*/
package com.proyecto.gimnasio.controller;

import com.proyecto.gimnasio.model.Usuario;
import com.proyecto.gimnasio.service.UsuarioService;
import jakarta.validation.Valid;

import java.security.Principal;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Controla la gestión de usuarios del sistema: listado, creación, edición,
 * eliminación y consulta de detalle, con validación de ownership para que un
 * cliente no-admin no acceda a datos de otros usuarios.
 */
@Controller
@RequestMapping("/usuarios")
public class UsuarioController {

    private final UsuarioService service;

    public UsuarioController(UsuarioService service) {
        this.service = service;
    }

    /**
     * Lista usuarios, con búsqueda opcional por nombre o cédula.
     * @param q texto opcional de búsqueda
     * @param model datos de la vista
     * @return vista de listado de usuarios
     */
    @GetMapping
    public String listar(@RequestParam(required = false) String q, Model model) {
        model.addAttribute("usuarios", service.buscar(q));
        model.addAttribute("q", q);
        return "usuarios/lista";
    }

    /**
     * Muestra el formulario para crear un usuario.
     * @param model datos de la vista
     * @return formulario de usuario
     */
    @GetMapping("/nuevo")
    public String nuevo(Model model) {
        model.addAttribute("cliente", new Usuario());
        model.addAttribute("modo", "crear");
        return "usuarios/formulario";
    }

    /**
     * Crea un nuevo usuario.
     * @param cliente datos del usuario a crear
     * @param errores errores de validación del formulario
     * @param model datos de la vista
     * @param flash mensajes de resultado
     * @return formulario o redirección al listado
     */
    @PostMapping("/guardar")
    public String guardar(@Valid @ModelAttribute("cliente") Usuario cliente,
            BindingResult errores, Model model, RedirectAttributes flash) {

        if (errores.hasErrors()) {
            model.addAttribute("modo", "crear");
            return "usuarios/formulario";
        }

        try {
            service.crear(cliente);
            flash.addFlashAttribute("mensaje", "Cliente creado correctamente");
            return "redirect:/usuarios";
        } catch (IllegalArgumentException e) {
            model.addAttribute("modo", "crear");
            model.addAttribute("error", e.getMessage());
            return "usuarios/formulario";
        }
    }

    /**
     * Muestra el formulario para editar un usuario.
     * @param id identificador del usuario
     * @param model datos de la vista
     * @return formulario de usuario
     */
    @GetMapping("/{id}/editar")
    public String editar(@PathVariable Long id, Model model) {
        Usuario c = service.buscarPorId(id);
        c.setPassword("");
        model.addAttribute("cliente", c);
        model.addAttribute("modo", "editar");
        return "usuarios/formulario";
    }

    /**
     * Actualiza un usuario existente.
     * @param id identificador del usuario
     * @param cliente datos actualizados del usuario
     * @param errores errores de validación del formulario
     * @param model datos de la vista
     * @param flash mensajes de resultado
     * @return formulario o redirección al listado
     */
    @PostMapping("/{id}/actualizar")
    public String actualizar(@PathVariable Long id,
            @Valid @ModelAttribute("cliente") Usuario cliente,
            BindingResult errores, Model model, RedirectAttributes flash) {

        if (errores.hasErrors()) {
            model.addAttribute("modo", "editar");
            return "usuarios/formulario";
        }

        try {
            service.actualizar(id, cliente);
            flash.addFlashAttribute("mensaje", "Cliente actualizado correctamente");
            return "redirect:/usuarios";
        } catch (IllegalArgumentException e) {
            model.addAttribute("modo", "editar");
            model.addAttribute("error", e.getMessage());
            return "usuarios/formulario";
        }
    }

    /**
     * Elimina un usuario.
     * @param id identificador del usuario
     * @param flash mensajes de resultado
     * @param principal usuario autenticado
     * @return redirección al listado de usuarios
     */
    @PostMapping("/{id}/eliminar")
    public String eliminar(@PathVariable Long id,
            RedirectAttributes flash,
            Principal principal) {

        try {
            service.eliminar(id, principal.getName());
            flash.addFlashAttribute("mensaje", "Cliente eliminado con éxito");
        } catch (IllegalArgumentException e) {
            flash.addFlashAttribute("error", e.getMessage());
        }

        return "redirect:/usuarios";
    }

    /**
     * Consulta el detalle de un usuario. Un cliente no-admin solo puede ver su
     * propio detalle.
     * @param id identificador del usuario
     * @param model datos de la vista
     * @param flash mensajes de resultado
     * @param authentication usuario autenticado
     * @return vista de detalle o redirección
     */
    @GetMapping("/{id}")
    public String detalle(@PathVariable Long id,
            Model model,
            RedirectAttributes flash,
            Authentication authentication) {

        Usuario clienteAutenticado = service.buscarPorEmail(authentication.getName());
        boolean esAdmin = authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));

        // Validación de ownership: un cliente no-admin solo puede ver su propio
        // detalle.
        if (!esAdmin && !clienteAutenticado.getId().equals(id)) {
            flash.addFlashAttribute("error",
                    "No tiene permisos para ver el perfil de otro cliente.");
            return "redirect:/usuarios/perfil";
        }

        Usuario c = service.buscarPorId(id);

        if (c == null) {
            flash.addFlashAttribute("error",
                    "El cliente con ID " + id + " no existe.");
            return "redirect:/usuarios";
        }

        model.addAttribute("cliente", c);

        return "usuarios/detalle";
    }

    /**
     * Muestra la vista de recuperación de contraseña.
     * @return vista de recuperar-password
     */
    @GetMapping("/recuperar-password")
    public String mostrarRecuperarPassword() {
        return "recuperar-password";
    }

    /**
     * Procesa la solicitud de recuperación de contraseña por correo.
     * @param email correo del usuario
     * @param model datos de la vista
     * @param flash mensajes de resultado
     * @return vista de recuperar-password o redirección a reset-password
     */
    @PostMapping("/recuperar-password")
    public String procesarRecuperarPassword(@RequestParam String email, Model model, RedirectAttributes flash) {
        try {
            Usuario usuario = service.buscarPorEmail(email);
            if (usuario == null) {
                model.addAttribute("error", "No existe ningún usuario con ese correo electrónico.");
                return "recuperar-password";
            }
            flash.addAttribute("email", email);
            return "redirect:/usuarios/reset-password";
        } catch (Exception e) {
            model.addAttribute("error", "No se pudo procesar la solicitud: " + e.getMessage());
            return "recuperar-password";
        }
    }

    /**
     * Muestra la vista de restablecimiento de contraseña.
     * @param email correo del usuario
     * @param model datos de la vista
     * @param flash mensajes de resultado
     * @return vista de reset-password o redirección a recuperar-password
     */
    @GetMapping("/reset-password")
    public String mostrarResetPassword(@RequestParam String email, Model model, RedirectAttributes flash) {
        if (service.buscarPorEmail(email) == null) {
            flash.addFlashAttribute("error", "El correo electrónico no está registrado en el sistema.");
            return "redirect:/usuarios/recuperar-password";
        }
        model.addAttribute("email", email);
        return "reset-password";
    }

    /**
     * Restablece la contraseña de un usuario.
     * @param email correo del usuario
     * @param nuevaPassword nueva contraseña
     * @param confirmarPassword confirmación de la nueva contraseña
     * @param model datos de la vista
     * @param flash mensajes de resultado
     * @return vista de reset-password o redirección al login
     */
    @PostMapping("/reset-password")
    public String procesarResetPassword(@RequestParam String email,
                                        @RequestParam String nuevaPassword,
                                        @RequestParam String confirmarPassword,
                                        Model model,
                                        RedirectAttributes flash) {
        if (!nuevaPassword.equals(confirmarPassword)) {
            model.addAttribute("email", email);
            model.addAttribute("error", "Las contraseñas no coinciden.");
            return "reset-password";
        }
        try {
            service.actualizarPasswordPorEmail(email, nuevaPassword);
            flash.addFlashAttribute("mensaje", "Contraseña actualizada correctamente. Ya puedes iniciar sesión.");
            return "redirect:/login";
        } catch (IllegalArgumentException e) {
            model.addAttribute("email", email);
            model.addAttribute("error", e.getMessage());
            return "reset-password";
        }
    }
}