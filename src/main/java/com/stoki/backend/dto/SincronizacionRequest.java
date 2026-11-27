
package com.stoki.backend.dto;

import tools.jackson.databind.JsonNode;

import java.time.LocalDateTime;
import java.util.List;

public record SincronizacionRequest(

        String dispositivoId,

        List<OperacionRequest> operaciones

) {

    public record OperacionRequest(

            String idOperacion,

            String entidad,

            String tipoOperacion,

            LocalDateTime fechaCliente,

            JsonNode datos

    ) {
    }
}
