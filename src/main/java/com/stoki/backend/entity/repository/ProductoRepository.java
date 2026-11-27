package com.stoki.backend.repository;

import com.stoki.backend.entity.Producto;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import org.springframework.data.jpa.repository.Query;
import java.math.BigDecimal;
import java.util.Optional;
@Repository
public interface ProductoRepository extends JpaRepository<Producto, Long> {
    long count();
    @Query("SELECT p FROM Producto p WHERE p.stock <= p.stockMinimo")
    List<Producto> obtenerProductosBajoStock();


    @Query("SELECT COALESCE(SUM(p.precio * p.stock), 0) FROM Producto p")
    BigDecimal calcularValorTotalInventario();



    // Buscar un producto verificando que pertenezca a la empresa
    Optional<Producto> findByIdAndEmpresa_Id(
            Long productoId,
            Long empresaId
    );

    // Listar todos los productos de una empresa
    List<Producto> findByEmpresa_Id(Long empresaId);

    // Listar productos ordenados por nombre
    List<Producto> findByEmpresa_IdOrderByNombreAsc(
            Long empresaId
    );

    // Comprobar si un producto existe dentro de una empresa
    boolean existsByIdAndEmpresa_Id(
            Long productoId,
            Long empresaId
    );

    // Buscar productos por nombre dentro de una empresa
    List<Producto> findByEmpresa_IdAndNombreContainingIgnoreCase(
            Long empresaId,
            String nombre
    );

}