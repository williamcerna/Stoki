
package com.stoki.backend.repository;

import com.stoki.backend.entity.Empresa;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface EmpresaRepository extends JpaRepository<Empresa, Long> {

    // Buscar empresa por correo
    Optional<Empresa> findByCorreoIgnoreCase(String correo);

    // Comprobar si existe una empresa con ese documento
    boolean existsByNumeroDocumento(String numeroDocumento);

    // Comprobar si existe una empresa con ese nombre comercial
    boolean existsByNombreComercialIgnoreCase(String nombreComercial);
}
