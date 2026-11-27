
package com.stoki.backend.repository;

import com.stoki.backend.entity.Cliente;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ClienteRepository extends JpaRepository<Cliente, Long> {

    // Buscar cliente por ID verificando su empresa
    @EntityGraph(attributePaths = {"empresa"})
    Optional<Cliente> findByIdAndEmpresa_Id(
            Long clienteId,
            Long empresaId
    );

    // Listar clientes de una empresa
    @EntityGraph(attributePaths = {"empresa"})
    List<Cliente> findByEmpresa_IdOrderByNombreAsc(
            Long empresaId
    );

    // Buscar clientes por nombre dentro de una empresa
    @EntityGraph(attributePaths = {"empresa"})
    List<Cliente> findByEmpresa_IdAndNombreContainingIgnoreCase(
            Long empresaId,
            String nombre
    );

    // Comprobar si un cliente pertenece a una empresa
    boolean existsByIdAndEmpresa_Id(
            Long clienteId,
            Long empresaId
    );
}
