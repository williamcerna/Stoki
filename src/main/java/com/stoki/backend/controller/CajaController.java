package com.stoki.backend.controller;

import com.stoki.backend.entity.Caja;
import com.stoki.backend.service.CajaService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/cajas")
public class CajaController {

    private final CajaService cajaService;

    public CajaController(CajaService cajaService) {
        this.cajaService = cajaService;
    }

    // Abrir una caja
    @PostMapping("/apertura")
    public ResponseEntity<CajaResponse> abrirCaja(
            @RequestBody AperturaCajaRequest request) {

        Caja caja = cajaService.abrirCaja(
                request.nombre(),
                request.montoInicial(),
                request.observaciones(),
                request.empresaId(),
                request.usuarioId()
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(convertirRespuesta(caja));
    }

    // Listar cajas de una empresa
    @GetMapping
    public ResponseEntity<List<CajaResponse>> listarPorEmpresa(
            @RequestParam Long empresaId) {

        List<CajaResponse> cajas =
                cajaService.listarPorEmpresa(empresaId)
                        .stream()
                        .map(this::convertirRespuesta)
                        .toList();

        return ResponseEntity.ok(cajas);
    }

    // Consultar caja por ID
    @GetMapping("/{id}")
    public ResponseEntity<CajaResponse> obtenerPorId(
            @PathVariable Long id,
            @RequestParam Long empresaId) {

        Caja caja = cajaService.obtenerPorId(id, empresaId);

        return ResponseEntity.ok(convertirRespuesta(caja));
    }

    // Consultar caja abierta
    @GetMapping("/abierta")
    public ResponseEntity<CajaResponse> obtenerCajaAbierta(
            @RequestParam Long empresaId) {

        Caja caja = cajaService.obtenerCajaAbierta(empresaId);

        return ResponseEntity.ok(convertirRespuesta(caja));
    }

    // Consultar cajas según su estado
    @GetMapping("/estado")
    public ResponseEntity<List<CajaResponse>> listarPorEstado(
            @RequestParam Long empresaId,
            @RequestParam String estado) {

        List<CajaResponse> cajas =
                cajaService.listarPorEstado(empresaId, estado)
                        .stream()
                        .map(this::convertirRespuesta)
                        .toList();

        return ResponseEntity.ok(cajas);
    }

    // Cerrar una caja
    @PostMapping("/{id}/cierre")
    public ResponseEntity<CajaResponse> cerrarCaja(
            @PathVariable Long id,
            @RequestBody CierreCajaRequest request) {

        Caja caja = cajaService.cerrarCaja(
                id,
                request.empresaId(),
                request.usuarioId(),
                request.montoContado(),
                request.observaciones()
        );

        return ResponseEntity.ok(convertirRespuesta(caja));
    }

    // Convertir entidad a respuesta
    private CajaResponse convertirRespuesta(Caja caja) {

        return new CajaResponse(
                caja.getId(),
                caja.getNombre(),
                caja.getMontoInicial(),
                caja.getMontoContadoCierre(),
                caja.getEstado(),
                caja.getFechaApertura(),
                caja.getFechaCierre(),
                caja.getObservacionesApertura(),
                caja.getObservacionesCierre(),
                caja.getEmpresa().getId(),
                caja.getUsuarioApertura().getId(),
                caja.getUsuarioCierre() != null
                        ? caja.getUsuarioCierre().getId()
                        : null
        );
    }

    // Datos para apertura
    public record AperturaCajaRequest(
            String nombre,
            BigDecimal montoInicial,
            String observaciones,
            Long empresaId,
            Long usuarioId
    ) {}

    // Datos para cierre
    public record CierreCajaRequest(
            BigDecimal montoContado,
            String observaciones,
            Long empresaId,
            Long usuarioId
    ) {}

    // Respuesta de caja
    public record CajaResponse(
            Long id,
            String nombre,
            BigDecimal montoInicial,
            BigDecimal montoContadoCierre,
            String estado,
            LocalDateTime fechaApertura,
            LocalDateTime fechaCierre,
            String observacionesApertura,
            String observacionesCierre,
            Long empresaId,
            Long usuarioAperturaId,
            Long usuarioCierreId
    ) {}
}
