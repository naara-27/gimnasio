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

@Controller
@RequestMapping("/usuarios")
public class UsuarioController {

    private final UsuarioService service;

    public UsuarioController(UsuarioService service) {
        this.service = service;
    }

    @GetMapping
    public String listar(@RequestParam(required = false) String q, Model model) {
        model.addAttribute("usuarios", service.buscar(q));
        model.addAttribute("q", q);
        return "usuarios/lista";
    }

    @GetMapping("/nuevo")
    public String nuevo(Model model) {
        model.addAttribute("cliente", new Usuario());
        model.addAttribute("modo", "crear");
        return "usuarios/formulario";
    }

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

    @GetMapping("/{id}/editar")
    public String editar(@PathVariable Long id, Model model) {
        Usuario c = service.buscarPorId(id);
        c.setPassword("");
        model.addAttribute("cliente", c);
        model.addAttribute("modo", "editar");
        return "usuarios/formulario";
    }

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

    @GetMapping("/recuperar-password")
    public String mostrarRecuperarPassword() {
        return "recuperar-password";
    }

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

    @GetMapping("/reset-password")
    public String mostrarResetPassword(@RequestParam String email, Model model, RedirectAttributes flash) {
        if (service.buscarPorEmail(email) == null) {
            flash.addFlashAttribute("error", "El correo electrónico no está registrado en el sistema.");
            return "redirect:/usuarios/recuperar-password";
        }
        model.addAttribute("email", email);
        return "reset-password";
    }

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