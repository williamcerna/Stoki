package com.stoki.backend.service;

import com.stoki.backend.dto.DashboardResponse;
import com.stoki.backend.dto.ProductoBajoStockResponse;
import com.stoki.backend.entity.Producto;
import com.stoki.backend.repository.ProductoRepository;
import com.stoki.backend.repository.ClienteRepository;
import com.stoki.backend.repository.FacturaRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

@Service
public class DashboardService {

    private final ProductoRepository productoRepository;
    private final ClienteRepository clienteRepository;
    private final FacturaRepository facturaRepository;
    private final UsuarioActualService usuarioActualService;

    public DashboardService(
            ProductoRepository productoRepository,
            ClienteRepository clienteRepository,
            FacturaRepository facturaRepository,
            UsuarioActualService usuarioActualService) {

        this.productoRepository = productoRepository;
        this.clienteRepository = clienteRepository;
        this.facturaRepository = facturaRepository;
        this.usuarioActualService = usuarioActualService;
    }

    @Transactional(readOnly = true)
    public DashboardResponse obtenerResumen() {

        Long empresaId = usuarioActualService.obtenerEmpresaIdActual();

        if (empresaId == null) {
            throw new IllegalStateException(
                    "No se pudo identificar la empresa del usuario");
        }

        DashboardResponse respuesta = new DashboardResponse();

        // Productos de la empresa
        List<Producto> productos =
                productoRepository.findByEmpresa_IdOrderByNombreAsc(
                        empresaId);

        respuesta.setTotalProductos((long) productos.size());

        // Clientes de la empresa
        respuesta.setTotalClientes(
                (long) clienteRepository
                        .findByEmpresa_IdOrderByNombreAsc(empresaId)
                        .size());

        // Facturas de la empresa
        respuesta.setTotalFacturas(
                facturaRepository.countByEmpresa_Id(empresaId));

        // Ventas del mes actual
        YearMonth periodo = YearMonth.now();

        respuesta.setVentasDelMes(
                obtenerTotalVentas(
                        periodo.atDay(1).atStartOfDay(),
                        periodo.plusMonths(1).atDay(1).atStartOfDay(),
                        empresaId));

        // Ventas del día actual
        LocalDate hoy = LocalDate.now();

        respuesta.setVentasDelDia(
                obtenerTotalVentas(
                        hoy.atStartOfDay(),
                        hoy.plusDays(1).atStartOfDay(),
                        empresaId));

        // Productos con bajo stock
        List<ProductoBajoStockResponse> productosBajoStock =
                new ArrayList<>();

        // Valor total del inventario
        BigDecimal valorTotal = BigDecimal.ZERO;

        for (Producto producto : productos) {

            Integer stock = producto.getStock();
            Integer stockMinimo = producto.getStockMinimo();
            BigDecimal precio = producto.getPrecio();

            if (stock != null &&
                    stockMinimo != null &&
                    stock <= stockMinimo) {

                productosBajoStock.add(
                        new ProductoBajoStockResponse(
                                producto.getId(),
                                producto.getNombre(),
                                stock,
                                stockMinimo
                        )
                );
            }

            if (stock != null && precio != null) {

                BigDecimal valorProducto =
                        precio.multiply(BigDecimal.valueOf(stock));

                valorTotal = valorTotal.add(valorProducto);
            }
        }

        respuesta.setProductosBajoStock(productosBajoStock);

        respuesta.setValorTotalInventario(valorTotal);

        return respuesta;
    }

    // Obtener ventas por periodo y empresa
    private BigDecimal obtenerTotalVentas(
            java.time.LocalDateTime inicio,
            java.time.LocalDateTime fin,
            Long empresaId) {

        List<Object[]> resultado =
                facturaRepository.obtenerResumenVentas(
                        inicio,
                        fin,
                        empresaId);

        if (resultado == null || resultado.isEmpty()) {
            return BigDecimal.ZERO;
        }

        Object[] datos = resultado.get(0);

        if (datos[1] == null) {
            return BigDecimal.ZERO;
        }

        return new BigDecimal(datos[1].toString());
    }
}

