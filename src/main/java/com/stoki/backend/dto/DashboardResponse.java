package com.stoki.backend.dto;

import java.math.BigDecimal;
import java.util.List;
import com.stoki.backend.dto.ProductoBajoStockResponse;

public class DashboardResponse {
    private List<ProductoBajoStockResponse> productosBajoStock;
    private Long totalProductos;
    private Long totalClientes;
    private Long totalFacturas;
    private BigDecimal ventasDelMes;
    private BigDecimal valorTotalInventario;
    private BigDecimal ventasDelDia;
    public List<ProductoBajoStockResponse> getProductosBajoStock() {
        return productosBajoStock;
    }


    public BigDecimal getValorTotalInventario() {
        return valorTotalInventario;
    }
    public BigDecimal getVentasDelDia() {
        return ventasDelDia;
    }

    public void setVentasDelDia(BigDecimal ventasDelDia) {
        this.ventasDelDia = ventasDelDia;
    }

    public void setValorTotalInventario(BigDecimal valorTotalInventario) {
        this.valorTotalInventario = valorTotalInventario;
    }

    public void setProductosBajoStock(
            List<ProductoBajoStockResponse> productosBajoStock) {
        this.productosBajoStock = productosBajoStock;
    }

    public DashboardResponse() {
    }

    public Long getTotalProductos() {
        return totalProductos;
    }

    public void setTotalProductos(Long totalProductos) {
        this.totalProductos = totalProductos;
    }

    public Long getTotalClientes() {
        return totalClientes;
    }

    public void setTotalClientes(Long totalClientes) {
        this.totalClientes = totalClientes;
    }

    public Long getTotalFacturas() {
        return totalFacturas;
    }

    public void setTotalFacturas(Long totalFacturas) {
        this.totalFacturas = totalFacturas;
    }

    public BigDecimal getVentasDelMes() {
        return ventasDelMes;
    }

    public void setVentasDelMes(BigDecimal ventasDelMes) {
        this.ventasDelMes = ventasDelMes;
    }
}