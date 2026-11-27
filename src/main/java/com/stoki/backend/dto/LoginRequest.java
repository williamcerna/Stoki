package com.stoki.backend.dto;

public record LoginRequest(
        String correo,
        String contrasena
) {
}
