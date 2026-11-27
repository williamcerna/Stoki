package com.stoki.backend.service;

import com.stoki.backend.dto.PagoRequest;
import com.stoki.backend.dto.ResumenPagoResponse;
import com.stoki.backend.entity.Caja;
import com.stoki.backend.entity.Empresa;
import com.stoki.backend.entity.Factura;
import com.stoki.backend.entity.Pago;
import com.stoki.backend.entity.Usuario;

import com.stoki.backend.repository.CajaRepository;
import com.stoki.backend.repository.EmpresaRepository;
import com.stoki.backend.repository.FacturaRepository;
import com.stoki.backend.repository.PagoRepository;
import com.stoki.backend.repository.UsuarioRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
@Transactional
public class PagoService {

    private final PagoRepository pagoRepository;
    private final EmpresaRepository empresaRepository;
    private final UsuarioRepository usuarioRepository;
    private final CajaRepository cajaRepository;
    private final FacturaRepository facturaRepository;
    private final UsuarioActualService usuarioActualService;
    private final AuditoriaService auditoriaService;

    public PagoService(
            PagoRepository pagoRepository,
            EmpresaRepository empresaRepository,
            UsuarioRepository usuarioRepository,
            CajaRepository cajaRepository,
            FacturaRepository facturaRepository,
            UsuarioActualService usuarioActualService,
            AuditoriaService auditoriaService) {

        this.pagoRepository = pagoRepository;
        this.empresaRepository = empresaRepository;
        this.usuarioRepository = usuarioRepository;
        this.cajaRepository = cajaRepository;
        this.facturaRepository = facturaRepository;
        this.usuarioActualService = usuarioActualService;
        this.auditoriaService = auditoriaService;
    }

    // REGISTRAR PAGO
    public Pago registrar(PagoRequest request) {

        validarSolicitud(request);

        Long empresaId =
                usuarioActualService.obtenerEmpresaIdActual();

        Long usuarioId =
                usuarioActualService.obtenerUsuarioIdActual();

        if (empresaId == null || usuarioId == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "No se pudo identificar al usuario o su empresa"
            );
        }

        Empresa empresa = obtenerEmpresaActiva(empresaId);
        Usuario usuario = obtenerUsuarioActivo(usuarioId, empresaId);

        String metodoPago = validarMetodoPago(request.metodoPago());

        // VALIDAR UUID DE OPERACIÓN
        String idOperacion;

