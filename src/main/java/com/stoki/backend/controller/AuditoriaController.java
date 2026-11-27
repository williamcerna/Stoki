
package com.stoki.backend.controller;

import com.stoki.backend.entity.Auditoria;
import com.stoki.backend.service.AuditoriaService;
import com.stoki.backend.service.UsuarioActualService;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/auditoria")
@PreAuthorize("hasRole('ADMINISTRADOR')")
public class AuditoriaController {

    private final AuditoriaService auditoriaService;
    private final UsuarioActualService usuarioActualService;

    public AuditoriaController(
            AuditoriaService auditoriaService,
            UsuarioActualService usuarioActualService) {

        this.auditoriaService = auditoriaService;
        this.usuarioActualService = usuarioActualService;
    }

    // Consultar historial de la empresa autenticada
    @GetMapping
    public ResponseEntity<List<AuditoriaResponse>> listarPorEmpresa() {

        Long empresaId =
                usuarioActualService.obtenerEmpresaIdActual();

        List<AuditoriaResponse> historial =
                auditoriaService.listarPorEmpresa(empresaId)
                        .stream()
                        .map(this::convertirRespuesta)
                        .toList();

        return ResponseEntity.ok(historial);
    }

    // Consultar actividades de un usuario
    @GetMapping("/usuario/{usuarioId}")
    public ResponseEntity<List<AuditoriaResponse>> listarPorUsuario(
            @PathVariable Long usuarioId) {

        Long empresaId =
                usuarioActualService.obtenerEmpresaIdActual();

        List<AuditoriaResponse> historial =
                auditoriaService.listarPorUsuario(
                                empresaId,
                                usuarioId
                        ).stream()
                        .map(this::convertirRespuesta)
                        .toList();

        return ResponseEntity.ok(historial);
    }

    // Filtrar actividades por acción
    @GetMapping("/accion/{accion}")
    public ResponseEntity<List<AuditoriaResponse>> listarPorAccion(
            @PathVariable String accion) {

        Long empresaId =
                usuarioActualService.obtenerEmpresaIdActual();

        List<AuditoriaResponse> historial =
                auditoriaService.listarPorAccion(
                                empresaId,
                                accion
                        ).stream()
                        .map(this::convertirRespuesta)
                        .toList();

        return ResponseEntity.ok(historial);
    }

    // Filtrar actividades por entidad
    @GetMapping("/entidad/{entidad}")
    public ResponseEntity<List<AuditoriaResponse>> listarPorEntidad(
            @PathVariable String entidad) {

        Long empresaId =
                usuarioActualService.obtenerEmpresaIdActual();

        List<AuditoriaResponse> historial =
                auditoriaService.listarPorEntidad(
                                empresaId,
                                entidad
                        ).stream()
                        .map(this::convertirRespuesta)
                        .toList();

        return ResponseEntity.ok(historial);
    }

    // Consultar actividades de un dispositivo
    @GetMapping("/dispositivo/{dispositivoId}")
    public ResponseEntity<List<AuditoriaResponse>> listarPorDispositivo(
            @PathVariable Long dispositivoId) {

        Long empresaId =
                usuarioActualService.obtenerEmpresaIdActual();

        List<AuditoriaResponse> historial =
                auditoriaService.listarPorDispositivo(
                                empresaId,
                                dispositivoId
                        ).stream()
                        .map(this::convertirRespuesta)
                        .toList();

        return ResponseEntity.ok(historial);
    }

    // Consultar actividades por período
    @GetMapping("/periodo")
    public ResponseEntity<List<AuditoriaResponse>> listarPorPeriodo(
            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime fechaInicio,

            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime fechaFin) {

        Long empresaId =
                usuarioActualService.obtenerEmpresaIdActual();

        List<AuditoriaResponse> historial =
                auditoriaService.listarPorPeriodo(
                                empresaId,
                                fechaInicio,
                                fechaFin
                        ).stream()
                        .map(this::convertirRespuesta)
                        .toList();

        return ResponseEntity.ok(historial);
    }

    // Convertir entidad a respuesta
    private AuditoriaResponse convertirRespuesta(
            Auditoria auditoria) {

        return new AuditoriaResponse(
                auditoria.getId(),
                auditoria.getAccion(),
                auditoria.getEntidad(),
                auditoria.getRegistroId(),
                auditoria.getDescripcion(),
                auditoria.getFechaRegistro(),
                auditoria.getEmpresa().getId(),
                auditoria.getUsuario().getId(),
                auditoria.getDispositivo() != null
                        ? auditoria.getDispositivo().getId()
                        : null
        );
    }

    // Respuesta de auditoría
    public record AuditoriaResponse(
            Long id,
            String accion,
            String entidad,
            String registroId,
            String descripcion,
            LocalDateTime fechaRegistro,
            Long empresaId,
            Long usuarioId,
            Long dispositivoId
    ) {}
}
