
package com.stoki.backend.controller;

import com.stoki.backend.dto.ComprobanteResponse;
import com.stoki.backend.entity.Comprobante;
import com.stoki.backend.entity.Empresa;
import com.stoki.backend.service.ComprobanteService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/comprobantes")
public class ComprobanteController {

    private final ComprobanteService comprobanteService;

    public ComprobanteController(
            ComprobanteService comprobanteService) {

        this.comprobanteService = comprobanteService;
    }

    // Listar comprobantes de una empresa
    @GetMapping
    public ResponseEntity<List<ComprobanteResponse>> listarPorEmpresa(
            @RequestParam Long empresaId) {

        List<ComprobanteResponse> comprobantes =
                comprobanteService.listarPorEmpresa(empresaId)
                        .stream()
                        .map(this::convertirRespuesta)
                        .toList();

        return ResponseEntity.ok(comprobantes);
    }

    // Consultar comprobante por ID
    @GetMapping("/{id}")
    public ResponseEntity<ComprobanteResponse> obtenerPorId(
            @PathVariable Long id,
            @RequestParam Long empresaId) {

        Comprobante comprobante =
                comprobanteService.obtenerPorId(id, empresaId);

        return ResponseEntity.ok(
                convertirRespuesta(comprobante)
        );
    }

    // Consultar comprobantes de una factura
    @GetMapping("/factura/{facturaId}")
    public ResponseEntity<List<ComprobanteResponse>> listarPorFactura(
            @PathVariable Long facturaId,
            @RequestParam Long empresaId) {

        List<ComprobanteResponse> comprobantes =
                comprobanteService.listarPorFactura(
                                facturaId,
                                empresaId
                        ).stream()
                        .map(this::convertirRespuesta)
                        .toList();

        return ResponseEntity.ok(comprobantes);
    }

    // Buscar comprobante por número
    @GetMapping("/numero/{numero}")
    public ResponseEntity<ComprobanteResponse> buscarPorNumero(
            @PathVariable String numero,
            @RequestParam Long empresaId) {

        Comprobante comprobante =
                comprobanteService.buscarPorNumero(
                        numero,
                        empresaId
                );

        return ResponseEntity.ok(
                convertirRespuesta(comprobante)
        );
    }

    // Verificar comprobante mediante su código
    @GetMapping("/verificar/{codigo}")
    public ResponseEntity<ComprobanteResponse> verificarCodigo(
            @PathVariable String codigo) {

        Comprobante comprobante =
                comprobanteService.verificarCodigo(codigo);

        return ResponseEntity.ok(
                convertirRespuesta(comprobante)
        );
    }

    // Convertir entidad a DTO
    private ComprobanteResponse convertirRespuesta(
            Comprobante comprobante) {

        Empresa empresa = comprobante.getEmpresa();

        ComprobanteResponse.EmpresaInfo empresaInfo =
                new ComprobanteResponse.EmpresaInfo(
                        empresa.getNombre(),
                        empresa.getNombreComercial(),
                        empresa.getNumeroDocumento(),
                        empresa.getCorreo(),
                        empresa.getTelefono(),
                        empresa.getDireccion()
                );

        return new ComprobanteResponse(
                comprobante.getId(),
                comprobante.getNumeroComprobante(),
                comprobante.getCodigoVerificacion(),
                comprobante.getFechaEmision(),
                empresaInfo,
                comprobante.getFacturaId(),
                null,
                List.of(),
                comprobante.getSubtotal(),
                comprobante.getImpuestos(),
                comprobante.getTotal(),
                null,
                null,
                comprobante.getMoneda(),
                comprobante.getEstado(),
                List.of()
        );
    }
}
