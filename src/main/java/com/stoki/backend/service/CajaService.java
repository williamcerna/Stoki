package com.stoki.backend.service;

import com.stoki.backend.entity.Caja;
import com.stoki.backend.entity.Empresa;
import com.stoki.backend.entity.Usuario;
import com.stoki.backend.repository.CajaRepository;
import com.stoki.backend.repository.EmpresaRepository;
import com.stoki.backend.repository.UsuarioRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

@Service
public class CajaService {

    private final CajaRepository cajaRepository;
    private final EmpresaRepository empresaRepository;
    private final UsuarioRepository usuarioRepository;
    private final UsuarioActualService usuarioActualService;

    public CajaService(
            CajaRepository cajaRepository,
            EmpresaRepository empresaRepository,
            UsuarioRepository usuarioRepository,
            UsuarioActualService usuarioActualService) {

        this.cajaRepository = cajaRepository;
        this.empresaRepository = empresaRepository;
        this.usuarioRepository = usuarioRepository;
        this.usuarioActualService = usuarioActualService;
    }

    // ABRIR CAJA
    @Transactional
    public Caja abrirCaja(
            String nombre,
            BigDecimal montoInicial,
            String observaciones,
            Long empresaId,
            Long usuarioId) {

        validarIdentidad(empresaId, usuarioId);

        Empresa empresa = obtenerEmpresaActiva(empresaId);
        Usuario usuario = obtenerUsuarioDeEmpresa(usuarioId, empresaId);

        validarMonto(montoInicial, "El monto inicial");

        if (cajaRepository.existsByEmpresa_IdAndEstado(
                empresaId, "ABIERTA")) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Ya existe una caja abierta para esta empresa");
        }

        Caja caja = new Caja();

        caja.setNombre(
                nombre == null || nombre.isBlank()
                        ? "Caja principal"
                        : nombre.trim());

        caja.setMontoInicial(montoInicial);
        caja.setEstado("ABIERTA");
        caja.setFechaApertura(LocalDateTime.now());
        caja.setObservacionesApertura(observaciones);
        caja.setEmpresa(empresa);
        caja.setUsuarioApertura(usuario);

        return cajaRepository.save(caja);
    }

    // LISTAR CAJAS DE LA EMPRESA
    @Transactional(readOnly = true)
    public List<Caja> listarPorEmpresa(Long empresaId) {

        validarEmpresaSolicitada(empresaId);
        return cajaRepository
                .findByEmpresa_IdOrderByFechaAperturaDesc(empresaId);
    }

    // OBTENER CAJA POR ID
    @Transactional(readOnly = true)
    public Caja obtenerPorId(Long cajaId, Long empresaId) {

        validarEmpresaSolicitada(empresaId);

        return cajaRepository.findById(cajaId)
                .filter(caja -> caja.getEmpresa() != null
                        && Objects.equals(
                        caja.getEmpresa().getId(),
                        empresaId))
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Caja no encontrada"));
    }

    // OBTENER CAJA ABIERTA
    @Transactional(readOnly = true)
    public Caja obtenerCajaAbierta(Long empresaId) {

        validarEmpresaSolicitada(empresaId);

        return cajaRepository
                .findTopByEmpresa_IdAndEstadoOrderByFechaAperturaDesc(
                        empresaId,
                        "ABIERTA")
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "No hay una caja abierta para esta empresa"));
    }

    // LISTAR CAJAS POR ESTADO
    @Transactional(readOnly = true)
    public List<Caja> listarPorEstado(
            Long empresaId,
            String estado) {

        validarEmpresaSolicitada(empresaId);

        if (estado == null || estado.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Debe indicar un estado");
        }

        return cajaRepository
                .findByEmpresa_IdAndEstadoOrderByFechaAperturaDesc(
                        empresaId,
                        estado.trim().toUpperCase());
    }

    // CERRAR CAJA
    @Transactional
    public Caja cerrarCaja(
            Long cajaId,
            Long empresaId,
            Long usuarioId,
            BigDecimal montoContado,
            String observaciones) {

        validarIdentidad(empresaId, usuarioId);

        Caja caja = obtenerPorId(cajaId, empresaId);

        if (!"ABIERTA".equalsIgnoreCase(caja.getEstado())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "La caja ya está cerrada");
        }

        validarMonto(montoContado, "El monto contado");

        Usuario usuario = obtenerUsuarioDeEmpresa(usuarioId, empresaId);

        caja.setMontoContadoCierre(montoContado);
        caja.setFechaCierre(LocalDateTime.now());
        caja.setUsuarioCierre(usuario);
        caja.setObservacionesCierre(observaciones);
        caja.setEstado("CERRADA");

        return cajaRepository.save(caja);
    }

    // VALIDAR QUE LA EMPRESA Y EL USUARIO SEAN LOS AUTENTICADOS
    private void validarIdentidad(Long empresaId, Long usuarioId) {

        Long empresaActual =
                usuarioActualService.obtenerEmpresaIdActual();

        Long usuarioActual =
                usuarioActualService.obtenerUsuarioIdActual();

        if (empresaActual == null ||
                usuarioActual == null ||
                !Objects.equals(empresaActual, empresaId) ||
                !Objects.equals(usuarioActual, usuarioId)) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "La empresa o el usuario no corresponden a la sesión");
        }
    }

    private void validarEmpresaSolicitada(Long empresaId) {

        Long empresaActual =
                usuarioActualService.obtenerEmpresaIdActual();

        if (empresaActual == null ||
                !Objects.equals(empresaActual, empresaId)) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "No puede consultar cajas de otra empresa");
        }
    }

    private Empresa obtenerEmpresaActiva(Long empresaId) {

        return empresaRepository.findById(empresaId)
                .filter(empresa ->
                        "ACTIVA".equalsIgnoreCase(empresa.getEstado()))
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "La empresa no existe o está inactiva"));
    }

    private Usuario obtenerUsuarioDeEmpresa(
            Long usuarioId,
            Long empresaId) {

        Usuario usuario = usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Usuario no encontrado"));

        if (usuario.getEmpresa() == null ||
                !Objects.equals(
                        usuario.getEmpresa().getId(),
                        empresaId)) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "El usuario no pertenece a esta empresa");
        }

        return usuario;
    }

    private void validarMonto(BigDecimal monto, String campo) {

        if (monto == null ||
                monto.compareTo(BigDecimal.ZERO) < 0) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    campo + " no puede ser nulo ni negativo");
        }
    }
}
