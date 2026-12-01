package com.stoki.backend.repository;

import com.stoki.backend.entity.Pago;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;


import com.stoki.backend.entity.Pago;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.math.BigDecimal;

@Repository
public interface PagoRepository extends JpaRepository<Pago, Long> {

    // Pagos de una empresa
    List<Pago> findByEmpresa_Id(Long empresaId);

    // Pagos ordenados por fecha
    List<Pago> findByEmpresa_IdOrderByFechaPagoDesc(
            Long empresaId
    );

    // Buscar pago por ID y empresa
    Optional<Pago> findByIdAndEmpresa_Id(
            Long pagoId,
            Long empresaId
    );

    // Pagos asociados a una factura y empresa
    List<Pago> findByFacturaIdAndEmpresa_Id(
            Long facturaId,
            Long empresaId
    );

    // Pagos asociados a una caja
    List<Pago> findByCaja_IdAndEmpresa_Id(
            Long cajaId,
            Long empresaId
    );

    // Verificar operación duplicada
    boolean existsByEmpresa_IdAndIdOperacion(
            Long empresaId,
            String idOperacion
    );

    // Contar pagos de una empresa
    long countByEmpresa_Id(Long empresaId);

    // Buscar pagos de una factura ordenados por fecha
    List<Pago> findByFacturaIdAndEmpresa_IdOrderByFechaPagoDesc(
            Long facturaId,
            Long empresaId
    );

    // Buscar pagos por método de pago
    List<Pago> findByEmpresa_IdAndMetodoPagoIgnoreCaseOrderByFechaPagoDesc(
            Long empresaId,
            String metodoPago
    );
    @Query("""
    SELECT COALESCE(SUM(p.monto), 0)
    FROM Pago p
    WHERE p.caja.id = :cajaId
      AND p.empresa.id = :empresaId
      AND UPPER(p.metodoPago) = 'EFECTIVO'
      AND UPPER(p.estado) = 'CONFIRMADO'
    """)
    BigDecimal sumarPagosEfectivoPorCaja(
            @Param("cajaId") Long cajaId,
            @Param("empresaId") Long empresaId
    );
    // Sumar pagos confirmados de una factura
    @Query("""
        SELECT COALESCE(SUM(p.monto), 0)
        FROM Pago p
        WHERE p.facturaId = :facturaId
          AND p.empresa.id = :empresaId
          AND UPPER(p.estado) = 'CONFIRMADO'
    """)
    BigDecimal sumarPagosConfirmadosPorFactura(
            @Param("facturaId") Long facturaId,
            @Param("empresaId") Long empresaId
    );

    // Contar pagos por factura, empresa y estado
    long countByFacturaIdAndEmpresa_IdAndEstado(
            Long facturaId,
            Long empresaId,
            String estado
    );
}
