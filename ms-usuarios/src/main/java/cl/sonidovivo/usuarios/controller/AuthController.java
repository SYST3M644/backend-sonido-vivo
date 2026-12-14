package cl.sonidovivo.usuarios.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import cl.sonidovivo.usuarios.dto.LoginRequest;
import cl.sonidovivo.usuarios.dto.LoginResponse;
import cl.sonidovivo.usuarios.model.Usuario;
import cl.sonidovivo.usuarios.service.TokenService;
import cl.sonidovivo.usuarios.service.UsuarioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@Tag(name = "Autenticación", description = "Login y tokens JWT")
@RequestMapping("api/auth")
public class AuthController {
    private final UsuarioService usuarioService;
    private final TokenService tokenService;

    public AuthController(UsuarioService usuarioService, TokenService tokenService) {
        this.usuarioService = usuarioService;
        this.tokenService = tokenService;
    }

    @Operation(summary = "Iniciar sesión", description = "Valida correo y contraseña y devuelve los datos del usuario con su token JWT (dura 1 hora).")
    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@RequestBody LoginRequest peticion) {
        Usuario usuario = usuarioService.validarCredenciales(peticion.getCorreo(), peticion.getClave());

        String token = tokenService.generar(usuario);

        LoginResponse respuesta = new LoginResponse(
                usuario.getNombre(),
                usuario.getCorreo(),
                usuario.getRol(),
                usuario.getDireccion(),
                token);

        return ResponseEntity.ok(respuesta);
    }

    @Operation(summary = "Registrar cliente", description = "Crea una cuenta nueva con rol cliente y devuelve su token, para que quede con la sesion iniciada.")
    @PostMapping("/registro")
    public ResponseEntity<LoginResponse> registrar(@RequestBody Usuario datos) {
        Usuario usuario = usuarioService.registrarCliente(datos);

        String token = tokenService.generar(usuario);

        LoginResponse respuesta = new LoginResponse(
                usuario.getNombre(),
                usuario.getCorreo(),
                usuario.getRol(),
                usuario.getDireccion(),
                token);

        return ResponseEntity.status(HttpStatus.CREATED).body(respuesta);
    }

    @Operation(summary = "Guardar direccion", description = "Guarda la direccion de despacho del usuario con sesion iniciada. Cada cliente tiene una sola: la nueva reemplaza a la anterior.")
    @PutMapping("/direccion")
    public ResponseEntity<Usuario> guardarDireccion(@RequestHeader("Authorization") String cabecera, @RequestBody Usuario datos) {
        String correo = tokenService.correoDelToken(cabecera.replace("Bearer ", ""));

        return ResponseEntity.ok(usuarioService.guardarDireccion(correo, datos.getDireccion()));
    }

    @Operation(summary = "Renovar token", description = "Recibe un token que todavia no vence y entrega uno nuevo con otra hora de duracion.")
    @PostMapping("/renovar")
    public ResponseEntity<LoginResponse> renovar(@RequestHeader("Authorization") String cabecera) {
        String correo = tokenService.correoDelToken(cabecera.replace("Bearer ", ""));
        Usuario usuario = usuarioService.buscarPorCorreo(correo);

        String token = tokenService.generar(usuario);

        LoginResponse respuesta = new LoginResponse(
                usuario.getNombre(),
                usuario.getCorreo(),
                usuario.getRol(),
                usuario.getDireccion(),
                token);

        return ResponseEntity.ok(respuesta);
    }
}
