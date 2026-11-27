
package com.stoki.backend.repository;

import com.stoki.backend.entity.OperacionPendiente;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface OperacionPendienteRepository
        extends JpaRepository<OperacionPendiente, Long> {

    // Buscar una operación por UUID y empresa
    Optional<OperacionPendiente> findByEmpresa_IdAndIdOperacion(
            Long empresaId,
            String idOperacion
    );

    // Comprobar si la operación ya está en la cola
    boolean existsByEmpresa_IdAndIdOperacion(
            Long empresaId,
            String idOperacion
    );

    // Consultar operaciones pendientes de una empresa
    List<OperacionPendiente>
    findByEmpresa_IdAndEstadoOrderByFechaRecepcionAsc(
            Long empresaId,
            String estado
    );

    // Consultar todas las operaciones de una empresa
    List<OperacionPendiente>
    findByEmpresa_IdOrderByFechaRecepcionDesc(
            Long empresaId
    );

    // Consultar operaciones de un dispositivo
    List<OperacionPendiente>
    findByEmpresa_IdAndDispositivoIdOrderByFechaRecepcionDesc(
            Long empresaId,
            String dispositivoId
    );

    // Consultar operaciones por tipo de entidad
    List<OperacionPendiente>
    findByEmpresa_IdAndEntidadOrderByFechaRecepcionDesc(
            Long empresaId,
            String entidad
    );

    // Consultar una operación por UUID
    Optional<OperacionPendiente> findByIdOperacion(
            String idOperacion
    );
}
