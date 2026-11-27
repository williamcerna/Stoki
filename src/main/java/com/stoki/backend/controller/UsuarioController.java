
package com.stoki.backend.controller;

import com.stoki.backend.entity.Usuario;
import com.stoki.backend.service.UsuarioService;
import com.stoki.backend.service.UsuarioActualService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import org.springframework.security.access.prepost.PreAuthorize;

import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/usuarios")
@PreAuthorize("hasRole('ADMINISTRADOR')")
public class UsuarioController {

    private final UsuarioService usuarioService;
    private final UsuarioActualService usuarioActualService;

    public UsuarioController(
            UsuarioService usuarioService,
            UsuarioActualService usuarioActualService) {

        this.usuarioService = usuarioService;
        this.usuarioActualService = usuarioActualService;
    }

    // Registrar usuario dentro de la empresa autenticada
    @PostMapping
    public ResponseEntity<UsuarioResponse> registrar(
            @RequestBody UsuarioRegistroRequest request) {

        Long empresaId =
                usuarioActualService.obtenerEmpresaIdActual();

        Usuario usuario = new Usuario();
        usuario.setNombre(request.nombre());
        usuario.setCorreo(request.correo());
        usuario.setTelefono(request.telefono());

        Usuario nuevoUsuario = usuarioService.registrar(
                usuario,
                empresaId,
                request.rolId(),
                request.contrasena()
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(convertirRespuesta(nuevoUsuario));
    }

    // Listar usuarios de la empresa autenticada
    @GetMapping
    public ResponseEntity<List<UsuarioResponse>> listarPorEmpresa() {

        Long empresaId =
                usuarioActualService.obtenerEmpresaIdActual();

        List<UsuarioResponse> usuarios =
                usuarioService.listarPorEmpresa(empresaId)
                        .stream()
                        .map(this::convertirRespuesta)
                        .toList();

        return ResponseEntity.ok(usuarios);
    }

    // Consultar usuario por ID
    @GetMapping("/{id}")
    public ResponseEntity<UsuarioResponse> obtenerPorId(
            @PathVariable Long id) {

        Long empresaId =
                usuarioActualService.obtenerEmpresaIdActual();

        Usuario usuario =
                usuarioService.obtenerPorId(id, empresaId);

        return ResponseEntity.ok(
                convertirRespuesta(usuario)
        );
    }

    // Actualizar usuario
    @PutMapping("/{id}")
    public ResponseEntity<UsuarioResponse> actualizar(
            @PathVariable Long id,
            @RequestBody UsuarioActualizacionRequest request) {

        Long empresaId =
                usuarioActualService.obtenerEmpresaIdActual();

        Usuario datos = new Usuario();
        datos.setNombre(request.nombre());
        datos.setCorreo(request.correo());
        datos.setTelefono(request.telefono());

        Usuario actualizado = usuarioService.actualizar(
                id,
                empresaId,
                datos
        );

        return ResponseEntity.ok(
                convertirRespuesta(actualizado)
        );
    }

    // Cambiar estado del usuario
    @PatchMapping("/{id}/estado")
    public ResponseEntity<UsuarioResponse> cambiarEstado(
            @PathVariable Long id,
            @RequestBody CambioEstadoRequest request) {

        Long empresaId =
                usuarioActualService.obtenerEmpresaIdActual();

        Long usuarioActual =
                usuarioActualService.obtenerUsuarioIdActual();

        if (id.equals(usuarioActual) &&
                "INACTIVO".equalsIgnoreCase(request.estado())) {

            return ResponseEntity.badRequest().build();
        }

        Usuario usuario = usuarioService.cambiarEstado(
                id,
                empresaId,
                request.estado()
        );

        return ResponseEntity.ok(
                convertirRespuesta(usuario)
        );
    }

    // Crear respuesta sin contraseñas ni hashes
    private UsuarioResponse convertirRespuesta(Usuario usuario) {

        return new UsuarioResponse(
                usuario.getId(),
                usuario.getNombre(),
                usuario.getCorreo(),
                usuario.getTelefono(),
                usuario.getEstado(),
                usuario.getEmpresa().getId(),
                usuario.getRol().getId()
        );
    }

    // Datos para registrar usuario
    public record UsuarioRegistroRequest(
            String nombre,
            String correo,
            String contrasena,
            String telefono,
            Long rolId
    ) {}

    // Datos para actualizar usuario
    public record UsuarioActualizacionRequest(
            String nombre,
            String correo,
            String telefono
    ) {}

    // Solicitud para cambiar estado
    public record CambioEstadoRequest(
            String estado
    ) {}

    // Respuesta segura
    public record UsuarioResponse(
            Long id,
            String nombre,
            String correo,
            String telefono,
            String estado,
            Long empresaId,
            Long rolId
    ) {}
}
