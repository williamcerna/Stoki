package com.stoki.backend.service;

import com.stoki.backend.dto.ReporteVentasResponse;
import com.stoki.backend.dto.ProductoMasVendidoResponse;

import com.stoki.backend.entity.DetalleFactura;
import com.stoki.backend.entity.Producto;

import com.stoki.backend.repository.FacturaRepository;
import com.stoki.backend.repository.DetalleFacturaRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
public class ReporteVentasService {

    private final DetalleFacturaRepository detalleFacturaRepository;
    private final FacturaRepository facturaRepository;
    private final UsuarioActualService usuarioActualService;

    public ReporteVentasService(
            FacturaRepository facturaRepository,
            DetalleFacturaRepository detalleFacturaRepository,
            UsuarioActualService usuarioActualService) {

        this.facturaRepository = facturaRepository;
        this.detalleFacturaRepository = detalleFacturaRepository;
        this.usuarioActualService = usuarioActualService;
    }

    // REPORTE DE VENTAS DEL DÍA
    @Transactional(readOnly = true)
    public ReporteVentasResponse obtenerVentasDelDia(LocalDate fecha) {

        if (fecha == null) {
            fecha = LocalDate.now();
        }

        return obtenerReporte(
                fecha,
                fecha.plusDays(1),
                fecha.toString());
    }

    // REPORTE DE VENTAS DEL MES
    @Transactional(readOnly = true)
    public ReporteVentasResponse obtenerVentasDelMes(
            int anio,
            int mes) {

        YearMonth periodo = YearMonth.of(anio, mes);

        LocalDate inicio = periodo.atDay(1);
        LocalDate fin = periodo.plusMonths(1).atDay(1);

        return obtenerReporte(
                inicio,
                fin,
                periodo.toString());
    }

    // CONSTRUIR REPORTE POR PERIODO
    private ReporteVentasResponse obtenerReporte(
            LocalDate inicio,
            LocalDate fin,
            String periodo) {

        Long empresaId = obtenerEmpresaIdActual();

        List<Object[]> resultado =
                facturaRepository.obtenerResumenVentas(
                        inicio.atStartOfDay(),
                        fin.atStartOfDay(),
                        empresaId);

        long cantidadFacturas = 0;
        BigDecimal totalVentas = BigDecimal.ZERO;

        if (resultado != null && !resultado.isEmpty()) {

            Object[] datos = resultado.get(0);

            if (datos[0] != null) {
                cantidadFacturas =
                        ((Number) datos[0]).longValue();
            }

            if (datos[1] != null) {
                totalVentas =
                        new BigDecimal(datos[1].toString());
            }
        }

        return new ReporteVentasResponse(
                periodo,
                cantidadFacturas,
                totalVentas);
    }

    // PRODUCTOS MÁS VENDIDOS DE LA EMPRESA
    @Transactional(readOnly = true)
    public List<ProductoMasVendidoResponse>
    obtenerProductosMasVendidos() {

        Long empresaId = obtenerEmpresaIdActual();

        Map<Long, AcumuladoProducto> acumulados =
                new LinkedHashMap<>();

        List<DetalleFactura> detalles =
                detalleFacturaRepository.findAll();

        for (DetalleFactura detalle : detalles) {

            if (detalle.getFactura() == null ||
                    detalle.getFactura().getEmpresa() == null ||
                    !Objects.equals(
                            detalle.getFactura().getEmpresa().getId(),
                            empresaId)) {

                continue;
            }

            Producto producto = detalle.getProducto();

            if (producto == null) {
                continue;
            }

            Long productoId = producto.getId();

            AcumuladoProducto acumulado =
                    acumulados.computeIfAbsent(
                            productoId,
                            id -> new AcumuladoProducto(
                                    producto.getNombre()));

            if (detalle.getCantidad() != null) {
                acumulado.unidades +=
                        detalle.getCantidad().longValue();
            }

            if (detalle.getSubtotal() != null) {
                acumulado.total =
                        acumulado.total.add(detalle.getSubtotal());
            }
        }

        List<Map.Entry<Long, AcumuladoProducto>> ordenados =
                new ArrayList<>(acumulados.entrySet());

        ordenados.sort(
                Comparator.comparingLong(
                                (Map.Entry<Long, AcumuladoProducto> e) ->
                                        e.getValue().unidades)
                        .reversed());

        List<ProductoMasVendidoResponse> respuesta =
                new ArrayList<>();

        for (Map.Entry<Long, AcumuladoProducto> entrada : ordenados) {

            ProductoMasVendidoResponse producto =
                    new ProductoMasVendidoResponse();

            producto.setProductoId(entrada.getKey());
            producto.setNombreProducto(
                    entrada.getValue().nombre);

            producto.setUnidadesVendidas(
                    entrada.getValue().unidades);

            producto.setTotalGenerado(
                    entrada.getValue().total);

            respuesta.add(producto);
        }

        return respuesta;
    }

    // OBTENER EMPRESA ACTUAL
    private Long obtenerEmpresaIdActual() {

        Long empresaId =
                usuarioActualService.obtenerEmpresaIdActual();

        if (empresaId == null) {
            throw new IllegalStateException(
                    "No se pudo identificar la empresa del usuario");
        }

        return empresaId;
    }

    // CLASE AUXILIAR PARA AGRUPAR PRODUCTOS
    private static class AcumuladoProducto {

        private final String nombre;
        private long unidades;
        private BigDecimal total = BigDecimal.ZERO;

        private AcumuladoProducto(String nombre) {
            this.nombre = nombre;
        }
    }
}
