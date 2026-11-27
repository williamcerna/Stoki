package com.stoki.backend.repository;

import com.stoki.backend.entity.MovimientoInventario;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface MovimientoRepository
        extends JpaRepository<MovimientoInventario, Long> {

    // Listar movimientos de una empresa
    @EntityGraph(attributePaths = {
            "producto",
            "producto.categoria"
    })
    List<MovimientoInventario> findByEmpresa_IdOrderByFechaDesc(
            Long empresaId
    );

    // Buscar un movimiento dentro de una empresa
    @EntityGraph(attributePaths = {
            "producto",
            "empresa"
    })
    Optional<MovimientoInventario> findByIdAndEmpresa_Id(
            Long movimientoId,
            Long empresaId
    );

    // Contar movimientos de una empresa
    long countByEmpresa_Id(Long empresaId);

    // Listar movimientos de un producto de una empresa
    @EntityGraph(attributePaths = {
            "producto",
            "producto.categoria"
    })
    List<MovimientoInventario> findByEmpresa_IdAndProducto_IdOrderByFechaDesc(
            Long empresaId,
            Long productoId
    );
}
