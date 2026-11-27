package com.stoki.backend.controller;

import com.stoki.backend.dto.FacturaRequest;
import com.stoki.backend.entity.Factura;
import com.stoki.backend.repository.FacturaRepository;
import com.stoki.backend.service.FacturaService;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import com.stoki.backend.dto.FacturaResponse;

@RestController
@RequestMapping("/api/facturas")
@CrossOrigin(origins = "*")
public class FacturaController {

    private final FacturaService facturaService;
    private final FacturaRepository facturaRepository;

    public FacturaController(
            FacturaService facturaService,
            FacturaRepository facturaRepository) {

        this.facturaService = facturaService;
        this.facturaRepository = facturaRepository;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Factura registrarFactura(@RequestBody FacturaRequest request) {
        return facturaService.registrarFactura(request);
    }

    @GetMapping
    public List<FacturaResponse> listarFacturas() {
        return facturaService.listarFacturasCompletas();
    }

    @GetMapping("/{id}")
    public FacturaResponse obtenerFactura(@PathVariable Long id) {
        return facturaService.obtenerFacturaCompleta(id);
    }
}