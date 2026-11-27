
package com.stoki.backend.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record PagoResponse(

        Long id,

        Long facturaId,

        String metodoPago,

        BigDecimal monto,

        String estado,

        LocalDateTime fechaPago,

        String referencia,

        String observaciones,

        String idOperacion,

        Long empresaId,

        Long usuarioId,

        Long cajaId

) {
}
