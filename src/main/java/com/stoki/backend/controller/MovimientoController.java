package com.stoki.backend.controller;

import com.stoki.backend.dto.MovimientoResponse;
import com.stoki.backend.entity.MovimientoInventario;
import com.stoki.backend.repository.MovimientoRepository;
import com.stoki.backend.service.MovimientoService;
import com.stoki.backend.service.UsuarioActualService;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/movimientos")
@CrossOrigin(origins = "*")
@PreAuthorize("hasAnyRole('ADMINISTRADOR', 'VENDEDOR')")
public class MovimientoController {

    private final MovimientoService movimientoService;
    private final MovimientoRepository movimientoRepository;
    private final UsuarioActualService usuarioActualService;

    public MovimientoController(
            MovimientoService movimientoService,
            MovimientoRepository movimientoRepository,
            UsuarioActualService usuarioActualService) {

        this.movimientoService = movimientoService;
        this.movimientoRepository = movimientoRepository;
        this.usuarioActualService = usuarioActualService;
    }

    // REGISTRAR MOVIMIENTO DE INVENTARIO
    @PostMapping("/{productoId}")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public MovimientoInventario registrarMovimiento(
            @PathVariable Long productoId,
            @RequestBody MovimientoInventario movimiento) {

        if (movimiento == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Debe proporcionar los datos del movimiento");
        }

        return movimientoService.registrarMovimiento(
                productoId,
                movimiento.getTipo(),
                movimiento.getCantidad(),
                movimiento.getObservacion()
        );
    }

    // LISTAR MOVIMIENTOS DE LA EMPRESA AUTENTICADA
    @GetMapping
    public List<MovimientoResponse> listarMovimientos() {

        Long empresaId =
                usuarioActualService.obtenerEmpresaIdActual();

        if (empresaId == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "No se pudo identificar la empresa del usuario");
        }

        return movimientoRepository
                .findByEmpresa_IdOrderByFechaDesc(empresaId)
                .stream()
                .map(this::convertirADTO)
                .toList();
    }

    // CONSULTAR MOVIMIENTOS DE UN PRODUCTO
    @GetMapping("/producto/{productoId}")
    public List<MovimientoResponse> listarPorProducto(
            @PathVariable Long productoId) {

        Long empresaId =
                usuarioActualService.obtenerEmpresaIdActual();

        if (empresaId == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "No se pudo identificar la empresa del usuario");
        }

        return movimientoRepository
                .findByEmpresa_IdAndProducto_IdOrderByFechaDesc(
                        empresaId,
                        productoId)
                .stream()
                .map(this::convertirADTO)
                .toList();
    }

    // CONVERTIR ENTIDAD A DTO
    private MovimientoResponse convertirADTO(
            MovimientoInventario movimiento) {

        String categoriaNombre = null;

        if (movimiento.getProducto().getCategoria() != null) {
            categoriaNombre =
                    movimiento.getProducto()
                            .getCategoria()
                            .getNombre();
        }

        return new MovimientoResponse(
                movimiento.getId(),
                movimiento.getProducto().getId(),
                movimiento.getProducto().getNombre(),
                categoriaNombre,
                movimiento.getTipo(),
                movimiento.getCantidad(),
                movimiento.getObservacion(),
                movimiento.getFecha()
        );
    }
}
