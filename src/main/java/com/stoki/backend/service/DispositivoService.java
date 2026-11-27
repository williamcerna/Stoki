
package com.stoki.backend.service;

import com.stoki.backend.entity.Dispositivo;
import com.stoki.backend.entity.Empresa;
import com.stoki.backend.entity.Usuario;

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
import java.util.UUID;

@Service
@Transactional
public class DispositivoService {

    private final DispositivoRepository dispositivoRepository;
    private final EmpresaRepository empresaRepository;
    private final UsuarioRepository usuarioRepository;

    public DispositivoService(
            DispositivoRepository dispositivoRepository,
            EmpresaRepository empresaRepository,
            UsuarioRepository usuarioRepository) {

        this.dispositivoRepository = dispositivoRepository;
        this.empresaRepository = empresaRepository;
        this.usuarioRepository = usuarioRepository;
    }

    // Registrar un dispositivo
    public Dispositivo registrar(
            String identificador,
            String nombre,
            String plataforma,
            String versionAplicacion,
            Long empresaId,
            Long usuarioId) {

        validarDatos(identificador, nombre, plataforma);

        String uuid;

        try {
            uuid = UUID.fromString(
                    identificador.trim()
            ).toString();

        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El identificador debe ser un UUID válido"
            );
        }

        Empresa empresa = obtenerEmpresa(empresaId);
        Usuario usuario = obtenerUsuario(usuarioId, empresaId);

        // Evitar registrar dos veces el mismo dispositivo
        if (dispositivoRepository
                .existsByIdentificadorAndEmpresa_Id(uuid, empresaId)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "El dispositivo ya está registrado en esta empresa"
            );
        }

        Dispositivo dispositivo = new Dispositivo();

        dispositivo.setIdentificador(uuid);
        dispositivo.setNombre(nombre.trim());
        dispositivo.setPlataforma(
                plataforma.trim().toUpperCase(Locale.ROOT)
        );
        dispositivo.setVersionAplicacion(
                limpiar(versionAplicacion)
        );
        dispositivo.setEstado("ACTIVO");
        dispositivo.setUltimaConexion(LocalDateTime.now());

        dispositivo.setEmpresa(empresa);
        dispositivo.setUsuarioRegistro(usuario);

        return dispositivoRepository.save(dispositivo);
    }

    // Listar dispositivos de una empresa
    @Transactional(readOnly = true)
    public List<Dispositivo> listarPorEmpresa(Long empresaId) {

        obtenerEmpresa(empresaId);

        return dispositivoRepository
                .findByEmpresa_IdOrderByFechaRegistroDesc(empresaId);
    }

    // Consultar un dispositivo
    @Transactional(readOnly = true)
    public Dispositivo obtenerPorId(
            Long dispositivoId,
            Long empresaId) {

        obtenerEmpresa(empresaId);

        return dispositivoRepository.findById(dispositivoId)
                .filter(dispositivo ->
                        dispositivo.getEmpresa().getId().equals(empresaId))
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Dispositivo no encontrado en esta empresa"
                ));
    }

    // Buscar por identificador del dispositivo
    @Transactional(readOnly = true)
    public Dispositivo buscarPorIdentificador(
            String identificador,
            Long empresaId) {

        obtenerEmpresa(empresaId);

        return dispositivoRepository
                .findByIdentificadorAndEmpresa_Id(
                        identificador,
                        empresaId
                )
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Dispositivo no registrado"
                ));
    }

    // Listar dispositivos activos
    @Transactional(readOnly = true)
    public List<Dispositivo> listarActivos(Long empresaId) {

        obtenerEmpresa(empresaId);

        return dispositivoRepository
                .findByEmpresa_IdAndEstadoOrderByUltimaConexionDesc(
                        empresaId,
                        "ACTIVO"
                );
    }

    // Bloquear un dispositivo
    public Dispositivo bloquear(
            Long dispositivoId,
            Long empresaId) {

        Dispositivo dispositivo =
                obtenerPorId(dispositivoId, empresaId);

        dispositivo.setEstado("BLOQUEADO");

        return dispositivoRepository.save(dispositivo);
    }

    // Reactivar un dispositivo
    public Dispositivo reactivar(
            Long dispositivoId,
            Long empresaId) {

        Dispositivo dispositivo =
                obtenerPorId(dispositivoId, empresaId);

        dispositivo.setEstado("ACTIVO");

        return dispositivoRepository.save(dispositivo);
    }

    // Actualizar la última conexión
    public Dispositivo actualizarUltimaConexion(
            String identificador,
            Long empresaId) {

        Dispositivo dispositivo =
                buscarPorIdentificador(identificador, empresaId);

        if (!"ACTIVO".equalsIgnoreCase(dispositivo.getEstado())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "El dispositivo está bloqueado"
            );
        }

        dispositivo.setUltimaConexion(LocalDateTime.now());

        return dispositivoRepository.save(dispositivo);
    }

    // Comprobar que la empresa exista y esté activa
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

    // Comprobar que el usuario pertenezca a la empresa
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

    // Validar datos del dispositivo
    private void validarDatos(
            String identificador,
            String nombre,
            String plataforma) {

        if (identificador == null || identificador.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El identificador del dispositivo es obligatorio"
            );
        }

        if (nombre == null || nombre.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El nombre del dispositivo es obligatorio"
            );
        }

        if (plataforma == null || plataforma.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La plataforma es obligatoria"
            );
        }

        String plataformaNormalizada =
                plataforma.trim().toUpperCase(Locale.ROOT);

        if (!List.of("ANDROID", "IOS").contains(plataformaNormalizada)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La plataforma debe ser ANDROID o IOS"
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
