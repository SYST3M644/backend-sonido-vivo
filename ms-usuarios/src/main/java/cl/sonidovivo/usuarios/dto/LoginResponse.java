package cl.sonidovivo.usuarios.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class LoginResponse {
    private String nombre;
    private String correo;
    private String rol;
    private String direccion;
    private String token;
}
