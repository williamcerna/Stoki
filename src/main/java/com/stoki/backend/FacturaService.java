package com.stoki.backend.service;

import com.stoki.backend.dto.FacturaRequest;
import com.stoki.backend.dto.FacturaResponse;
import com.stoki.backend.entity.*;
import com.stoki.backend.repository.*;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Service
public class FacturaService {

    private final FacturaRepository facturaRepository;
    private final DetalleFacturaRepository detalleFacturaRepository;
    private final ClienteRepository clienteRepository;
    private final ProductoRepository productoRepository;
    private final MovimientoRepository movimientoRepository;
    private final EmpresaRepository empresaRepository;
    private final UsuarioActualService usuarioActualService;
    private final AuditoriaService auditoriaService;

    public FacturaService(
            FacturaRepository facturaRepository,
            DetalleFacturaRepository detalleFacturaRepository,
            ClienteRepository clienteRepository,
            ProductoRepository productoRepository,
            MovimientoRepository movimientoRepository,
            EmpresaRepository empresaRepository,
            UsuarioActualService usuarioActualService,
            AuditoriaService auditoriaService) {

        this.facturaRepository = facturaRepository;
        this.detalleFacturaRepository = detalleFacturaRepository;
        this.clienteRepository = clienteRepository;
        this.productoRepository = productoRepository;
        this.movimientoRepository = movimientoRepository;
        this.empresaRepository = empresaRepository;
        this.usuarioActualService = usuarioActualService;
        this.auditoriaService = auditoriaService;
    }

    // REGISTRAR FACTURA
    @Transactional
    public Factura registrarFactura(FacturaRequest request) {

        Empresa empresa = obtenerEmpresaActual();

        if (request == null ||
                request.getClienteId() == null ||
                request.getDetalles() == null ||
                request.getDetalles().isEmpty()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Debe indicar un cliente y al menos un producto");
        }

        Long usuarioId =
                usuarioActualService.obtenerUsuarioIdActual();

        if (usuarioId == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "No se pudo identificar al usuario autenticado");
        }

        Cliente cliente = clienteRepository
                .findByIdAndEmpresa_Id(
                        request.getClienteId(),
                        empresa.getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Cliente no encontrado en esta empresa"));

        Factura factura = new Factura();
        factura.setCliente(cliente);
        factura.setEmpresa(empresa);
        factura.setTotal(BigDecimal.ZERO);

        factura = facturaRepository.save(factura);

        BigDecimal total = BigDecimal.ZERO;

        for (FacturaRequest.DetalleRequest item : request.getDetalles()) {

            if (item == null ||
                    item.getProductoId() == null ||
                    item.getCantidad() == null ||
                    item.getCantidad() <= 0) {

                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Producto y cantidad deben ser válidos");
            }

            Producto producto = productoRepository
                    .findByIdAndEmpresa_Id(
                            item.getProductoId(),
                            empresa.getId())
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND,
                            "Producto no encontrado en esta empresa"));