        try {
            idOperacion = UUID.fromString(
                    request.idOperacion().trim()
            ).toString();

        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El identificador de operación debe ser un UUID válido"
            );
        }

        // EVITAR OPERACIONES DUPLICADAS
        if (pagoRepository.existsByEmpresa_IdAndIdOperacion(
                empresaId, idOperacion)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Esta operación ya fue registrada"
            );
        }

        // BUSCAR Y BLOQUEAR FACTURA
        Factura factura = facturaRepository
                .buscarPorIdYEmpresaParaPago(
                        request.facturaId(),
                        empresaId
                )
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Factura no encontrada en esta empresa"
                ));

        // VALIDAR TOTAL DE FACTURA
        if (factura.getTotal() == null ||
                factura.getTotal().compareTo(BigDecimal.ZERO) <= 0) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El total de la factura no es válido"
            );
        }

        // CALCULAR PAGOS CONFIRMADOS
        BigDecimal totalPagado =
                pagoRepository.sumarPagosConfirmadosPorFactura(
                        factura.getId(),
                        empresaId
                );

        if (totalPagado == null) {
            totalPagado = BigDecimal.ZERO;
        }

        BigDecimal saldoPendiente =
                factura.getTotal().subtract(totalPagado);

        // VALIDAR SALDO DISPONIBLE
        if (saldoPendiente.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "La factura ya está pagada completamente"
            );
        }

        BigDecimal monto = request.monto().setScale(
                2,
                RoundingMode.UNNECESSARY
        );

        if (monto.compareTo(saldoPendiente) > 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El pago supera el saldo pendiente de la factura. "
                            + "Saldo disponible: $"
                            + saldoPendiente
            );
        }

        // VALIDAR CAJA
        Caja caja = null;

        if (request.cajaId() != null) {

            caja = cajaRepository.findById(request.cajaId())
                    .filter(c ->
                            c.getEmpresa() != null &&
                                    c.getEmpresa().getId().equals(empresaId))
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND,
                            "Caja no encontrada en esta empresa"
                    ));

            if (!"ABIERTA".equalsIgnoreCase(caja.getEstado())) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "La caja seleccionada no está abierta"
                );
            }
        }

        if ("EFECTIVO".equals(metodoPago) && caja == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Los pagos en efectivo requieren una caja abierta"
            );
        }

        // CREAR PAGO
        Pago pago = new Pago();

        pago.setFacturaId(factura.getId());
        pago.setMetodoPago(metodoPago);
        pago.setMonto(monto);
        pago.setEstado("CONFIRMADO");
        pago.setReferencia(limpiar(request.referencia()));
        pago.setObservaciones(limpiar(request.observaciones()));
        pago.setIdOperacion(idOperacion);
        pago.setEmpresa(empresa);
        pago.setUsuario(usuario);
        pago.setCaja(caja);

        Pago guardado = pagoRepository.saveAndFlush(pago);

        // REGISTRAR AUDITORÍA
        auditoriaService.registrar(
                empresaId,
                usuarioId,
                null,
                "CREAR",
                "PAGO",
                String.valueOf(guardado.getId()),
                "Se registró un pago de $"
                        + monto
                        + " mediante "
                        + metodoPago
                        + " para la factura #"
                        + factura.getId(),
                null,
                null
        );

        return guardado;
    }

    // LISTAR PAGOS DE LA EMPRESA AUTENTICADA
    @Transactional(readOnly = true)
    public List<Pago> listarPorEmpresa() {

        Long empresaId =
                usuarioActualService.obtenerEmpresaIdActual();

        return pagoRepository
                .findByEmpresa_IdOrderByFechaPagoDesc(empresaId);
    }

    // OBTENER PAGO
    @Transactional(readOnly = true)
    public Pago obtenerPorId(Long pagoId) {

        Long empresaId =
                usuarioActualService.obtenerEmpresaIdActual();

        return pagoRepository.findByIdAndEmpresa_Id(
                pagoId,
                empresaId
        ).orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Pago no encontrado en esta empresa"
        ));
    }

    // LISTAR PAGOS DE UNA FACTURA
    @Transactional(readOnly = true)
    public List<Pago> listarPorFactura(Long facturaId) {

        validarFacturaId(facturaId);

        Long empresaId =
                usuarioActualService.obtenerEmpresaIdActual();

        verificarFactura(facturaId, empresaId);

        return pagoRepository
                .findByFacturaIdAndEmpresa_IdOrderByFechaPagoDesc(
                        facturaId,
                        empresaId
                );
    }

    // LISTAR POR MÉTODO
    @Transactional(readOnly = true)
    public List<Pago> listarPorMetodo(String metodoPago) {

        Long empresaId =
                usuarioActualService.obtenerEmpresaIdActual();

        String metodo = validarMetodoPago(metodoPago);

        return pagoRepository
                .findByEmpresa_IdAndMetodoPagoIgnoreCaseOrderByFechaPagoDesc(
                        empresaId,
                        metodo
                );
    }

    // TOTAL PAGADO
    @Transactional(readOnly = true)
    public BigDecimal obtenerTotalPagado(Long facturaId) {

        validarFacturaId(facturaId);

        Long empresaId =
                usuarioActualService.obtenerEmpresaIdActual();

        verificarFactura(facturaId, empresaId);

        BigDecimal total =
                pagoRepository.sumarPagosConfirmadosPorFactura(
                        facturaId,
                        empresaId
                );

        return total != null ? total : BigDecimal.ZERO;
    }

    // CONTAR PAGOS
    @Transactional(readOnly = true)
    public long contarPagos(Long facturaId) {

        validarFacturaId(facturaId);

        Long empresaId =
                usuarioActualService.obtenerEmpresaIdActual();

        verificarFactura(facturaId, empresaId);

        return pagoRepository
                .countByFacturaIdAndEmpresa_IdAndEstado(
                        facturaId,
                        empresaId,
                        "CONFIRMADO"
                );
    }

    //_________

    // RESUMEN COMPLETO DE PAGOS DE UNA FACTURA
    @Transactional(readOnly = true)
    public ResumenPagoResponse obtenerResumen(Long facturaId) {

        validarFacturaId(facturaId);

        Long empresaId =
                usuarioActualService.obtenerEmpresaIdActual();

        Factura factura = facturaRepository.findByIdAndEmpresa_Id(
                facturaId,
                empresaId
        ).orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Factura no encontrada en esta empresa"
        ));

        BigDecimal totalFactura = factura.getTotal();

        BigDecimal totalPagado =
                pagoRepository.sumarPagosConfirmadosPorFactura(
                        facturaId,
                        empresaId
                );

        if (totalPagado == null) {
            totalPagado = BigDecimal.ZERO;
        }

        long cantidadPagos =
                pagoRepository.countByFacturaIdAndEmpresa_IdAndEstado(
                        facturaId,
                        empresaId,
                        "CONFIRMADO"
                );

        BigDecimal saldoPendiente =
                totalFactura.subtract(totalPagado);

        if (saldoPendiente.compareTo(BigDecimal.ZERO) < 0) {
            saldoPendiente = BigDecimal.ZERO;
        }

        String estado;

        if (totalPagado.compareTo(BigDecimal.ZERO) <= 0) {
            estado = "PENDIENTE";
        } else if (totalPagado.compareTo(totalFactura) >= 0) {
            estado = "PAGADA";
        } else {
            estado = "PARCIAL";
        }

        return new ResumenPagoResponse(
                facturaId,
                totalFactura,
                totalPagado,
                saldoPendiente,
                estado,
                cantidadPagos
        );
    }


    // VALIDAR FACTURA
    private void verificarFactura(Long facturaId, Long empresaId) {

        facturaRepository.findByIdAndEmpresa_Id(
                facturaId,
                empresaId
        ).orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Factura no encontrada en esta empresa"
        ));
    }

    // OBTENER EMPRESA ACTIVA
    private Empresa obtenerEmpresaActiva(Long empresaId) {

        return empresaRepository.findById(empresaId)
                .filter(empresa ->
                        "ACTIVA".equalsIgnoreCase(empresa.getEstado()))
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "La empresa no existe o está inactiva"
                ));
    }

    // OBTENER USUARIO ACTIVO
    private Usuario obtenerUsuarioActivo(
            Long usuarioId,
            Long empresaId) {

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

        return usuario;
    }

    // VALIDAR SOLICITUD
    private void validarSolicitud(PagoRequest request) {

        if (request == null ||
                request.facturaId() == null ||
                request.facturaId() <= 0 ||
                request.metodoPago() == null ||
                request.monto() == null ||
                request.idOperacion() == null ||
                request.idOperacion().isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Faltan datos obligatorios para registrar el pago"
            );
        }

        if (request.monto().compareTo(BigDecimal.ZERO) <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El monto debe ser mayor que cero"
            );
        }

        try {
            request.monto().setScale(2, RoundingMode.UNNECESSARY);
        } catch (ArithmeticException e) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El monto no puede tener más de dos decimales"
            );
        }

        validarMetodoPago(request.metodoPago());
    }

    // MÉTODOS DE PAGO PERMITIDOS
    private String validarMetodoPago(String metodoPago) {

        if (metodoPago == null || metodoPago.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El método de pago es obligatorio"
            );
        }

        String metodo = metodoPago.trim().toUpperCase(Locale.ROOT);

        if (!List.of(
                "EFECTIVO",
                "TARJETA",
                "TRANSFERENCIA",
                "OTRO"
        ).contains(metodo)) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Método de pago no permitido"
            );
        }

        return metodo;
    }

    // VALIDAR FACTURA ID
    private void validarFacturaId(Long facturaId) {

        if (facturaId == null || facturaId <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El identificador de factura no es válido"
            );
        }
    }

    // LIMPIAR CAMPOS OPCIONALES
    private String limpiar(String valor) {

        if (valor == null || valor.isBlank()) {
            return null;
        }

        return valor.trim();
    }
}

