package com.stoki.backend.repository;

import com.stoki.backend.entity.DetalleFactura;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface DetalleFacturaRepository extends JpaRepository<DetalleFactura, Long> {

    List<DetalleFactura> findByFacturaId(Long facturaId);

    @Query("""
        SELECT d.producto.id,
               d.producto.nombre,
               SUM(d.cantidad),
               SUM(d.subtotal)
        FROM DetalleFactura d
        GROUP BY d.producto.id, d.producto.nombre
        ORDER BY SUM(d.cantidad) DESC
    """)
    List<Object[]> obtenerProductosMasVendidos();
}