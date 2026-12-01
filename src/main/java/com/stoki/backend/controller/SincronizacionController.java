
package com.stoki.backend.controller;

import com.stoki.backend.dto.SincronizacionRequest;
import com.stoki.backend.dto.SincronizacionResponse;

import com.stoki.backend.entity.OperacionPendiente;
import com.stoki.backend.entity.OperacionSincronizada;

import com.stoki.backend.service.SincronizacionService;
import com.stoki.backend.service.ProcesadorSincronizacionService;
import com.stoki.backend.service.UsuarioActualService;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/sincronizacion")
@PreAuthorize("hasAnyRole('ADMINISTRADOR', 'VENDEDOR')")
public class SincronizacionController {

    private final SincronizacionService sincronizacionService;
    private final UsuarioActualService usuarioActualService;
    private final ProcesadorSincronizacionService procesadorService;

    public SincronizacionController(
            SincronizacionService sincronizacionService,
            UsuarioActualService usuarioActualService,
            ProcesadorSincronizacionService procesadorService) {

        this.sincronizacionService = sincronizacionService;
        this.usuarioActualService = usuarioActualService;
        this.procesadorService = procesadorService;
    }

    @PostMapping
    public ResponseEntity<SincronizacionResponse> recibirOperaciones(
            @RequestBody SincronizacionRequest request) {

        Long empresaId =
                usuarioActualService.obtenerEmpresaIdActual();

        Long usuarioId =
                usuarioActualService.obtenerUsuarioIdActual();

        SincronizacionResponse response =
                sincronizacionService.recibirOperaciones(
                        request,
                        empresaId,
                        usuarioId
                );

        return ResponseEntity.ok(response);
    }

    @GetMapping("/pendientes")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public ResponseEntity<List<OperacionPendienteResponse>>
    listarPendientes() {

        Long empresaId =
                usuarioActualService.obtenerEmpresaIdActual();

        List<OperacionPendienteResponse> response =
                sincronizacionService.listarPendientes(empresaId)
                        .stream()
                        .map(this::convertirPendiente)
                        .toList();

        return ResponseEntity.ok(response);
    }

    @GetMapping("/historial")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public ResponseEntity<List<OperacionSincronizadaResponse>>
    listarHistorial() {

        Long empresaId =
                usuarioActualService.obtenerEmpresaIdActual();

        List<OperacionSincronizadaResponse> response =
                sincronizacionService.listarHistorial(empresaId)
                        .stream()
                        .map(this::convertirHistorial)
                        .toList();

        return ResponseEntity.ok(response);
    }

    @GetMapping("/dispositivo/{dispositivoId}")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public ResponseEntity<List<OperacionPendienteResponse>>
    listarPorDispositivo(@PathVariable String dispositivoId) {

        Long empresaId =
                usuarioActualService.obtenerEmpresaIdActual();

        List<OperacionPendienteResponse> response =
                sincronizacionService.listarPorDispositivo(
                                empresaId,
                                dispositivoId
                        )
                        .stream()
                        .map(this::convertirPendiente)
                        .toList();

        return ResponseEntity.ok(response);
    }

    @PostMapping("/procesar")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public ResponseEntity<Map<String, Object>>
    procesarOperaciones() {

        Long empresaId =
                usuarioActualService.obtenerEmpresaIdActual();

        List<Map<String, Object>> resultados =
                procesadorService.procesarProductos(empresaId);

        long procesadas = resultados.stream()
                .filter(r ->
                        "PROCESADA".equals(r.get("estado")))
                .count();

        return ResponseEntity.ok(
                Map.of(
                        "mensaje",
                        "Procesamiento de sincronización finalizado",
                        "totalProcesadas",
                        procesadas,
                        "resultados",
                        resultados
                )
        );
    }

    private OperacionPendienteResponse convertirPendiente(
            OperacionPendiente operacion) {

        return new OperacionPendienteResponse(
                operacion.getId(),
                operacion.getIdOperacion(),
                operacion.getDispositivoId(),
                operacion.getEntidad(),
                operacion.getTipoOperacion(),
                operacion.getEstado(),
                operacion.getFechaCliente(),
                operacion.getFechaRecepcion(),
                operacion.getFechaProcesamiento(),
                operacion.getMensajeResultado()
        );
    }

    private OperacionSincronizadaResponse convertirHistorial(
            OperacionSincronizada operacion) {

        return new OperacionSincronizadaResponse(
                operacion.getId(),
                operacion.getIdOperacion(),
                operacion.getDispositivoId(),
                operacion.getEntidad(),
                operacion.getTipoOperacion(),
                operacion.getEstado(),
                operacion.getFechaCliente(),
                operacion.getFechaServidor(),
                operacion.getMensajeResultado()
        );
    }

    public record OperacionPendienteResponse(
            Long id,
            String idOperacion,
            String dispositivoId,
            String entidad,
            String tipoOperacion,
            String estado,
            java.time.LocalDateTime fechaCliente,
            java.time.LocalDateTime fechaRecepcion,
            java.time.LocalDateTime fechaProcesamiento,
            String mensajeResultado
    ) {
    }

    public record OperacionSincronizadaResponse(
            Long id,
            String idOperacion,
            String dispositivoId,
            String entidad,
            String tipoOperacion,
            String estado,
            java.time.LocalDateTime fechaCliente,
            java.time.LocalDateTime fechaServidor,
            String mensajeResultado
    ) {
    }
}
