package com.stoki.backend.service;

import com.stoki.backend.entity.Caja;
import com.stoki.backend.entity.Empresa;
import com.stoki.backend.entity.MovimientoCaja;
import com.stoki.backend.entity.Usuario;

import com.stoki.backend.repository.CajaRepository;
import com.stoki.backend.repository.EmpresaRepository;
import com.stoki.backend.repository.MovimientoCajaRepository;
import com.stoki.backend.repository.UsuarioRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;

@Service
@Transactional
public class MovimientoCajaService {

    private final MovimientoCajaRepository movimientoRepository;
    private final CajaRepository cajaRepository;
    private final EmpresaRepository empresaRepository;
    private final UsuarioRepository usuarioRepository;

    public MovimientoCajaService(
            MovimientoCajaRepository movimientoRepository,
            CajaRepository cajaRepository,
            EmpresaRepository empresaRepository,
            UsuarioRepository usuarioRepository) {

        this.movimientoRepository = movimientoRepository;
        this.cajaRepository = cajaRepository;
        this.empresaRepository = empresaRepository;
        this.usuarioRepository = usuarioRepository;
    }

    // Registrar ingreso o egreso de efectivo
    public MovimientoCaja registrarMovimiento(
            Long cajaId,
            Long empresaId,
            Long usuarioId,
            String tipo,
            String categoria,
            String concepto,
            BigDecimal monto,
            String observaciones,
            String referenciaExterna) {

        validarMovimiento(tipo, categoria, concepto, monto);

        // Verificar caja y empresa
        Caja caja = obtenerCajaAbierta(cajaId, empresaId);

        // Verificar usuario
        Usuario usuario = obtenerUsuarioDeEmpresa(
                usuarioId,
                empresaId
        );

        // Evitar referencias externas duplicadas
        if (referenciaExterna != null &&
                !referenciaExterna.isBlank() &&
                movimientoRepository.existsByEmpresa_IdAndReferenciaExterna(
                        empresaId,
                        referenciaExterna.trim())) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "La referencia del movimiento ya está registrada"
            );
        }

        MovimientoCaja movimiento = new MovimientoCaja();

        movimiento.setTipo(
                tipo.trim().toUpperCase(Locale.ROOT)
        );

        movimiento.setCategoria(categoria.trim().toUpperCase(Locale.ROOT));
        movimiento.setConcepto(concepto.trim());
        movimiento.setMonto(monto);
        movimiento.setObservaciones(observaciones);
        movimiento.setOrigen("MANUAL");

        if (referenciaExterna != null &&
                !referenciaExterna.isBlank()) {

            movimiento.setReferenciaExterna(
                    referenciaExterna.trim()
            );
        }

        movimiento.setCaja(caja);
        movimiento.setEmpresa(caja.getEmpresa());
        movimiento.setUsuario(usuario);

        return movimientoRepository.save(movimiento);
    }

    // Consultar movimientos de una caja
    @Transactional(readOnly = true)
    public List<MovimientoCaja> listarPorCaja(
            Long cajaId,
            Long empresaId) {

        verificarEmpresa(empresaId);
        verificarCaja(cajaId, empresaId);

        return movimientoRepository
                .findByCaja_IdAndEmpresa_IdOrderByFechaMovimientoDesc(
                        cajaId,
                        empresaId
                );
    }

    // Consultar movimientos de una empresa
    @Transactional(readOnly = true)
    public List<MovimientoCaja> listarPorEmpresa(Long empresaId) {

        verificarEmpresa(empresaId);

        return movimientoRepository
                .findByEmpresa_IdOrderByFechaMovimientoDesc(empresaId);
    }

    // Consultar movimientos por tipo
    @Transactional(readOnly = true)
    public List<MovimientoCaja> listarPorTipo(
            Long cajaId,
            Long empresaId,
            String tipo) {

        verificarCaja(cajaId, empresaId);

        validarTipo(tipo);

        return movimientoRepository
                .findByCaja_IdAndEmpresa_IdAndTipoIgnoreCaseOrderByFechaMovimientoDesc(
                        cajaId,
                        empresaId,
                        tipo.trim()
                );
    }

    // Calcular ingresos de una caja
    @Transactional(readOnly = true)
    public BigDecimal calcularIngresos(
            Long cajaId,
            Long empresaId) {

        verificarCaja(cajaId, empresaId);

        return movimientoRepository.sumarPorCajaYTipo(
                cajaId,
                empresaId,
                "INGRESO"
        );
    }

    // Calcular egresos de una caja
    @Transactional(readOnly = true)
    public BigDecimal calcularEgresos(
            Long cajaId,
            Long empresaId) {

        verificarCaja(cajaId, empresaId);

        return movimientoRepository.sumarPorCajaYTipo(
                cajaId,
                empresaId,
                "EGRESO"
        );
    }

    // Calcular efectivo esperado en caja
    @Transactional(readOnly = true)
    public BigDecimal calcularEfectivoEsperado(
            Long cajaId,
            Long empresaId) {

        Caja caja = verificarCaja(cajaId, empresaId);

        BigDecimal ingresos = calcularIngresos(cajaId, empresaId);
        BigDecimal egresos = calcularEgresos(cajaId, empresaId);

        return caja.getMontoInicial()
                .add(ingresos)
                .subtract(egresos);
    }

    // Obtener caja y comprobar que esté abierta
    private Caja obtenerCajaAbierta(
            Long cajaId,
            Long empresaId) {

        Caja caja = verificarCaja(cajaId, empresaId);

        if (!"ABIERTA".equalsIgnoreCase(caja.getEstado())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "No se pueden registrar movimientos en una caja cerrada"
            );
        }

        return caja;
    }

    // Comprobar que la caja pertenezca a la empresa
    private Caja verificarCaja(
            Long cajaId,
            Long empresaId) {

        verificarEmpresa(empresaId);

        return cajaRepository.findById(cajaId)
                .filter(caja ->
                        caja.getEmpresa().getId().equals(empresaId))
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Caja no encontrada en esta empresa"
                ));
    }

    // Comprobar que la empresa exista
    private void verificarEmpresa(Long empresaId) {

        if (empresaId == null ||
                !empresaRepository.existsById(empresaId)) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Empresa no encontrada"
            );
        }
    }

    // Comprobar que el usuario pertenezca a la empresa
    private Usuario obtenerUsuarioDeEmpresa(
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

    // Validar información del movimiento
    private void validarMovimiento(
            String tipo,
            String categoria,
            String concepto,
            BigDecimal monto) {

        validarTipo(tipo);

        if (categoria == null || categoria.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La categoría es obligatoria"
            );
        }

        if (concepto == null || concepto.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El concepto es obligatorio"
            );
        }

        if (monto == null ||
                monto.compareTo(BigDecimal.ZERO) <= 0) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El monto debe ser mayor que cero"
            );
        }
    }

    // Validar tipo de movimiento
    private void validarTipo(String tipo) {

        if (tipo == null ||
                (!"INGRESO".equalsIgnoreCase(tipo.trim()) &&
                        !"EGRESO".equalsIgnoreCase(tipo.trim()))) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El tipo debe ser INGRESO o EGRESO"
            );
        }
    }
}
