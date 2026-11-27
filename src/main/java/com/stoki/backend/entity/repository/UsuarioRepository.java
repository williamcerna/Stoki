
package com.stoki.backend.repository;

import com.stoki.backend.entity.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
@Repository
public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    // Buscar usuario por correo
    @EntityGraph(attributePaths = {"empresa", "rol"})
    Optional<Usuario> findByCorreoIgnoreCase(String correo);

    // Comprobar si el correo ya está registrado
    boolean existsByCorreoIgnoreCase(String correo);

    // Listar usuarios pertenecientes a una empresa
    List<Usuario> findByEmpresa_Id(Long empresaId);

    // Listar usuarios activos de una empresa
    List<Usuario> findByEmpresa_IdAndEstado(
            Long empresaId,
            String estado
    );

    // Buscar usuario por correo y empresa
    Optional<Usuario> findByCorreoIgnoreCaseAndEmpresa_Id(
            String correo,
            Long empresaId
    );
}
