package com.stoki.backend.service;

import com.stoki.backend.entity.Producto;
import com.stoki.backend.entity.Empresa;
import com.stoki.backend.entity.MovimientoInventario;

import com.stoki.backend.repository.ProductoRepository;
import com.stoki.backend.repository.MovimientoRepository;
import com.stoki.backend.repository.EmpresaRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional
public class MovimientoService {

    private final ProductoRepository productoRepository;
    private final MovimientoRepository movimientoRepository;
    private final EmpresaRepository empresaRepository;
    private final UsuarioActualService usuarioActualService;
    private final AuditoriaService auditoriaService;

    public MovimientoService(
            ProductoRepository productoRepository,
            MovimientoRepository movimientoRepository,
            EmpresaRepository empresaRepository,
            UsuarioActualService usuarioActualService,
            AuditoriaService auditoriaService) {

        this.productoRepository = productoRepository;
        this.movimientoRepository = movimientoRepository;
        this.empresaRepository = empresaRepository;
        this.usuarioActualService = usuarioActualService;
        this.auditoriaService = auditoriaService;
    }

    // ==========================================
    // REGISTRAR MOVIMIENTO DE INVENTARIO
    // ==========================================

    public MovimientoInventario registrarMovimiento(
            Long productoId,
            String tipo,
            Integer cantidad,
            String observacion) {

        Empresa empresa = obtenerEmpresaActual();

        Long usuarioId =
                usuarioActualService.obtenerUsuarioIdActual();

        if (usuarioId == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "No se pudo identificar al usuario autenticado");
        }

        if (productoId == null || productoId <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Debe indicar un producto válido");
        }

        if (cantidad == null || cantidad <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La cantidad debe ser mayor que cero");
        }

        tipo = tipo == null ? "" : tipo.toUpperCase().trim();

        if (!tipo.equals("ENTRADA")
                && !tipo.equals("SALIDA")
                && !tipo.equals("AJUSTE")) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Tipo de movimiento no válido");
        }

        // Buscar producto dentro de la empresa autenticada
        Producto producto = productoRepository
                .findByIdAndEmpresa_Id(productoId, empresa.getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Producto no encontrado en esta empresa"));

        if (producto.getStock() == null ||
                producto.getStock() < 0) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El stock del producto no es válido");
        }

        // Aplicar el movimiento
        switch (tipo) {

            case "ENTRADA":

                if (producto.getStock() > Integer.MAX_VALUE - cantidad) {
                    throw new ResponseStatusException(
                            HttpStatus.BAD_REQUEST,
                            "La cantidad supera el límite permitido");
                }

                producto.setStock(producto.getStock() + cantidad);
                break;

            case "SALIDA":

                if (producto.getStock() < cantidad) {
                    throw new ResponseStatusException(
                            HttpStatus.BAD_REQUEST,
                            "No hay suficientes existencias");
                }

                producto.setStock(producto.getStock() - cantidad);
                break;

            case "AJUSTE":

                producto.setStock(cantidad);
                break;

            default:

                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Tipo de movimiento no válido");
        }

        productoRepository.save(producto);

        // Crear movimiento
        MovimientoInventario movimiento =
                new MovimientoInventario();

        movimiento.setProducto(producto);
        movimiento.setEmpresa(empresa);
        movimiento.setTipo(tipo);
        movimiento.setCantidad(cantidad);
        movimiento.setObservacion(
                observacion == null || observacion.isBlank()
                        ? null
                        : observacion.trim()
        );

        MovimientoInventario guardado =
                movimientoRepository.save(movimiento);

        // Registrar auditoría
        auditoriaService.registrar(
                empresa.getId(),
                usuarioId,
                null,
                "CREAR",
                "MOVIMIENTO_INVENTARIO",
                String.valueOf(guardado.getId()),
                "Movimiento de inventario tipo " + tipo
                        + " de " + cantidad
                        + " unidades del producto: "
                        + producto.getNombre(),
                null,
                null
        );

        return guardado;
    }

    // ==========================================
    // OBTENER EMPRESA DEL USUARIO AUTENTICADO
    // ==========================================

    private Empresa obtenerEmpresaActual() {

        Long empresaId =
                usuarioActualService.obtenerEmpresaIdActual();

        if (empresaId == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "No se pudo identificar la empresa del usuario");
        }

        return empresaRepository.findById(empresaId)
                .filter(empresa ->
                        "ACTIVA".equalsIgnoreCase(empresa.getEstado()))
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "La empresa no existe o está inactiva"));
    }
}
