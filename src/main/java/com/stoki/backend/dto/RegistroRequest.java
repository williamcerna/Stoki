
package com.stoki.backend.dto;

public record RegistroRequest(
        String nombreEmpresa,
        String nombreUsuario,
        String correo,
        String contrasena,
        String telefono
) {
}
