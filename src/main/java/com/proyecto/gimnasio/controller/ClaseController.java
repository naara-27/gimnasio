package com.proyecto.gimnasio.controller;

import java.util.List;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.proyecto.gimnasio.exception.ReglaCancelacionException;
import com.proyecto.gimnasio.model.ClaseGimnasio;
import com.proyecto.gimnasio.model.Usuario;
import com.proyecto.gimnasio.repository.UsuarioRepository;
import com.proyecto.gimnasio.service.ClaseGimnasioService;

import jakarta.validation.Valid;

@Controller
@RequestMapping("/clases")
public class ClaseController {

    private final ClaseGimnasioService service;
    private final UsuarioRepository clienteRepository;

    public ClaseController(
            ClaseGimnasioService service,
            UsuarioRepository clienteRepository) {

        this.service = service;
        this.clienteRepository = clienteRepository;
    }

    // Listar y buscar clases. El entrenador solo ve sus propias clases.
    @GetMapping
    public String listar(
            @RequestParam(required = false) String q,
            Authentication authentication,
            Model model) {

        boolean esEntrenador = esEntrenador(authentication);

        if (esEntrenador) {
            Usuario entrenador = obtenerUsuario(authentication);
            model.addAttribute(
                    "clases",
                    entrenador == null
                            ? List.of()
                            : service.buscarPorEntrenador(entrenador.getId(), q));
        } else {
            model.addAttribute("clases", service.buscar(q));
        }

        model.addAttribute("q", q);
        model.addAttribute("esEntrenador", esEntrenador);

        return "clases/lista";
    }

    // Mostrar formulario para crear una clase
    @GetMapping("/nuevo")
    public String nuevo(Model model) {

        model.addAttribute("clase", new ClaseGimnasio());
        model.addAttribute("entrenadores", obtenerEntrenadores());
        model.addAttribute("modo", "crear");

        return "clases/formulario";
    }

    // Guardar una clase nueva
    @PostMapping("/guardar")
    public String guardar(
            @Valid @ModelAttribute("clase") ClaseGimnasio clase,
            BindingResult errores,
            @RequestParam(required = false) Long entrenadorId,
            Model model,
            RedirectAttributes flash) {

        if (entrenadorId == null) {
            errores.rejectValue(
                    "entrenador",
                    "entrenador.requerido",
                    "Debe seleccionar un entrenador");
        } else {
            asignarEntrenador(clase, entrenadorId, errores);
        }

        if (errores.hasErrors()) {
            model.addAttribute("entrenadores", obtenerEntrenadores());
            model.addAttribute("modo", "crear");
            return "clases/formulario";
        }

        try {
            service.guardar(clase);
            flash.addFlashAttribute("ok", "Clase registrada correctamente");
            return "redirect:/clases";

        } catch (RuntimeException e) {
            model.addAttribute("entrenadores", obtenerEntrenadores());
            model.addAttribute("modo", "crear");
            model.addAttribute("error", e.getMessage());
            return "clases/formulario";
        }
    }

    // Mostrar formulario para editar
    @GetMapping("/{id}/editar")
    public String editar(
            @PathVariable Long id,
            Model model,
            RedirectAttributes flash) {

        try {
            model.addAttribute("clase", service.buscarPorId(id));
            model.addAttribute("entrenadores", obtenerEntrenadores());
            model.addAttribute("modo", "editar");

            return "clases/formulario";

        } catch (RuntimeException e) {
            flash.addFlashAttribute("error", e.getMessage());
            return "redirect:/clases";
        }
    }

    // Actualizar una clase
    @PostMapping("/{id}/actualizar")
    public String actualizar(
            @PathVariable Long id,
            @Valid @ModelAttribute("clase") ClaseGimnasio datos,
            BindingResult errores,
            @RequestParam(required = false) Long entrenadorId,
            Model model,
            RedirectAttributes flash) {

        if (entrenadorId == null) {
            errores.rejectValue(
                    "entrenador",
                    "entrenador.requerido",
                    "Debe seleccionar un entrenador");
        } else {
            asignarEntrenador(datos, entrenadorId, errores);
        }

        if (errores.hasErrors()) {
            model.addAttribute("entrenadores", obtenerEntrenadores());
            model.addAttribute("modo", "editar");
            return "clases/formulario";
        }

        try {
            ClaseGimnasio existente = service.buscarPorId(id);

            existente.setNombre(datos.getNombre());
            existente.setTipo(datos.getTipo());
            existente.setEntrenador(datos.getEntrenador());
            existente.setFecha(datos.getFecha());
            existente.setHoraInicio(datos.getHoraInicio());
            existente.setCupoMaximo(datos.getCupoMaximo());

            service.guardar(existente);

            flash.addFlashAttribute("ok", "Clase actualizada correctamente");
            return "redirect:/clases";

        } catch (RuntimeException e) {
            model.addAttribute("entrenadores", obtenerEntrenadores());
            model.addAttribute("modo", "editar");
            model.addAttribute("error", e.getMessage());
            return "clases/formulario";
        }
    }

