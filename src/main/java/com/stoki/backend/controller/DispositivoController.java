
package com.stoki.backend.controller;

import com.stoki.backend.entity.Dispositivo;
import com.stoki.backend.service.DispositivoService;
import com.stoki.backend.service.UsuarioActualService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/dispositivos")
@PreAuthorize("hasRole('ADMINISTRADOR')")
public class DispositivoController {

    private final DispositivoService dispositivoService;
    private final UsuarioActualService usuarioActualService;

    public DispositivoController(
            DispositivoService dispositivoService,
            UsuarioActualService usuarioActualService) {

        this.dispositivoService = dispositivoService;
        this.usuarioActualService = usuarioActualService;
    }

    // Registrar dispositivo en la empresa autenticada
    @PostMapping
    public ResponseEntity<DispositivoResponse> registrar(
            @RequestBody DispositivoRequest request) {

        Long empresaId =
                usuarioActualService.obtenerEmpresaIdActual();

        Long usuarioId =
                usuarioActualService.obtenerUsuarioIdActual();

        Dispositivo dispositivo = dispositivoService.registrar(
                request.identificador(),
                request.nombre(),
                request.plataforma(),
                request.versionAplicacion(),
                empresaId,
                usuarioId
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(convertirRespuesta(dispositivo));
    }

    // Listar dispositivos de la empresa autenticada
    @GetMapping
    public ResponseEntity<List<DispositivoResponse>> listarPorEmpresa() {

        Long empresaId =
                usuarioActualService.obtenerEmpresaIdActual();

        List<DispositivoResponse> dispositivos =
                dispositivoService.listarPorEmpresa(empresaId)
                        .stream()
                        .map(this::convertirRespuesta)
                        .toList();

        return ResponseEntity.ok(dispositivos);
    }

    // Consultar dispositivo
    @GetMapping("/{id}")
    public ResponseEntity<DispositivoResponse> obtenerPorId(
            @PathVariable Long id) {

        Long empresaId =
                usuarioActualService.obtenerEmpresaIdActual();

        Dispositivo dispositivo =
                dispositivoService.obtenerPorId(id, empresaId);

        return ResponseEntity.ok(
                convertirRespuesta(dispositivo)
        );
    }

    // Consultar dispositivos activos
    @GetMapping("/activos")
    public ResponseEntity<List<DispositivoResponse>> listarActivos() {

        Long empresaId =
                usuarioActualService.obtenerEmpresaIdActual();

        List<DispositivoResponse> dispositivos =
                dispositivoService.listarActivos(empresaId)
                        .stream()
                        .map(this::convertirRespuesta)
                        .toList();

        return ResponseEntity.ok(dispositivos);
    }

    // Bloquear dispositivo
    @PatchMapping("/{id}/bloquear")
    public ResponseEntity<DispositivoResponse> bloquear(
            @PathVariable Long id) {

        Long empresaId =
                usuarioActualService.obtenerEmpresaIdActual();

        Dispositivo dispositivo =
                dispositivoService.bloquear(id, empresaId);

        return ResponseEntity.ok(
                convertirRespuesta(dispositivo)
        );
    }

    // Reactivar dispositivo
    @PatchMapping("/{id}/reactivar")
    public ResponseEntity<DispositivoResponse> reactivar(
            @PathVariable Long id) {

        Long empresaId =
                usuarioActualService.obtenerEmpresaIdActual();

        Dispositivo dispositivo =
                dispositivoService.reactivar(id, empresaId);

        return ResponseEntity.ok(
                convertirRespuesta(dispositivo)
        );
    }

    // Actualizar última conexión
    @PatchMapping("/conexion")
    public ResponseEntity<DispositivoResponse> actualizarConexion(
            @RequestBody ConexionRequest request) {

        Long empresaId =
                usuarioActualService.obtenerEmpresaIdActual();

        Dispositivo dispositivo =
                dispositivoService.actualizarUltimaConexion(
                        request.identificador(),
                        empresaId
                );

        return ResponseEntity.ok(
                convertirRespuesta(dispositivo)
        );
    }

    // Convertir entidad a respuesta
    private DispositivoResponse convertirRespuesta(
            Dispositivo dispositivo) {

        return new DispositivoResponse(
                dispositivo.getId(),
                dispositivo.getIdentificador(),
                dispositivo.getNombre(),
                dispositivo.getPlataforma(),
                dispositivo.getVersionAplicacion(),
                dispositivo.getEstado(),
                dispositivo.getFechaRegistro(),
                dispositivo.getUltimaConexion(),
                dispositivo.getEmpresa().getId(),
                dispositivo.getUsuarioRegistro().getId()
        );
    }

    public record DispositivoRequest(
            String identificador,
            String nombre,
            String plataforma,
            String versionAplicacion
    ) {}

    public record ConexionRequest(
            String identificador
    ) {}

    public record DispositivoResponse(
            Long id,
            String identificador,
            String nombre,
            String plataforma,
            String versionAplicacion,
            String estado,
            LocalDateTime fechaRegistro,
            LocalDateTime ultimaConexion,
            Long empresaId,
            Long usuarioRegistroId
    ) {}
}
