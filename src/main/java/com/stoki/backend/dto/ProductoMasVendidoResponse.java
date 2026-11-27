package com.stoki.backend.dto;

import java.math.BigDecimal;

public class ProductoMasVendidoResponse {

    private Long productoId;
    private String nombreProducto;
    private Long unidadesVendidas;
    private BigDecimal totalGenerado;

    public ProductoMasVendidoResponse() {
    }

    public ProductoMasVendidoResponse(
            Long productoId,
            String nombreProducto,
            Long unidadesVendidas,
            BigDecimal totalGenerado) {

        this.productoId = productoId;
        this.nombreProducto = nombreProducto;
        this.unidadesVendidas = unidadesVendidas;
        this.totalGenerado = totalGenerado;
    }

    public Long getProductoId() {
        return productoId;
    }

    public void setProductoId(Long productoId) {
        this.productoId = productoId;
    }

    public String getNombreProducto() {
        return nombreProducto;
    }

    public void setNombreProducto(String nombreProducto) {
        this.nombreProducto = nombreProducto;
    }

    public Long getUnidadesVendidas() {
        return unidadesVendidas;
    }

    public void setUnidadesVendidas(Long unidadesVendidas) {
        this.unidadesVendidas = unidadesVendidas;
    }

    public BigDecimal getTotalGenerado() {
        return totalGenerado;
    }

    public void setTotalGenerado(BigDecimal totalGenerado) {
        this.totalGenerado = totalGenerado;
    }
}