    // Cancelar una clase sin borrar su historial y cancelar reservas activas (R9)
    @PostMapping("/{id}/cancelar")
    public String cancelar(
            @PathVariable Long id,
            Authentication authentication,
            RedirectAttributes flash) {

        try {
            // Un entrenador solo puede cancelar sus propias clases.
            if (esEntrenador(authentication)) {
                ClaseGimnasio clase = service.buscarPorId(id);
                Usuario entrenador = obtenerUsuario(authentication);

                if (entrenador == null || !esPropietario(clase, entrenador)) {
                    flash.addFlashAttribute(
                            "error",
                            "No tiene permisos para cancelar clases de otro entrenador.");
                    return "redirect:/clases";
                }
            }

            int canceladas = service.cancelarClase(id);
            flash.addFlashAttribute(
                    "ok",
                    "Clase cancelada. Se cancelaron " + canceladas + " reservación(es) activa(s).");

        } catch (ReglaCancelacionException e) {
            flash.addFlashAttribute("error", e.getMessage());

        } catch (RuntimeException e) {
            flash.addFlashAttribute("error", e.getMessage());
        }

        return "redirect:/clases";
    }

    // Consultar detalles de una clase
    @GetMapping("/{id}")
    public String detalle(
            @PathVariable Long id,
            Authentication authentication,
            Model model,
            RedirectAttributes flash) {

        try {
            ClaseGimnasio clase = service.buscarPorId(id);

            // Un entrenador solo puede consultar sus propias clases.
            if (esEntrenador(authentication)) {
                Usuario entrenador = obtenerUsuario(authentication);

                if (entrenador == null || !esPropietario(clase, entrenador)) {
                    flash.addFlashAttribute(
                            "error",
                            "No tiene permisos para ver clases de otro entrenador.");
                    return "redirect:/clases";
                }
            }

            model.addAttribute("clase", clase);
            return "clases/detalle";

        } catch (RuntimeException e) {
            flash.addFlashAttribute("error", e.getMessage());
            return "redirect:/clases";
        }
    }

    // Eliminar una clase
    @PostMapping("/{id}/eliminar")
    public String eliminar(
            @PathVariable Long id,
            RedirectAttributes flash) {

        try {
            service.eliminar(id);
            flash.addFlashAttribute("ok", "Clase eliminada correctamente");

        } catch (RuntimeException e) {
            flash.addFlashAttribute("error", e.getMessage());
        }

        return "redirect:/clases";
    }

    // Obtener entrenadores activos
    private List<Usuario> obtenerEntrenadores() {
        return clienteRepository.findByRolAndActivoTrue("ENTRENADOR");
    }

    private Usuario obtenerUsuario(Authentication authentication) {
        if (authentication == null || authentication.getName() == null) {
            return null;
        }

        return clienteRepository.findByEmail(authentication.getName()).orElse(null);
    }

    private boolean esEntrenador(Authentication authentication) {
        return tieneRol(authentication, "ROLE_ENTRENADOR")
                && !tieneRol(authentication, "ROLE_ADMIN");
    }

    private boolean tieneRol(Authentication authentication, String rol) {
        return authentication != null
                && authentication.getAuthorities().stream()
                        .anyMatch(a -> a.getAuthority().equals(rol));
    }

    private boolean esPropietario(ClaseGimnasio clase, Usuario entrenador) {
        return clase.getEntrenador() != null
                && clase.getEntrenador().getId() != null
                && clase.getEntrenador().getId().equals(entrenador.getId());
    }

    // Comprobar que el usuario seleccionado sea un entrenador activo
    private void asignarEntrenador(
            ClaseGimnasio clase,
            Long entrenadorId,
            BindingResult errores) {

        Usuario entrenador = clienteRepository.findById(entrenadorId)
                .orElse(null);

        if (entrenador == null
                || !entrenador.isActivo()
                || !"ENTRENADOR".equalsIgnoreCase(entrenador.getRol())) {

            errores.rejectValue(
                    "entrenador",
                    "entrenador.invalido",
                    "El entrenador seleccionado no es válido o está inactivo");

        } else {
            clase.setEntrenador(entrenador);
        }
    }
}