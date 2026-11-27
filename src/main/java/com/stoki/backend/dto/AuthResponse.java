
package com.stoki.backend.dto;

public record AuthResponse(
        String accessToken,
        String tokenType,
        long expiresIn,
        UsuarioInfo usuario
) {

    public record UsuarioInfo(
            Long id,
            String nombre,
            String correo,
            Long empresaId,
            String empresaNombre,
            String rol
    ) {
    }
}
