package com.stoki.backend.repository;

import com.stoki.backend.entity.Caja;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CajaRepository extends JpaRepository<Caja, Long> {

    List<Caja> findByEmpresa_IdOrderByFechaAperturaDesc(
            Long empresaId
    );

    List<Caja> findByEmpresa_IdAndEstadoOrderByFechaAperturaDesc(
            Long empresaId,
            String estado
    );

    Optional<Caja> findTopByEmpresa_IdAndEstadoOrderByFechaAperturaDesc(
            Long empresaId,
            String estado
    );

    boolean existsByEmpresa_IdAndEstado(
            Long empresaId,
            String estado
    );
}