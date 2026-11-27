package com.stoki.backend.dto;

import java.math.BigDecimal;

public class ReporteVentasResponse {

    private String periodo;
    private Long cantidadFacturas;
    private BigDecimal totalVentas;

    public ReporteVentasResponse() {
    }

    public ReporteVentasResponse(
            String periodo,
            Long cantidadFacturas,
            BigDecimal totalVentas) {

        this.periodo = periodo;
        this.cantidadFacturas = cantidadFacturas;
        this.totalVentas = totalVentas;
    }

    public String getPeriodo() {
        return periodo;
    }

    public void setPeriodo(String periodo) {
        this.periodo = periodo;
    }

    public Long getCantidadFacturas() {
        return cantidadFacturas;
    }

    public void setCantidadFacturas(Long cantidadFacturas) {
        this.cantidadFacturas = cantidadFacturas;
    }

    public BigDecimal getTotalVentas() {
        return totalVentas;
    }

    public void setTotalVentas(BigDecimal totalVentas) {
        this.totalVentas = totalVentas;
    }
}