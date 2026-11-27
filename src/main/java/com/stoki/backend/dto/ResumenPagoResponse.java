package com.stoki.backend.dto;

import java.math.BigDecimal;

public record ResumenPagoResponse(
        Long facturaId,
        BigDecimal totalFactura,
        BigDecimal totalPagado,
        BigDecimal saldoPendiente,
        String estado,
        long cantidadPagos
) {
}
