
package com.stoki.backend.repository;

import com.stoki.backend.entity.OperacionSincronizada;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface OperacionSincronizadaRepository
        extends JpaRepository<OperacionSincronizada, Long> {

    // Buscar operación por UUID y empresa
    Optional<OperacionSincronizada> findByEmpresa_IdAndIdOperacion(
            Long empresaId,
            String idOperacion
    );

    // Comprobar si una operación ya fue recibida
    boolean existsByEmpresa_IdAndIdOperacion(
            Long empresaId,
            String idOperacion
    );

    // Consultar operaciones de una empresa
    List<OperacionSincronizada>
    findByEmpresa_IdOrderByFechaServidorDesc(
            Long empresaId
    );

    // Consultar operaciones por estado
    List<OperacionSincronizada>
    findByEmpresa_IdAndEstadoOrderByFechaServidorDesc(
            Long empresaId,
            String estado
    );

    // Consultar operaciones enviadas desde un dispositivo
    List<OperacionSincronizada>
    findByEmpresa_IdAndDispositivoIdOrderByFechaServidorDesc(
            Long empresaId,
            String dispositivoId
    );

    // Consultar operaciones de una entidad
    List<OperacionSincronizada>
    findByEmpresa_IdAndEntidadOrderByFechaServidorDesc(
            Long empresaId,
            String entidad
    );
}
