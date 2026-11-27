
package com.stoki.backend.controller;

import com.stoki.backend.entity.MovimientoCaja;
import com.stoki.backend.service.MovimientoCajaService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/movimientos-caja")
public class MovimientoCajaController {

    private final MovimientoCajaService movimientoCajaService;

    public MovimientoCajaController(
            MovimientoCajaService movimientoCajaService) {

        this.movimientoCajaService = movimientoCajaService;
    }

    // Registrar un ingreso o egreso
    @PostMapping
    public ResponseEntity<MovimientoCajaResponse> registrar(
            @RequestBody MovimientoCajaRequest request) {

        MovimientoCaja movimiento =
                movimientoCajaService.registrarMovimiento(
                        request.cajaId(),
                        request.empresaId(),
                        request.usuarioId(),
                        request.tipo(),
                        request.categoria(),
                        request.concepto(),
                        request.monto(),
                        request.observaciones(),
                        request.referenciaExterna()
                );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(convertirRespuesta(movimiento));
    }

    // Consultar movimientos de una caja
    @GetMapping("/caja/{cajaId}")
    public ResponseEntity<List<MovimientoCajaResponse>> listarPorCaja(
            @PathVariable Long cajaId,
            @RequestParam Long empresaId) {

        List<MovimientoCajaResponse> movimientos =
                movimientoCajaService
                        .listarPorCaja(cajaId, empresaId)
                        .stream()
                        .map(this::convertirRespuesta)
                        .toList();

        return ResponseEntity.ok(movimientos);
    }

    // Consultar movimientos de una empresa
    @GetMapping("/empresa/{empresaId}")
    public ResponseEntity<List<MovimientoCajaResponse>> listarPorEmpresa(
            @PathVariable Long empresaId) {

        List<MovimientoCajaResponse> movimientos =
                movimientoCajaService.listarPorEmpresa(empresaId)
                        .stream()
                        .map(this::convertirRespuesta)
                        .toList();

        return ResponseEntity.ok(movimientos);
    }

    // Consultar movimientos por tipo
    @GetMapping("/caja/{cajaId}/tipo/{tipo}")
    public ResponseEntity<List<MovimientoCajaResponse>> listarPorTipo(
            @PathVariable Long cajaId,
            @PathVariable String tipo,
            @RequestParam Long empresaId) {

        List<MovimientoCajaResponse> movimientos =
                movimientoCajaService
                        .listarPorTipo(cajaId, empresaId, tipo)
                        .stream()
                        .map(this::convertirRespuesta)
                        .toList();

        return ResponseEntity.ok(movimientos);
    }

    // Consultar resumen de efectivo de una caja
    @GetMapping("/caja/{cajaId}/resumen")
    public ResponseEntity<ResumenCajaResponse> obtenerResumen(
            @PathVariable Long cajaId,
            @RequestParam Long empresaId) {

        BigDecimal ingresos =
                movimientoCajaService.calcularIngresos(
                        cajaId, empresaId
                );

        BigDecimal egresos =
                movimientoCajaService.calcularEgresos(
                        cajaId, empresaId
                );

        BigDecimal efectivoEsperado =
                movimientoCajaService.calcularEfectivoEsperado(
                        cajaId, empresaId
                );

        return ResponseEntity.ok(
                new ResumenCajaResponse(
                        cajaId,
                        ingresos,
                        egresos,
                        efectivoEsperado
                )
        );
    }

    // Convertir entidad a respuesta segura
    private MovimientoCajaResponse convertirRespuesta(
            MovimientoCaja movimiento) {

        return new MovimientoCajaResponse(
                movimiento.getId(),
                movimiento.getTipo(),
                movimiento.getCategoria(),
                movimiento.getConcepto(),
                movimiento.getMonto(),
                movimiento.getFechaMovimiento(),
                movimiento.getObservaciones(),
                movimiento.getOrigen(),
                movimiento.getReferenciaExterna(),
                movimiento.getCaja().getId(),
                movimiento.getEmpresa().getId(),
                movimiento.getUsuario().getId()
        );
    }

    // Datos para registrar un movimiento
    public record MovimientoCajaRequest(
            Long cajaId,
            Long empresaId,
            Long usuarioId,
            String tipo,
            String categoria,
            String concepto,
            BigDecimal monto,
            String observaciones,
            String referenciaExterna
    ) {}

    // Información devuelta por la API
    public record MovimientoCajaResponse(
            Long id,
            String tipo,
            String categoria,
            String concepto,
            BigDecimal monto,
            LocalDateTime fechaMovimiento,
            String observaciones,
            String origen,
            String referenciaExterna,
            Long cajaId,
            Long empresaId,
            Long usuarioId
    ) {}

    // Resumen financiero de caja
    public record ResumenCajaResponse(
            Long cajaId,
            BigDecimal ingresos,
            BigDecimal egresos,
            BigDecimal efectivoEsperado
    ) {}
}
