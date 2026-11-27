
package com.stoki.backend.dto;

import java.time.LocalDateTime;
import java.util.List;

public record SincronizacionResponse(

        String dispositivoId,

        LocalDateTime fechaSincronizacion,

        int totalRecibidas,

        int totalProcesadas,

        int totalPendientes,

        int totalDuplicadas,

        int totalRechazadas,

        List<OperacionResultado> resultados

) {

    public record OperacionResultado(

            String idOperacion,

            String entidad,

            String estado,

            String mensaje

    ) {
    }
}

