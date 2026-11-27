package com.stoki.backend.dto;

import java.time.LocalDateTime;

public class MovimientoResponse {

    private Long id;
    private Long productoId;
    private String nombreProducto;
    private String categoriaNombre;
    private String tipo;
    private Integer cantidad;
    private String observacion;
    private LocalDateTime fecha;

    public MovimientoResponse() {
    }

    public MovimientoResponse(
            Long id,
            Long productoId,
            String nombreProducto,
            String categoriaNombre,
            String tipo,
            Integer cantidad,
            String observacion,
            LocalDateTime fecha) {

        this.id = id;
        this.productoId = productoId;
        this.nombreProducto = nombreProducto;
        this.categoriaNombre = categoriaNombre;
        this.tipo = tipo;
        this.cantidad = cantidad;
        this.observacion = observacion;
        this.fecha = fecha;
    }

    public Long getId() {
        return id;
    }

    public Long getProductoId() {
        return productoId;
    }

    public String getNombreProducto() {
        return nombreProducto;
    }

    public String getCategoriaNombre() {
        return categoriaNombre;
    }

    public String getTipo() {
        return tipo;
    }

    public Integer getCantidad() {
        return cantidad;
    }

    public String getObservacion() {
        return observacion;
    }

    public LocalDateTime getFecha() {
        return fecha;
    }
}
