package com.stoki.backend.repository;

import com.stoki.backend.entity.Comprobante;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ComprobanteRepository extends JpaRepository<Comprobante, Long> {

    List<Comprobante> findByEmpresa_Id(Long empresaId);

    List<Comprobante> findByEmpresa_IdOrderByFechaEmisionDesc(Long empresaId);

    Optional<Comprobante> findByIdAndEmpresa_Id(Long id, Long empresaId);

    List<Comprobante> findByFacturaIdAndEmpresa_IdOrderByFechaEmisionDesc(
            Long facturaId, Long empresaId
    );

    Optional<Comprobante> findByNumeroComprobanteAndEmpresa_Id(
            String numeroComprobante, Long empresaId
    );

    Optional<Comprobante> findByCodigoVerificacion(String codigoVerificacion);

    boolean existsByEmpresa_IdAndIdOperacion(Long empresaId, String idOperacion);

    long countByEmpresa_Id(Long empresaId);
}