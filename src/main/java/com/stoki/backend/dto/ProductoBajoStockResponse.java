package com.stoki.backend.dto;

public class ProductoBajoStockResponse {

    private Long id;
    private String nombre;
    private Integer stockActual;
    private Integer stockMinimo;

    public ProductoBajoStockResponse() {
    }

    public ProductoBajoStockResponse(Long id, String nombre,
                                     Integer stockActual, Integer stockMinimo) {
        this.id = id;
        this.nombre = nombre;
        this.stockActual = stockActual;
        this.stockMinimo = stockMinimo;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public Integer getStockActual() {
        return stockActual;
    }

    public void setStockActual(Integer stockActual) {
        this.stockActual = stockActual;
    }

    public Integer getStockMinimo() {
        return stockMinimo;
    }

    public void setStockMinimo(Integer stockMinimo) {
        this.stockMinimo = stockMinimo;
    }
}