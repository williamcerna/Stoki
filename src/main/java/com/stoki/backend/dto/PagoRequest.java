package com.stoki.backend.dto;

import java.math.BigDecimal;

public record PagoRequest(
        Long facturaId,
        String metodoPago,
        BigDecimal monto,
        String referencia,
        String observaciones,
        String idOperacion,
        Long cajaId
) {
}
