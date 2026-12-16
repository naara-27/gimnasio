package com.proyecto.gimnasio.service;

import java.util.List;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.proyecto.gimnasio.model.Usuario;
import com.proyecto.gimnasio.repository.UsuarioRepository;

@Service
public class UsuarioService {

    private final UsuarioRepository repo;
    private final PasswordEncoder passwordEncoder;

    public UsuarioService(UsuarioRepository repo, PasswordEncoder passwordEncoder) {
        this.repo = repo;
        this.passwordEncoder = passwordEncoder;
    }

    public List<Usuario> listar() {
        return repo.findAll();
    }

    public List<Usuario> buscar(String q) {
        if (q == null || q.isBlank()) {
            return repo.findAll();
        }
        return repo.findByNombreContainingIgnoreCaseOrCedulaContainingIgnoreCase(q, q);
    }

    public Usuario buscarPorId(Long id) {
        return repo.findById(id).orElse(null);
    }

    public boolean existeEmail(String email) {
        return repo.existsByEmail(email);
    }

    public Usuario buscarPorEmail(String email) {
        return repo.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("El cliente con email " + email + " no existe."));
    }

    @Transactional
    public Usuario actualizarPerfilCliente(Usuario clienteForm, String nuevaPassword) {

        Usuario existente = repo.findById(clienteForm.getId())
                .orElseThrow(() -> new IllegalArgumentException("Cliente no encontrado"));

        if (clienteForm.getNombre() == null || clienteForm.getNombre().isBlank()) {
            throw new IllegalArgumentException("El nombre es requerido");
        }
        if (clienteForm.getCedula() == null || clienteForm.getCedula().isBlank()) {
            throw new IllegalArgumentException("La cédula es requerida");
        }
        if (clienteForm.getTelefono() == null || clienteForm.getTelefono().isBlank()) {
            throw new IllegalArgumentException("El teléfono es requerido");
        }

        // Validar cédula: si cambió, que no pertenezca a otro cliente
        if (!existente.getCedula().equals(clienteForm.getCedula())) {
            repo.findByCedula(clienteForm.getCedula()).ifPresent(duplicado -> {
                if (!duplicado.getId().equals(existente.getId())) {
                    throw new IllegalArgumentException("La cédula ya se encuentra registrada por otro usuario");
                }
            });
        }

        // Validar correo: si cambió, que no pertenezca a otro cliente
        if (!existente.getEmail().equals(clienteForm.getEmail())) {
            repo.findByEmail(clienteForm.getEmail()).ifPresent(duplicado -> {
                if (!duplicado.getId().equals(existente.getId())) {
                    throw new IllegalArgumentException("El correo ya se encuentra registrado por otro usuario");
                }
            });
        }

        existente.setNombre(clienteForm.getNombre());
        existente.setCedula(clienteForm.getCedula());
        existente.setEmail(clienteForm.getEmail());
        existente.setTelefono(clienteForm.getTelefono());

        if (nuevaPassword != null && !nuevaPassword.isBlank()) {
            existente.setPassword(passwordEncoder.encode(nuevaPassword));
        }

        return repo.save(existente);
    }

    @Transactional
    public Usuario crear(Usuario cliente) {

        if (repo.existsByCedula(cliente.getCedula())) {
            throw new IllegalArgumentException("La cédula ya está registrada");
        }

        if (repo.existsByEmail(cliente.getEmail())) {
            throw new IllegalArgumentException("El correo ya está registrado");
        }

        if (cliente.getPassword() == null || cliente.getPassword().isBlank()) {
            throw new IllegalArgumentException("La contraseña es obligatoria");
        }

        cliente.setPassword(passwordEncoder.encode(cliente.getPassword()));

        return repo.save(cliente);
    }

    @Transactional
    public Usuario actualizar(Long id, Usuario datos) {

        Usuario existente = buscarPorId(id);

        if (existente == null) {
            throw new IllegalArgumentException("Cliente no encontrado " + id);
        }

        if (!existente.getCedula().equals(datos.getCedula())
                && repo.existsByCedula(datos.getCedula())) {
            throw new IllegalArgumentException("La cédula ya está registrada");
        }

        if (!existente.getEmail().equals(datos.getEmail())
                && repo.existsByEmail(datos.getEmail())) {
            throw new IllegalArgumentException("El correo ya está registrado");
        }

        existente.setNombre(datos.getNombre());
        existente.setCedula(datos.getCedula());
        existente.setEmail(datos.getEmail());
        existente.setRol(datos.getRol());
        existente.setTelefono(datos.getTelefono());
        existente.setActivo(datos.isActivo());

        if (datos.getPassword() != null && !datos.getPassword().isBlank()) {
            existente.setPassword(passwordEncoder.encode(datos.getPassword()));
        }

        return repo.save(existente);
    }

    @Transactional
    public void eliminar(Long id, String emailActual) {

        Usuario existente = buscarPorId(id);

        if (existente == null) {
            throw new IllegalArgumentException("Cliente no encontrado " + id);
        }

        if (existente.getEmail().equals(emailActual)
                && existente.getRol().equals("ADMIN")) {
            throw new IllegalArgumentException("No puedes eliminar tu propia cuenta de administrador");
        }

        repo.deleteById(id);
    }

    @Transactional
    public void actualizarPasswordPorEmail(String email, String nuevaPassword) {
        if (nuevaPassword == null || nuevaPassword.isBlank()) {
            throw new IllegalArgumentException("La nueva contraseña no puede estar vacía.");
        }
        Usuario usuario = buscarPorEmail(email);
        if (usuario == null) {
            throw new IllegalArgumentException("No existe un usuario registrado con ese correo.");
        }
        usuario.setPassword(passwordEncoder.encode(nuevaPassword));
        repo.save(usuario);
    }

}