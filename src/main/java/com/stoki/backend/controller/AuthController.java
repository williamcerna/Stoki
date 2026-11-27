package com.stoki.backend.controller;

import com.stoki.backend.dto.AuthResponse;
import com.stoki.backend.dto.LoginRequest;
import com.stoki.backend.dto.RegistroRequest;
import com.stoki.backend.service.AuthService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    // Registrar una empresa y su administrador
    @PostMapping("/registro")
    public ResponseEntity<AuthResponse> registrar(
            @RequestBody RegistroRequest request) {

        AuthResponse respuesta = authService.registrar(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(respuesta);
    }

    // Iniciar sesión
    @PostMapping("/login")
    public ResponseEntity<AuthResponse> iniciarSesion(
            @RequestBody LoginRequest request) {

        AuthResponse respuesta =
                authService.iniciarSesion(request);

        return ResponseEntity.ok(respuesta);
    }
}
