
package com.stoki.backend.security;

import com.stoki.backend.entity.Usuario;
import com.stoki.backend.repository.UsuarioRepository;
import com.stoki.backend.service.JwtService;

import io.jsonwebtoken.JwtException;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;
import java.util.Locale;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final UsuarioRepository usuarioRepository;

    public JwtAuthenticationFilter(
            JwtService jwtService,
            UsuarioRepository usuarioRepository) {

        this.jwtService = jwtService;
        this.usuarioRepository = usuarioRepository;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain)
            throws ServletException, IOException {

        String authorizationHeader =
                request.getHeader("Authorization");

        // Si no hay token, continuar.
        // Spring Security decidirá si la ruta es pública o protegida.
        if (authorizationHeader == null ||
                !authorizationHeader.startsWith("Bearer ")) {

            filterChain.doFilter(request, response);
            return;
        }

        String token = authorizationHeader.substring(7).trim();

        if (token.isBlank()) {
            SecurityContextHolder.clearContext();
            filterChain.doFilter(request, response);
            return;
        }

        try {

            // 1. Obtener correo desde el token
            String correo = jwtService.obtenerCorreoDelToken(token);

            if (correo == null || correo.isBlank()) {
                throw new IllegalArgumentException(
                        "El token no contiene un correo válido"
                );
            }

            // 2. Buscar usuario y cargar empresa y rol
            Usuario usuario = usuarioRepository
                    .findByCorreoIgnoreCase(correo)
                    .orElseThrow(() -> new IllegalArgumentException(
                            "Usuario no encontrado"
                    ));

            // 3. Comprobar la validez del token
            if (!jwtService.esTokenValido(
                    token,
                    usuario.getCorreo())) {

                throw new IllegalArgumentException(
                        "Token inválido o expirado"
                );
            }

            // 4. Comprobar estado del usuario
            if (!"ACTIVO".equalsIgnoreCase(usuario.getEstado())) {
                throw new IllegalArgumentException(
                        "Usuario inactivo"
                );
            }

            // 5. Comprobar estado de la empresa
            if (usuario.getEmpresa() == null ||
                    !"ACTIVA".equalsIgnoreCase(
                            usuario.getEmpresa().getEstado())) {

                throw new IllegalArgumentException(
                        "Empresa inactiva"
                );
            }

            // 6. Comprobar que el rol exista y esté activo
            if (usuario.getRol() == null ||
                    !Boolean.TRUE.equals(
                            usuario.getRol().getActivo())) {

                throw new IllegalArgumentException(
                        "Rol inexistente o inactivo"
                );
            }

            // 7. Obtener identificadores del token
            Long usuarioIdToken =
                    jwtService.obtenerUsuarioIdDelToken(token);

            Long empresaIdToken =
                    jwtService.obtenerEmpresaIdDelToken(token);

            String rolToken =
                    jwtService.obtenerRolDelToken(token);

            // 8. Comparar los datos del token con PostgreSQL
            if (!usuario.getId().equals(usuarioIdToken)) {
                throw new IllegalArgumentException(
                        "El identificador de usuario no coincide"
                );
            }

            if (!usuario.getEmpresa().getId()
                    .equals(empresaIdToken)) {

                throw new IllegalArgumentException(
                        "La empresa del token no coincide"
                );
            }

            String rolActual = usuario.getRol()
                    .getNombre()
                    .trim()
                    .toUpperCase(Locale.ROOT);

            if (rolToken == null ||
                    !rolActual.equals(
                            rolToken.trim().toUpperCase(Locale.ROOT))) {

                throw new IllegalArgumentException(
                        "El rol del token no coincide"
                );
            }

            // 9. Crear autoridad de Spring Security
            String autoridad = "ROLE_" + rolActual;

            UsernamePasswordAuthenticationToken authentication =
                    new UsernamePasswordAuthenticationToken(
                            usuario.getCorreo(),
                            null,
                            List.of(
                                    new SimpleGrantedAuthority(autoridad)
                            )
                    );

            authentication.setDetails(
                    new WebAuthenticationDetailsSource()
                            .buildDetails(request)
            );

            // 10. Registrar usuario autenticado
            SecurityContextHolder.getContext()
                    .setAuthentication(authentication);

        } catch (JwtException | IllegalArgumentException e) {

            // Un token incorrecto nunca debe autenticar
            SecurityContextHolder.clearContext();
        }

        filterChain.doFilter(request, response);
    }
}
