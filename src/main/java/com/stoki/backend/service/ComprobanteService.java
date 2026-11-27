
package com.stoki.backend.service;

import com.stoki.backend.entity.Comprobante;
import com.stoki.backend.repository.ComprobanteRepository;
import com.stoki.backend.repository.EmpresaRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class ComprobanteService {

    private final ComprobanteRepository comprobanteRepository;
    private final EmpresaRepository empresaRepository;

    public ComprobanteService(
            ComprobanteRepository comprobanteRepository,
            EmpresaRepository empresaRepository) {

        this.comprobanteRepository = comprobanteRepository;
        this.empresaRepository = empresaRepository;
    }

    // Listar comprobantes de una empresa
    public List<Comprobante> listarPorEmpresa(Long empresaId) {

        verificarEmpresa(empresaId);

        return comprobanteRepository
                .findByEmpresa_IdOrderByFechaEmisionDesc(empresaId);
    }

    // Consultar comprobante por ID
    public Comprobante obtenerPorId(
            Long comprobanteId,
            Long empresaId) {

        verificarEmpresa(empresaId);

        return comprobanteRepository
                .findByIdAndEmpresa_Id(comprobanteId, empresaId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Comprobante no encontrado en esta empresa"
                ));
    }

    // Consultar comprobantes de una factura
    public List<Comprobante> listarPorFactura(
            Long facturaId,
            Long empresaId) {

        verificarFactura(facturaId);
        verificarEmpresa(empresaId);

        return comprobanteRepository
                .findByFacturaIdAndEmpresa_IdOrderByFechaEmisionDesc(
                        facturaId,
                        empresaId
                );
    }

    // Buscar comprobante por número
    public Comprobante buscarPorNumero(
            String numero,
            Long empresaId) {

        verificarEmpresa(empresaId);

        if (numero == null || numero.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El número de comprobante es obligatorio"
            );
        }

        return comprobanteRepository
                .findByNumeroComprobanteAndEmpresa_Id(
                        numero.trim(),
                        empresaId
                )
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Comprobante no encontrado"
                ));
    }

    // Verificar comprobante mediante su código
    public Comprobante verificarCodigo(String codigo) {

        if (codigo == null || codigo.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El código de verificación es obligatorio"
            );
        }

        Comprobante comprobante = comprobanteRepository
                .findByCodigoVerificacion(codigo.trim())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Código de comprobante no encontrado"
                ));

        if (!"EMITIDO".equalsIgnoreCase(comprobante.getEstado())) {
            throw new ResponseStatusException(
                    HttpStatus.GONE,
                    "El comprobante no está vigente"
            );
        }

        return comprobante;
    }

    // Verificar que la empresa exista
    private void verificarEmpresa(Long empresaId) {

        if (empresaId == null ||
                !empresaRepository.existsById(empresaId)) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Empresa no encontrada"
            );
        }
    }

    // Validar identificador de factura
    private void verificarFactura(Long facturaId) {

        if (facturaId == null || facturaId <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El identificador de factura no es válido"
            );
        }
    }
}
