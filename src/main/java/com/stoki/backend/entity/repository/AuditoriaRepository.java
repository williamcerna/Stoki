
package com.stoki.backend.repository;

import com.stoki.backend.entity.Auditoria;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface AuditoriaRepository
        extends JpaRepository<Auditoria, Long> {

    // Consultar historial de una empresa
    List<Auditoria> findByEmpresa_IdOrderByFechaRegistroDesc(
            Long empresaId
    );

    // Consultar acciones realizadas por un usuario
    List<Auditoria> findByEmpresa_IdAndUsuario_IdOrderByFechaRegistroDesc(
            Long empresaId,
            Long usuarioId
    );

    // Consultar acciones según su tipo
    List<Auditoria> findByEmpresa_IdAndAccionOrderByFechaRegistroDesc(
            Long empresaId,
            String accion
    );

    // Consultar actividades relacionadas con una entidad
    List<Auditoria> findByEmpresa_IdAndEntidadOrderByFechaRegistroDesc(
            Long empresaId,
            String entidad
    );

    // Consultar actividades de un dispositivo
    List<Auditoria> findByEmpresa_IdAndDispositivo_IdOrderByFechaRegistroDesc(
            Long empresaId,
            Long dispositivoId
    );

    // Consultar actividades dentro de un período
    List<Auditoria>
    findByEmpresa_IdAndFechaRegistroBetweenOrderByFechaRegistroDesc(
            Long empresaId,
            LocalDateTime fechaInicio,
            LocalDateTime fechaFin
    );
}
