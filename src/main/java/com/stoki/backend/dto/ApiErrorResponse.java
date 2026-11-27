
package com.stoki.backend.dto;

import java.time.LocalDateTime;

public record ApiErrorResponse(

        LocalDateTime fecha,

        int codigo,

        String estado,

        String mensaje,

        String ruta

) {
}
