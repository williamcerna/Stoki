package com.stoki.backend.controller;

import com.stoki.backend.dto.PagoRequest;
import com.stoki.backend.dto.PagoResponse;
import com.stoki.backend.dto.ResumenPagoResponse;
import com.stoki.backend.entity.Pago;
import com.stoki.backend.service.PagoService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/pagos")
public class PagoController {

    private final PagoService pagoService;

    public PagoController(PagoService pagoService) {
        this.pagoService = pagoService;
    }

    @PostMapping
    public ResponseEntity<PagoResponse> registrar(
            @RequestBody PagoRequest request) {

        Pago pago = pagoService.registrar(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(convertirRespuesta(pago));
    }

    @GetMapping
    public ResponseEntity<List<PagoResponse>> listarPorEmpresa() {

        List<PagoResponse> pagos =
                pagoService.listarPorEmpresa()
                        .stream()
                        .map(this::convertirRespuesta)
                        .toList();

        return ResponseEntity.ok(pagos);
    }

    @GetMapping("/{id}")
    public ResponseEntity<PagoResponse> obtenerPorId(
            @PathVariable Long id) {

        Pago pago = pagoService.obtenerPorId(id);

        return ResponseEntity.ok(convertirRespuesta(pago));
    }

    @GetMapping("/factura/{facturaId}")
    public ResponseEntity<List<PagoResponse>> listarPorFactura(
            @PathVariable Long facturaId) {

        List<PagoResponse> pagos =
                pagoService.listarPorFactura(facturaId)
                        .stream()
                        .map(this::convertirRespuesta)
                        .toList();

        return ResponseEntity.ok(pagos);
    }

    @GetMapping("/metodo/{metodoPago}")
    public ResponseEntity<List<PagoResponse>> listarPorMetodo(
            @PathVariable String metodoPago) {

        List<PagoResponse> pagos =
                pagoService.listarPorMetodo(metodoPago)
                        .stream()
                        .map(this::convertirRespuesta)
                        .toList();

        return ResponseEntity.ok(pagos);
    }

    @GetMapping("/factura/{facturaId}/resumen")
    public ResponseEntity<ResumenPagoResponse> obtenerResumen(
            @PathVariable Long facturaId) {

        ResumenPagoResponse resumen =
                pagoService.obtenerResumen(facturaId);

        return ResponseEntity.ok(resumen);
    }

    private PagoResponse convertirRespuesta(Pago pago) {

        return new PagoResponse(
                pago.getId(),
                pago.getFacturaId(),
                pago.getMetodoPago(),
                pago.getMonto(),
                pago.getEstado(),
                pago.getFechaPago(),
                pago.getReferencia(),
                pago.getObservaciones(),
                pago.getIdOperacion(),
                pago.getEmpresa().getId(),
                pago.getUsuario().getId(),
                pago.getCaja() != null
                        ? pago.getCaja().getId()
                        : null
        );
    }
}