            if (producto.getStock() == null ||
                    producto.getStock() < item.getCantidad()) {

                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Inventario insuficiente para: "
                                + producto.getNombre());
            }

            BigDecimal precio = producto.getPrecio();

            if (precio == null ||
                    precio.compareTo(BigDecimal.ZERO) < 0) {

                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "El precio del producto no es válido");
            }

            BigDecimal subtotal = precio.multiply(
                    BigDecimal.valueOf(item.getCantidad()));

            DetalleFactura detalle = new DetalleFactura();
            detalle.setFactura(factura);
            detalle.setProducto(producto);
            detalle.setCantidad(item.getCantidad());
            detalle.setPrecioUnitario(precio);
            detalle.setSubtotal(subtotal);

            detalleFacturaRepository.save(detalle);

            total = total.add(subtotal);

            // DESCONTAR EXISTENCIAS
            producto.setStock(
                    producto.getStock() - item.getCantidad());

            productoRepository.save(producto);

            // REGISTRAR MOVIMIENTO DE INVENTARIO
            MovimientoInventario movimiento =
                    new MovimientoInventario();

            movimiento.setProducto(producto);
            movimiento.setEmpresa(empresa);
            movimiento.setTipo("SALIDA");
            movimiento.setCantidad(item.getCantidad());
            movimiento.setObservacion(
                    "Venta mediante factura #" + factura.getId());

            MovimientoInventario movimientoGuardado =
                    movimientoRepository.save(movimiento);

            // AUDITAR MOVIMIENTO GENERADO POR LA FACTURA
            auditoriaService.registrar(
                    empresa.getId(),
                    usuarioId,
                    null,
                    "CREAR",
                    "MOVIMIENTO_INVENTARIO",
                    String.valueOf(movimientoGuardado.getId()),
                    "Movimiento de inventario tipo SALIDA de "
                            + item.getCantidad()
                            + " unidades del producto: "
                            + producto.getNombre()
                            + " generado por factura #"
                            + factura.getId(),
                    null,
                    null
            );
        }

        factura.setTotal(total);

        Factura guardada = facturaRepository.save(factura);

        // AUDITAR CREACIÓN DE FACTURA
        auditoriaService.registrar(
                empresa.getId(),
                usuarioId,
                null,
                "CREAR",
                "FACTURA",
                String.valueOf(guardada.getId()),
                "Se creó la factura #" + guardada.getId()
                        + " por un total de $" + total,
                null,
                null
        );

        return guardada;
    }

    // OBTENER FACTURA COMPLETA
    @Transactional(readOnly = true)
    public FacturaResponse obtenerFacturaCompleta(Long facturaId) {

        Long empresaId = obtenerEmpresaIdActual();

        Factura factura = facturaRepository
                .findByIdAndEmpresa_Id(facturaId, empresaId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Factura no encontrada"));

        return construirRespuesta(factura);
    }

    // LISTAR FACTURAS DE LA EMPRESA
    @Transactional(readOnly = true)
    public List<FacturaResponse> listarFacturasCompletas() {

        Long empresaId = obtenerEmpresaIdActual();

        List<Factura> facturas =
                facturaRepository.findByEmpresa_IdOrderByFechaDesc(
                        empresaId);

        List<FacturaResponse> respuestas = new ArrayList<>();

        for (Factura factura : facturas) {
            respuestas.add(construirRespuesta(factura));
        }

        return respuestas;
    }

    // CONSTRUIR RESPUESTA
    private FacturaResponse construirRespuesta(Factura factura) {

        FacturaResponse respuesta = new FacturaResponse();

        respuesta.setId(factura.getId());
        respuesta.setNombreCliente(factura.getCliente().getNombre());
        respuesta.setCorreoCliente(factura.getCliente().getCorreo());
        respuesta.setFecha(factura.getFecha());
        respuesta.setTotal(factura.getTotal());

        List<FacturaResponse.DetalleResponse> detalles =
                new ArrayList<>();

        List<DetalleFactura> productos =
                detalleFacturaRepository.findByFacturaId(
                        factura.getId());

        for (DetalleFactura producto : productos) {

            FacturaResponse.DetalleResponse detalle =
                    new FacturaResponse.DetalleResponse();

            detalle.setNombreProducto(
                    producto.getProducto().getNombre());

            detalle.setCantidad(producto.getCantidad());
            detalle.setPrecioUnitario(producto.getPrecioUnitario());
            detalle.setSubtotal(producto.getSubtotal());

            detalles.add(detalle);
        }

        respuesta.setDetalles(detalles);

        return respuesta;
    }

    // EMPRESA DEL USUARIO AUTENTICADO
    private Empresa obtenerEmpresaActual() {

        Long empresaId = obtenerEmpresaIdActual();

        return empresaRepository.findById(empresaId)
                .filter(empresa ->
                        "ACTIVA".equalsIgnoreCase(empresa.getEstado()))
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "La empresa no existe o está inactiva"));
    }

    private Long obtenerEmpresaIdActual() {

        Long empresaId =
                usuarioActualService.obtenerEmpresaIdActual();

        if (empresaId == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "No se pudo identificar la empresa del usuario");
        }

        return empresaId;
    }
}
