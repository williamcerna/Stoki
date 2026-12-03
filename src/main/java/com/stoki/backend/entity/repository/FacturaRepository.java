package com.stoki.backend.repository;

import com.stoki.backend.entity.Factura;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface FacturaRepository extends JpaRepository<Factura, Long> {

    @EntityGraph(attributePaths = {"cliente", "empresa"})
    Optional<Factura> findByIdAndEmpresa_Id(Long id, Long empresaId);

    @EntityGraph(attributePaths = {"cliente", "empresa"})
    List<Factura> findByEmpresa_IdOrderByFechaDesc(Long empresaId);

    long countByEmpresa_Id(Long empresaId);

    // Estadísticas de facturas agrupadas por cliente para la empresa.
    // Devuelve: [clienteId, cantidadFacturas, sumaTotalFacturado]
    @Query("""
        SELECT f.cliente.id, COUNT(f), COALESCE(SUM(f.total), 0)
        FROM Factura f
        WHERE f.empresa.id = :empresaId
          AND f.cliente IS NOT NULL
        GROUP BY f.cliente.id
        """)
    List<Object[]> obtenerResumenComprasPorCliente(
            @Param("empresaId") Long empresaId
    );

    @Query("""
        SELECT COUNT(f), COALESCE(SUM(f.total), 0)
        FROM Factura f
        WHERE f.empresa.id = :empresaId
          AND f.fecha >= :inicio
          AND f.fecha < :fin
        """)
    List<Object[]> obtenerResumenVentas(
            @Param("inicio") LocalDateTime inicio,
            @Param("fin") LocalDateTime fin,
            @Param("empresaId") Long empresaId
    );

    @Query("""
        SELECT f
        FROM Factura f
        LEFT JOIN FETCH f.cliente
        LEFT JOIN FETCH f.empresa
        WHERE f.id = :facturaId
          AND f.empresa.id = :empresaId
        """)
    Optional<Factura> buscarPorIdYEmpresaParaPago(
            @Param("facturaId") Long facturaId,
            @Param("empresaId") Long empresaId
    );
}

