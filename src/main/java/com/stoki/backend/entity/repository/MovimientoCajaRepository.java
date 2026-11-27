package com.stoki.backend.repository;

import com.stoki.backend.entity.MovimientoCaja;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Repository
public interface MovimientoCajaRepository
        extends JpaRepository<MovimientoCaja, Long> {

    // Listar movimientos de una empresa
    List<MovimientoCaja> findByEmpresa_Id(
            Long empresaId
    );

    // Buscar movimiento por ID y empresa
    Optional<MovimientoCaja> findByIdAndEmpresa_Id(
            Long movimientoId,
            Long empresaId
    );

    // Movimientos de una caja
    List<MovimientoCaja> findByCaja_IdAndEmpresa_Id(
            Long cajaId,
            Long empresaId
    );

    // Contar movimientos de una empresa
    long countByEmpresa_Id(Long empresaId);

    // Verificar referencia externa duplicada
    boolean existsByEmpresa_IdAndReferenciaExterna(
            Long empresaId,
            String referenciaExterna
    );

    // Listar movimientos de una caja ordenados por fecha
    List<MovimientoCaja>
    findByCaja_IdAndEmpresa_IdOrderByFechaMovimientoDesc(
            Long cajaId,
            Long empresaId
    );

    // Listar movimientos de una empresa ordenados por fecha
    List<MovimientoCaja>
    findByEmpresa_IdOrderByFechaMovimientoDesc(
            Long empresaId
    );

    // Filtrar movimientos por tipo
    List<MovimientoCaja>
    findByCaja_IdAndEmpresa_IdAndTipoIgnoreCaseOrderByFechaMovimientoDesc(
            Long cajaId,
            Long empresaId,
            String tipo
    );

    // Sumar movimientos por caja, empresa y tipo
    @Query("""
        SELECT COALESCE(SUM(m.monto), 0)
        FROM MovimientoCaja m
        WHERE m.caja.id = :cajaId
          AND m.empresa.id = :empresaId
          AND UPPER(m.tipo) = UPPER(:tipo)
    """)
    BigDecimal sumarPorCajaYTipo(
            @Param("cajaId") Long cajaId,
            @Param("empresaId") Long empresaId,
            @Param("tipo") String tipo
    );
}
