
package com.stoki.backend.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record ComprobanteResponse(

        Long id,

        String numeroComprobante,

        String codigoVerificacion,

        LocalDateTime fechaEmision,

        EmpresaInfo empresa,

        Long facturaId,

        String nombreCliente,

        List<DetalleComprobante> detalles,

        BigDecimal subtotal,

        BigDecimal impuestos,

        BigDecimal total,

        BigDecimal totalPagado,

        BigDecimal saldoPendiente,

        String moneda,

        String estado,

        List<PagoInfo> pagos

) {

    // Información del negocio
    public record EmpresaInfo(

            String nombre,

            String nombreComercial,

            String numeroDocumento,

            String correo,

            String telefono,

            String direccion

    ) {
    }

    // Productos incluidos en el comprobante
    public record DetalleComprobante(

            String nombreProducto,

            BigDecimal cantidad,

            BigDecimal precioUnitario,

            BigDecimal subtotal

    ) {
    }

    // Información de los pagos realizados
    public record PagoInfo(

            String metodoPago,

            BigDecimal monto,

            LocalDateTime fechaPago,

            String referencia

    ) {
    }
}
