package com.stoki.backend.repository;

import com.stoki.backend.entity.Rol;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface RolRepository extends JpaRepository<Rol, Long> {

    // Buscar un rol por su nombre
    Optional<Rol> findByNombreIgnoreCase(String nombre);

    // Comprobar si un rol ya está registrado
    boolean existsByNombreIgnoreCase(String nombre);

    // Consultar los roles activos
    List<Rol> findByActivoTrue();
}
