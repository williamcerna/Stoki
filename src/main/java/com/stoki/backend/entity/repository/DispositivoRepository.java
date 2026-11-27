
package com.stoki.backend.repository;

import com.stoki.backend.entity.Dispositivo;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DispositivoRepository
        extends JpaRepository<Dispositivo, Long> {

    // Buscar un dispositivo por su identificador y empresa
    Optional<Dispositivo> findByIdentificadorAndEmpresa_Id(
            String identificador,
            Long empresaId
    );

    // Comprobar si un dispositivo ya está registrado
    boolean existsByIdentificadorAndEmpresa_Id(
            String identificador,
            Long empresaId
    );

    // Listar dispositivos de una empresa
    List<Dispositivo> findByEmpresa_IdOrderByFechaRegistroDesc(
            Long empresaId
    );

    // Listar dispositivos por estado
    List<Dispositivo> findByEmpresa_IdAndEstado(
            Long empresaId,
            String estado
    );

    // Consultar dispositivos registrados por un usuario
    List<Dispositivo> findByEmpresa_IdAndUsuarioRegistro_Id(
            Long empresaId,
            Long usuarioId
    );

    // Buscar dispositivos activos
    List<Dispositivo> findByEmpresa_IdAndEstadoOrderByUltimaConexionDesc(
            Long empresaId,
            String estado
    );
}
