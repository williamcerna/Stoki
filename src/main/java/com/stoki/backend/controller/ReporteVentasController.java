package com.stoki.backend.controller;

import com.stoki.backend.dto.ReporteVentasResponse;
import com.stoki.backend.service.ReporteVentasService;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

import com.stoki.backend.dto.ProductoMasVendidoResponse;
import java.util.List;

@RestController
@RequestMapping("/api/reportes")
@CrossOrigin(origins = "*")
public class ReporteVentasController {

    private final ReporteVentasService reporteVentasService;

    public ReporteVentasController(
            ReporteVentasService reporteVentasService) {
        this.reporteVentasService = reporteVentasService;
    }

    @GetMapping("/ventas/dia")
    public ReporteVentasResponse ventasDelDia(
            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate fecha) {

        return reporteVentasService.obtenerVentasDelDia(fecha);
    }

    @GetMapping("/ventas/mes")
    public ReporteVentasResponse ventasDelMes(
            @RequestParam int anio,
            @RequestParam int mes) {

        return reporteVentasService.obtenerVentasDelMes(anio, mes);
    }



    @GetMapping("/productos-mas-vendidos")
    public List<ProductoMasVendidoResponse> productosMasVendidos() {
        return reporteVentasService.obtenerProductosMasVendidos();
    }
}