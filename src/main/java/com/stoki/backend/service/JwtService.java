package com.stoki.backend.service;

import com.stoki.backend.entity.Usuario;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.time.Instant;
import java.util.Date;

@Service
public class JwtService {

    private final SecretKey signingKey;
    private final long expirationMs;

    public JwtService(
            @Value("${app.jwt.secret}") String secret,
            @Value("${app.jwt.expiration-ms:86400000}") long expirationMs) {

        if (expirationMs <= 0) {
            throw new IllegalArgumentException(
                    "La duración del token debe ser positiva"
            );
        }

        try {
            byte[] keyBytes = Decoders.BASE64.decode(secret);
            this.signingKey = Keys.hmacShaKeyFor(keyBytes);
        } catch (IllegalArgumentException e) {
            throw new IllegalStateException(
                    "La clave JWT debe ser Base64 y tener al menos 32 bytes",
                    e
            );
        }

        this.expirationMs = expirationMs;
    }

    // Generar token para el usuario autenticado
    public String generarToken(Usuario usuario) {

        Instant ahora = Instant.now();
        Instant expiracion = ahora.plusMillis(expirationMs);

        return Jwts.builder()
                .subject(usuario.getCorreo())
                .claim("usuarioId", usuario.getId())
                .claim("empresaId", usuario.getEmpresa().getId())
                .claim("rol", usuario.getRol().getNombre())
                .issuedAt(Date.from(ahora))
                .expiration(Date.from(expiracion))
                .signWith(signingKey)
                .compact();
    }

    // Extraer correo del token
    public String obtenerCorreoDelToken(String token) {
        return obtenerClaims(token).getSubject();
    }

    // Extraer ID del usuario
    public Long obtenerUsuarioIdDelToken(String token) {
        return obtenerNumeroDelToken(token, "usuarioId");
    }

    // Extraer ID de la empresa
    public Long obtenerEmpresaIdDelToken(String token) {
        return obtenerNumeroDelToken(token, "empresaId");
    }

    // Extraer rol del usuario
    public String obtenerRolDelToken(String token) {
        return obtenerClaims(token).get("rol", String.class);
    }

    // Validar token y comprobar que pertenece al correo indicado
    public boolean esTokenValido(String token, String correo) {

        try {
            Claims claims = obtenerClaims(token);

            return correo != null
                    && correo.equalsIgnoreCase(claims.getSubject())
                    && claims.getExpiration() != null
                    && claims.getExpiration().after(new Date());

        } catch (JwtException | IllegalArgumentException e) {
            return false;
        }
    }

    // Obtener duración del token en segundos
    public long obtenerTiempoExpiracionEnSegundos() {
        return expirationMs / 1000;
    }

    // Obtener información firmada del token
    private Claims obtenerClaims(String token) {

        return Jwts.parser()
                .verifyWith(signingKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    // Obtener identificadores numéricos de los claims
    private Long obtenerNumeroDelToken(String token, String nombre) {

        Object valor = obtenerClaims(token).get(nombre);

        if (valor instanceof Number numero) {
            return numero.longValue();
        }

        throw new IllegalArgumentException(
                "El token no contiene un identificador válido: " + nombre
        );
    }
}
