
package com.stoki.backend.service;

import com.stoki.backend.dto.SincronizacionRequest;
import com.stoki.backend.dto.SincronizacionResponse;

import com.stoki.backend.entity.Dispositivo;
import com.stoki.backend.entity.Empresa;
import com.stoki.backend.entity.Usuario;
import com.stoki.backend.entity.OperacionPendiente;
import com.stoki.backend.entity.OperacionSincronizada;

import com.stoki.backend.repository.DispositivoRepository;
import com.stoki.backend.repository.EmpresaRepository;
import com.stoki.backend.repository.UsuarioRepository;
import com.stoki.backend.repository.OperacionPendienteRepository;
import com.stoki.backend.repository.OperacionSincronizadaRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Service
@Transactional
public class SincronizacionService {

    private final OperacionPendienteRepository pendienteRepository;
    private final OperacionSincronizadaRepository sincronizadaRepository;
    private final EmpresaRepository empresaRepository;
    private final UsuarioRepository usuarioRepository;
    private final DispositivoRepository dispositivoRepository;

    private static final int MAX_OPERACIONES = 100;

    private static final Set<String> ENTIDADES_PERMITIDAS = Set.of(
            "PRODUCTO",
            "CATEGORIA",
            "CLIENTE",
            "FACTURA",
            "DETALLE_FACTURA",
            "MOVIMIENTO_INVENTARIO",
            "CAJA",
            "MOVIMIENTO_CAJA",
            "PAGO"
    );

    private static final Set<String> TIPOS_PERMITIDOS = Set.of(
            "CREAR",
            "ACTUALIZAR",
            "ELIMINAR"
    );

    public SincronizacionService(
            OperacionPendienteRepository pendienteRepository,
            OperacionSincronizadaRepository sincronizadaRepository,
            EmpresaRepository empresaRepository,
            UsuarioRepository usuarioRepository,
            DispositivoRepository dispositivoRepository) {

        this.pendienteRepository = pendienteRepository;
        this.sincronizadaRepository = sincronizadaRepository;
        this.empresaRepository = empresaRepository;
        this.usuarioRepository = usuarioRepository;
        this.dispositivoRepository = dispositivoRepository;
    }

