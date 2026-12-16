/*
* Universidad Central
* Curso: Programación de Lenguajes de Cuarta Generación
* Proyecto: Sistema de Reserva de Clases de Gimnasio
* Integrantes: Andrés Esteban Gómez Rojas (119140351), Asly Tatiana Rodriguez Murillo (208500681), Naara Taborda Herrera(118300188)
* Archivo: UsuarioService.java
* Descripción: Gestiona los usuarios del sistema.
* Fecha: 15/12/2026
*/
package com.proyecto.gimnasio.service;

import java.util.List;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.proyecto.gimnasio.model.Usuario;
import com.proyecto.gimnasio.repository.UsuarioRepository;

/**
 * Gestiona los usuarios del sistema: listado, búsqueda, creación,
 * actualización, eliminación y actualización de contraseña por correo.
 */
@Service
public class UsuarioService {

    private final UsuarioRepository repo;
    private final PasswordEncoder passwordEncoder;

    public UsuarioService(UsuarioRepository repo, PasswordEncoder passwordEncoder) {
        this.repo = repo;
        this.passwordEncoder = passwordEncoder;
    }

    /**
     * Lista todos los usuarios del sistema.
     * @return lista de usuarios
     */
    public List<Usuario> listar() {
        return repo.findAll();
    }

    /**
     * Busca usuarios por nombre o cédula.
     * @param q texto de búsqueda (nombre o cédula)
     * @return lista de usuarios coincidentes, o todos si q está vacío
     */
    public List<Usuario> buscar(String q) {
        if (q == null || q.isBlank()) {
            return repo.findAll();
        }
        return repo.findByNombreContainingIgnoreCaseOrCedulaContainingIgnoreCase(q, q);
    }

    /**
     * Busca un usuario por su identificador.
     * @param id identificador del usuario
     * @return usuario encontrado, o null si no existe
     */
    public Usuario buscarPorId(Long id) {
        return repo.findById(id).orElse(null);
    }

    /**
     * Verifica si ya existe un usuario con ese correo.
     * @param email correo a verificar
     * @return true si el correo ya está registrado
     */
    public boolean existeEmail(String email) {
        return repo.existsByEmail(email);
    }

    /**
     * Busca un usuario por su correo electrónico.
     * @param email correo del usuario
     * @return usuario encontrado
     * @throws IllegalArgumentException si el correo no existe
     */
    public Usuario buscarPorEmail(String email) {
        return repo.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("El cliente con email " + email + " no existe."));
    }

    /**
     * Actualiza el perfil de un cliente (datos y opcionalmente contraseña).
     * @param clienteForm datos del cliente a actualizar
     * @param nuevaPassword nueva contraseña (opcional)
     * @return usuario actualizado
     * @throws IllegalArgumentException si el cliente no existe o los datos son inválidos
     */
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

    /**
     * Crea un nuevo usuario en el sistema.
     * @param cliente datos del usuario a crear
     * @return usuario creado
     * @throws IllegalArgumentException si la cédula, el correo o la contraseña son inválidos
     */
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

    /**
     * Actualiza los datos de un usuario existente.
     * @param id identificador del usuario
     * @param datos nuevos datos del usuario
     * @return usuario actualizado
     * @throws IllegalArgumentException si el usuario no existe o los datos son inválidos
     */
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

    /**
     * Elimina un usuario por su identificador.
     * @param id identificador del usuario
     * @param emailActual correo del usuario que solicita la eliminación
     * @throws IllegalArgumentException si el usuario no existe o es el propio admin
     */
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

    /**
     * Actualiza la contraseña de un usuario por su correo electrónico.
     * @param email correo del usuario
     * @param nuevaPassword nueva contraseña
     * @throws IllegalArgumentException si la contraseña está vacía o el usuario no existe
     */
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