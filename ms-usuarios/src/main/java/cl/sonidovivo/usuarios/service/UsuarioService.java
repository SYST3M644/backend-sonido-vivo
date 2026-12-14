package cl.sonidovivo.usuarios.service;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import cl.sonidovivo.usuarios.model.Usuario;
import cl.sonidovivo.usuarios.repository.UsuarioRepository;

@Service
public class UsuarioService {

    private static final List<String> ROLES = List.of("administrador", "vendedor", "cliente");

    private final UsuarioRepository repository;
    private final PasswordEncoder encoder;

    public UsuarioService(UsuarioRepository repository, PasswordEncoder encoder) {
        this.repository = repository;
        this.encoder = encoder;
    }

    public List<Usuario> listar() {
        List<Usuario> usuarios = repository.findAll();

        for (Usuario usuario : usuarios) {
            usuario.setClave(null);
        }

        return usuarios;
    }

    public Usuario buscar(Long id) {
        Usuario usuario = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Usuario no encontrado con id: " + id));
        usuario.setClave(null);
        return usuario;
    }

    public Usuario crear(Usuario usuario) {
        validarDatos(usuario);

        if (usuario.getClave() == null || usuario.getClave().length() < 8) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La contrasena debe tener al menos 8 caracteres");
        }

        if (repository.existsByCorreo(usuario.getCorreo())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ese correo ya esta registrado");
        }

        usuario.setId(null);
        usuario.setClave(encoder.encode(usuario.getClave()));
        usuario.setActivo(true);

        Usuario guardado = repository.save(usuario);
        guardado.setClave(null);
        return guardado;
    }

    public Usuario editar(Long id, Usuario datos) {
        Usuario usuario = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Usuario no encontrado con id: " + id));

        validarDatos(datos);

        // Si cambia el correo, no puede quedar igual al de otra cuenta
        if (!usuario.getCorreo().equals(datos.getCorreo()) && repository.existsByCorreo(datos.getCorreo())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ese correo ya esta registrado");
        }

        usuario.setNombre(datos.getNombre());
        usuario.setCorreo(datos.getCorreo());
        usuario.setRol(datos.getRol());

        // La direccion solo cambia si viene en los datos, asi no se borra al editar desde el panel
        if (datos.getDireccion() != null) {
            usuario.setDireccion(datos.getDireccion());
        }

        Usuario guardado = repository.save(usuario);
        guardado.setClave(null);
        return guardado;
    }

    // Nombre, correo y rol que se revisan al crear y al editar
    private void validarDatos(Usuario datos) {
        if (datos.getNombre() == null || datos.getNombre().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Debe ingresar el nombre");
        }

        if (datos.getCorreo() == null || !datos.getCorreo().contains("@")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ingrese un correo valido");
        }

        if (datos.getRol() == null || !ROLES.contains(datos.getRol())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Rol no valido. Use: " + String.join(", ", ROLES));
        }
    }

    public Usuario cambiarEstado(Long id) {
        Usuario usuario = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Usuario no encontrado con id: " + id));

        usuario.setActivo(!usuario.getActivo());

        Usuario guardado = repository.save(usuario);
        guardado.setClave(null);
        return guardado;
    }

    // Registro desde la tienda: siempre queda como cliente
    public Usuario registrarCliente(Usuario datos) {
        if (datos.getNombre() == null || datos.getNombre().trim().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Debe ingresar su nombre");
        }

        if (datos.getCorreo() == null || !datos.getCorreo().contains("@")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ingrese un correo valido");
        }

        if (datos.getClave() == null || datos.getClave().length() < 8) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La contrasena debe tener al menos 8 caracteres");
        }

        datos.setRol("cliente");
        return crear(datos);
    }

    // Cada cliente tiene una sola direccion: la nueva reemplaza a la anterior
    public Usuario guardarDireccion(String correo, String direccion) {
        if (direccion == null || direccion.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Debe ingresar la direccion");
        }

        if (direccion.length() > 255) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La direccion es demasiado larga");
        }

        Usuario usuario = buscarPorCorreo(correo);
        usuario.setDireccion(direccion.trim());

        Usuario guardado = repository.save(usuario);
        guardado.setClave(null);
        return guardado;
    }

    public Usuario buscarPorCorreo(String correo) {
        Usuario usuario = repository.findByCorreo(correo)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                        "Usuario no encontrado"));

        if (!usuario.getActivo()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "El usuario esta desactivado");
        }

        return usuario;
    }

    public void eliminar(Long id) {
        Usuario usuario = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Usuario no encontrado con id: " + id));

        repository.delete(usuario);
    }

    public Usuario validarCredenciales(String correo, String clave) {
        Usuario usuario = repository.findByCorreo(correo)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                        "Correo o contrasena incorrectos"));

        if (!usuario.getActivo()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "El usuario esta desactivado");
        }

        if (!encoder.matches(clave, usuario.getClave())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Correo o contrasena incorrectos");
        }

        return usuario;
    }
}