    // Recibir operaciones del dispositivo móvil
    public SincronizacionResponse recibirOperaciones(
            SincronizacionRequest request,
            Long empresaId,
            Long usuarioId) {

        validarSolicitud(request);

        // Verificar empresa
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

        // Verificar usuario
        Usuario usuario = usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Usuario no encontrado"
                ));

        if (usuario.getEmpresa() == null ||
                !usuario.getEmpresa().getId().equals(empresaId)) {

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

        if (usuario.getRol() == null ||
                !Boolean.TRUE.equals(usuario.getRol().getActivo())) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "El rol del usuario está inactivo"
            );
        }

        // Validar identificador del dispositivo
        String dispositivoId;

        try {
            dispositivoId = UUID.fromString(
                    request.dispositivoId().trim()
            ).toString();

        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El identificador del dispositivo debe ser un UUID válido"
            );
        }

        // Comprobar que el dispositivo pertenece a la empresa
        Dispositivo dispositivo = dispositivoRepository
                .findByIdentificadorAndEmpresa_Id(
                        dispositivoId,
                        empresaId
                )
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "El dispositivo no está registrado en esta empresa"
                ));

        // Comprobar que el dispositivo esté activo
        if (!"ACTIVO".equalsIgnoreCase(dispositivo.getEstado())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "El dispositivo está bloqueado"
            );
        }

        int recibidas = request.operaciones().size();
        int pendientes = 0;
        int duplicadas = 0;
        int rechazadas = 0;

        Set<String> operacionesDelLote = new HashSet<>();

        List<SincronizacionResponse.OperacionResultado> resultados =
                new ArrayList<>();

        for (SincronizacionRequest.OperacionRequest operacion
                : request.operaciones()) {

            String idOperacion = null;
            String entidad = operacion != null
                    ? normalizar(operacion.entidad())
                    : null;

            try {

                validarOperacion(operacion);

                idOperacion = UUID.fromString(
                        operacion.idOperacion().trim()
                ).toString();

                entidad = normalizar(operacion.entidad());

                String tipo = normalizar(
                        operacion.tipoOperacion()
                );

                // Evitar duplicados dentro del mismo lote
                if (!operacionesDelLote.add(idOperacion)) {

                    duplicadas++;

                    resultados.add(
                            new SincronizacionResponse.OperacionResultado(
                                    idOperacion,
                                    entidad,
                                    "DUPLICADA",
                                    "La operación aparece repetida en el lote"
                            )
                    );

                    continue;
                }

                // Comprobar si ya fue recibida anteriormente
                if (sincronizadaRepository
                        .existsByEmpresa_IdAndIdOperacion(
                                empresaId,
                                idOperacion)) {

                    duplicadas++;

                    resultados.add(
                            new SincronizacionResponse.OperacionResultado(
                                    idOperacion,
                                    entidad,
                                    "DUPLICADA",
                                    "La operación ya fue recibida por el servidor"
                            )
                    );

                    continue;
                }

                // Guardar operación pendiente
                OperacionPendiente pendiente =
                        new OperacionPendiente();

                pendiente.setIdOperacion(idOperacion);
                pendiente.setDispositivoId(dispositivoId);
                pendiente.setEntidad(entidad);
                pendiente.setTipoOperacion(tipo);
                pendiente.setDatosJson(operacion.datos().toString());
                pendiente.setFechaCliente(operacion.fechaCliente());
                pendiente.setEstado("PENDIENTE");
                pendiente.setEmpresa(empresa);
                pendiente.setUsuario(usuario);

                pendienteRepository.save(pendiente);

                // Registrar historial de recepción
                OperacionSincronizada historial =
                        new OperacionSincronizada();

                historial.setIdOperacion(idOperacion);
                historial.setDispositivoId(dispositivoId);
                historial.setEntidad(entidad);
                historial.setTipoOperacion(tipo);
                historial.setFechaCliente(operacion.fechaCliente());
                historial.setEstado("PENDIENTE");

                historial.setMensajeResultado(
                        "Operación almacenada y pendiente de procesamiento"
                );

                historial.setEmpresa(empresa);
                historial.setUsuario(usuario);

                sincronizadaRepository.save(historial);

                pendientes++;

                resultados.add(
                        new SincronizacionResponse.OperacionResultado(
                                idOperacion,
                                entidad,
                                "PENDIENTE",
                                "Operación recibida correctamente"
                        )
                );

            } catch (IllegalArgumentException |
                     NullPointerException e) {

                rechazadas++;

                resultados.add(
                        new SincronizacionResponse.OperacionResultado(
                                idOperacion,
                                entidad,
                                "RECHAZADA",
                                "El identificador o los datos de la operación no son válidos"
                        )
                );
            }
        }

        return new SincronizacionResponse(
                dispositivoId,
                LocalDateTime.now(),
                recibidas,
                0,
                pendientes,
                duplicadas,
                rechazadas,
                resultados
        );
    }

    // Consultar operaciones pendientes
    @Transactional(readOnly = true)
    public List<OperacionPendiente> listarPendientes(
            Long empresaId) {

        verificarEmpresa(empresaId);

        return pendienteRepository
                .findByEmpresa_IdAndEstadoOrderByFechaRecepcionAsc(
                        empresaId,
                        "PENDIENTE"
                );
    }

    // Consultar historial de sincronización
    @Transactional(readOnly = true)
    public List<OperacionSincronizada> listarHistorial(
            Long empresaId) {

        verificarEmpresa(empresaId);

        return sincronizadaRepository
                .findByEmpresa_IdOrderByFechaServidorDesc(empresaId);
    }

    // Consultar operaciones de un dispositivo
    @Transactional(readOnly = true)
    public List<OperacionPendiente> listarPorDispositivo(
            Long empresaId,
            String dispositivoId) {

        verificarEmpresa(empresaId);

        if (dispositivoId == null || dispositivoId.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El identificador del dispositivo es obligatorio"
            );
        }

        return pendienteRepository
                .findByEmpresa_IdAndDispositivoIdOrderByFechaRecepcionDesc(
                        empresaId,
                        dispositivoId.trim()
                );
    }

    // Validar solicitud
    private void validarSolicitud(SincronizacionRequest request) {

        if (request == null ||
                request.dispositivoId() == null ||
                request.dispositivoId().isBlank() ||
                request.operaciones() == null ||
                request.operaciones().isEmpty()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Debe proporcionar el dispositivo y las operaciones"
            );
        }

        if (request.dispositivoId().trim().length() > 100) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Identificador de dispositivo demasiado largo"
            );
        }

        if (request.operaciones().size() > MAX_OPERACIONES) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "No se permiten más de 100 operaciones por solicitud"
            );
        }
    }

    // Validar operación individual
    private void validarOperacion(
            SincronizacionRequest.OperacionRequest operacion) {

        if (operacion == null ||
                operacion.idOperacion() == null ||
                operacion.entidad() == null ||
                operacion.tipoOperacion() == null ||
                operacion.datos() == null ||
                operacion.datos().isNull() ||
                operacion.datos().isMissingNode()) {

            throw new IllegalArgumentException(
                    "La operación contiene datos obligatorios vacíos"
            );
        }

        UUID.fromString(operacion.idOperacion().trim());

        String entidad = normalizar(operacion.entidad());
        String tipo = normalizar(operacion.tipoOperacion());

        if (!ENTIDADES_PERMITIDAS.contains(entidad)) {
            throw new IllegalArgumentException(
                    "Entidad no permitida"
            );
        }

        if (!TIPOS_PERMITIDOS.contains(tipo)) {
            throw new IllegalArgumentException(
                    "Tipo de operación no permitido"
            );
        }
    }

    // Normalizar texto
    private String normalizar(String valor) {

        if (valor == null) {
            return null;
        }

        return valor.trim().toUpperCase(Locale.ROOT);
    }

    // Verificar empresa
    private void verificarEmpresa(Long empresaId) {

        if (empresaId == null ||
                !empresaRepository.existsById(empresaId)) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Empresa no encontrada"
            );
        }
    }
}
