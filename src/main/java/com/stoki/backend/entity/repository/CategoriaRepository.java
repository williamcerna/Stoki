package com.stoki.backend.repository;

import com.stoki.backend.entity.Categoria;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;
@Repository
public interface CategoriaRepository extends JpaRepository<Categoria, Long> {


    // Buscar categoría verificando la empresa
    Optional<Categoria> findByIdAndEmpresa_Id(
            Long categoriaId,
            Long empresaId
    );

    // Listar categorías de una empresa
    List<Categoria> findByEmpresa_Id(Long empresaId);

    // Listar categorías ordenadas
    List<Categoria> findByEmpresa_IdOrderByNombreAsc(
            Long empresaId
    );

    // Comprobar que una categoría pertenece a una empresa
    boolean existsByIdAndEmpresa_Id(
            Long categoriaId,
            Long empresaId
    );

}