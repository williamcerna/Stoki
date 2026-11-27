
package com.stoki.backend.service;

import com.stoki.backend.entity.Usuario;
import com.stoki.backend.repository.UsuarioRepository;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional(readOnly = true)
public class UsuarioActualService {

    private final UsuarioRepository usuarioRepository;

    public UsuarioActualService(UsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }

    // Obtener los datos del usuario autenticado
    public UsuarioActual obtenerUsuarioActual() {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null ||
                !authentication.isAuthenticated() ||
                authentication.getPrincipal() == null ||
                "anonymousUser".equals(authentication.getPrincipal())) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "El usuario no está autenticado"
            );
        }

        String correo = authentication.getName();

        Usuario usuario = usuarioRepository
                .findByCorreoIgnoreCase(correo)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "El usuario autenticado no existe"
                ));

        if (!"ACTIVO".equalsIgnoreCase(usuario.getEstado())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "La cuenta del usuario está inactiva"
            );
        }

        if (!"ACTIVA".equalsIgnoreCase(
                usuario.getEmpresa().getEstado())) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "La empresa está inactiva"
            );
        }

        if (usuario.getRol() == null ||
                !Boolean.TRUE.equals(usuario.getRol().getActivo())) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "El rol del usuario está inactivo"
            );
        }

        return new UsuarioActual(
                usuario.getId(),
                usuario.getNombre(),
                usuario.getCorreo(),
                usuario.getEmpresa().getId(),
                usuario.getEmpresa().getNombre(),
                usuario.getRol().getNombre()
        );
    }

    // Obtener únicamente el ID de la empresa autenticada
    public Long obtenerEmpresaIdActual() {
        return obtenerUsuarioActual().empresaId();
    }

    // Obtener únicamente el ID del usuario autenticado
    public Long obtenerUsuarioIdActual() {
        return obtenerUsuarioActual().usuarioId();
    }

    // Datos seguros del usuario autenticado
    public record UsuarioActual(
            Long usuarioId,
            String nombre,
            String correo,
            Long empresaId,
            String empresaNombre,
            String rol
    ) {
    }
}
