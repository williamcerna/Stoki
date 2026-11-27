
package com.stoki.backend.service;

import com.stoki.backend.entity.Auditoria;
import com.stoki.backend.entity.Dispositivo;
import com.stoki.backend.entity.Empresa;
import com.stoki.backend.entity.Usuario;

import com.stoki.backend.repository.AuditoriaRepository;
import com.stoki.backend.repository.DispositivoRepository;
import com.stoki.backend.repository.EmpresaRepository;
import com.stoki.backend.repository.UsuarioRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;

@Service
@Transactional
public class AuditoriaService {

    private final AuditoriaRepository auditoriaRepository;
    private final EmpresaRepository empresaRepository;
    private final UsuarioRepository usuarioRepository;
    private final DispositivoRepository dispositivoRepository;

    public AuditoriaService(
            AuditoriaRepository auditoriaRepository,
            EmpresaRepository empresaRepository,
            UsuarioRepository usuarioRepository,
            DispositivoRepository dispositivoRepository) {

        this.auditoriaRepository = auditoriaRepository;
        this.empresaRepository = empresaRepository;
        this.usuarioRepository = usuarioRepository;
        this.dispositivoRepository = dispositivoRepository;
    }

    // Registrar una actividad
    public Auditoria registrar(
            Long empresaId,
            Long usuarioId,
            Long dispositivoId,
            String accion,
            String entidad,
            String registroId,
            String descripcion,
            String detallesJson,
            String direccionIp) {

        validarDatos(accion, entidad, descripcion);

        Empresa empresa = obtenerEmpresa(empresaId);
        Usuario usuario = obtenerUsuario(usuarioId, empresaId);

        Dispositivo dispositivo = null;

        if (dispositivoId != null) {
            dispositivo = obtenerDispositivo(
                    dispositivoId,
                    empresaId
            );
        }

        Auditoria auditoria = new Auditoria();

        auditoria.setAccion(
                accion.trim().toUpperCase(Locale.ROOT)
        );

        auditoria.setEntidad(
                entidad.trim().toUpperCase(Locale.ROOT)
        );

        auditoria.setRegistroId(limpiar(registroId));
        auditoria.setDescripcion(descripcion.trim());
        auditoria.setDetallesJson(limpiar(detallesJson));
        auditoria.setDireccionIp(limpiar(direccionIp));

        auditoria.setFechaRegistro(LocalDateTime.now());

        auditoria.setEmpresa(empresa);
        auditoria.setUsuario(usuario);
        auditoria.setDispositivo(dispositivo);

        return auditoriaRepository.save(auditoria);
    }

    // Consultar todo el historial de una empresa
    @Transactional(readOnly = true)
    public List<Auditoria> listarPorEmpresa(Long empresaId) {

        obtenerEmpresa(empresaId);

        return auditoriaRepository
                .findByEmpresa_IdOrderByFechaRegistroDesc(empresaId);
    }

    // Consultar actividades de un usuario
    @Transactional(readOnly = true)
    public List<Auditoria> listarPorUsuario(
            Long empresaId,
            Long usuarioId) {

        obtenerEmpresa(empresaId);
        obtenerUsuario(usuarioId, empresaId);

        return auditoriaRepository
                .findByEmpresa_IdAndUsuario_IdOrderByFechaRegistroDesc(
                        empresaId,
                        usuarioId
                );
    }

    // Consultar actividades según su acción
    @Transactional(readOnly = true)
    public List<Auditoria> listarPorAccion(
            Long empresaId,
            String accion) {

        obtenerEmpresa(empresaId);

        if (accion == null || accion.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La acción es obligatoria"
            );
        }

        return auditoriaRepository
                .findByEmpresa_IdAndAccionOrderByFechaRegistroDesc(
                        empresaId,
                        accion.trim().toUpperCase(Locale.ROOT)
                );
    }

    // Consultar actividades de una entidad
    @Transactional(readOnly = true)
    public List<Auditoria> listarPorEntidad(
            Long empresaId,
            String entidad) {

        obtenerEmpresa(empresaId);

        if (entidad == null || entidad.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La entidad es obligatoria"
            );
        }

        return auditoriaRepository
                .findByEmpresa_IdAndEntidadOrderByFechaRegistroDesc(
                        empresaId,
                        entidad.trim().toUpperCase(Locale.ROOT)
                );
    }

    // Consultar actividades de un dispositivo
    @Transactional(readOnly = true)
    public List<Auditoria> listarPorDispositivo(
            Long empresaId,
            Long dispositivoId) {

        obtenerEmpresa(empresaId);
        obtenerDispositivo(dispositivoId, empresaId);

        return auditoriaRepository
                .findByEmpresa_IdAndDispositivo_IdOrderByFechaRegistroDesc(
                        empresaId,
                        dispositivoId
                );
    }

    // Consultar actividades dentro de un período
    @Transactional(readOnly = true)
    public List<Auditoria> listarPorPeriodo(
            Long empresaId,
            LocalDateTime fechaInicio,
            LocalDateTime fechaFin) {

        obtenerEmpresa(empresaId);

        if (fechaInicio == null ||
                fechaFin == null ||
                fechaInicio.isAfter(fechaFin)) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El período de fechas no es válido"
            );
        }

        return auditoriaRepository
                .findByEmpresa_IdAndFechaRegistroBetweenOrderByFechaRegistroDesc(
                        empresaId,
                        fechaInicio,
                        fechaFin
                );
    }

    // Verificar empresa
    private Empresa obtenerEmpresa(Long empresaId) {

        Empresa empresa = empresaRepository.findById(empresaId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Empresa no encontrada"
                ));

        if (!"ACTIVA".equalsIgnoreCase(empresa.getEstado())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "La empresa está inactiva"
            );
        }

        return empresa;
    }

    // Verificar usuario y pertenencia a la empresa
    private Usuario obtenerUsuario(
            Long usuarioId,
            Long empresaId) {

        Usuario usuario = usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Usuario no encontrado"
                ));

        if (!usuario.getEmpresa().getId().equals(empresaId)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "El usuario no pertenece a esta empresa"
            );
        }

        if (!"ACTIVO".equalsIgnoreCase(usuario.getEstado())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "El usuario está inactivo"
            );
        }

        return usuario;
    }

    // Verificar dispositivo y pertenencia a la empresa
    private Dispositivo obtenerDispositivo(
            Long dispositivoId,
            Long empresaId) {

        Dispositivo dispositivo = dispositivoRepository
                .findById(dispositivoId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Dispositivo no encontrado"
                ));

        if (!dispositivo.getEmpresa().getId().equals(empresaId)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "El dispositivo no pertenece a esta empresa"
            );
        }

        if (!"ACTIVO".equalsIgnoreCase(dispositivo.getEstado())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "El dispositivo está bloqueado"
            );
        }

        return dispositivo;
    }

    // Validar los datos de auditoría
    private void validarDatos(
            String accion,
            String entidad,
            String descripcion) {

        if (accion == null || accion.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La acción es obligatoria"
            );
        }

        if (entidad == null || entidad.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La entidad es obligatoria"
            );
        }

        if (descripcion == null || descripcion.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La descripción es obligatoria"
            );
        }

        if (accion.trim().length() > 40 ||
                entidad.trim().length() > 50 ||
                descripcion.trim().length() > 500) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Uno de los campos supera la longitud permitida"
            );
        }
    }

    // Limpiar campos opcionales
    private String limpiar(String valor) {

        if (valor == null || valor.isBlank()) {
            return null;
        }

        return valor.trim();
    }
}
