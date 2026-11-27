
package com.stoki.backend.service;

import com.stoki.backend.entity.Empresa;
import com.stoki.backend.repository.EmpresaRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Locale;

@Service
@Transactional
public class EmpresaService {

    private final EmpresaRepository empresaRepository;

    public EmpresaService(EmpresaRepository empresaRepository) {
        this.empresaRepository = empresaRepository;
    }

    // Registrar una empresa
    public Empresa registrar(Empresa empresa) {

        validarEmpresa(empresa);

        empresa.setId(null);
        empresa.setNombre(empresa.getNombre().trim());

        if (empresa.getCorreo() != null) {
            empresa.setCorreo(
                    empresa.getCorreo().trim().toLowerCase(Locale.ROOT)
            );
        }

        if (empresa.getNumeroDocumento() != null) {
            empresa.setNumeroDocumento(
                    empresa.getNumeroDocumento().trim()
            );
        }

        if (empresa.getNombreComercial() != null) {
            empresa.setNombreComercial(
                    empresa.getNombreComercial().trim()
            );
        }

        validarDuplicados(empresa, null);

        empresa.setEstado("ACTIVA");

        return empresaRepository.save(empresa);
    }

    // Listar todas las empresas
    @Transactional(readOnly = true)
    public List<Empresa> listarTodas() {
        return empresaRepository.findAll();
    }

    // Consultar empresa por ID
    @Transactional(readOnly = true)
    public Empresa obtenerPorId(Long id) {

        return empresaRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Empresa no encontrada"
                ));
    }

    // Actualizar empresa
    public Empresa actualizar(Long id, Empresa datos) {

        validarEmpresa(datos);

        Empresa empresa = obtenerPorId(id);

        validarDuplicados(datos, id);

        empresa.setNombre(datos.getNombre().trim());
        empresa.setNombreComercial(datos.getNombreComercial());
        empresa.setNumeroDocumento(datos.getNumeroDocumento());
        empresa.setCorreo(datos.getCorreo());
        empresa.setTelefono(datos.getTelefono());
        empresa.setDireccion(datos.getDireccion());

        if (empresa.getCorreo() != null) {
            empresa.setCorreo(
                    empresa.getCorreo().trim().toLowerCase(Locale.ROOT)
            );
        }

        if (empresa.getNumeroDocumento() != null) {
            empresa.setNumeroDocumento(
                    empresa.getNumeroDocumento().trim()
            );
        }

        if (empresa.getNombreComercial() != null) {
            empresa.setNombreComercial(
                    empresa.getNombreComercial().trim()
            );
        }

        return empresaRepository.save(empresa);
    }

    // Desactivar empresa sin eliminar sus datos
    public Empresa desactivar(Long id) {

        Empresa empresa = obtenerPorId(id);
        empresa.setEstado("INACTIVA");

        return empresaRepository.save(empresa);
    }

    // Activar empresa
    public Empresa activar(Long id) {

        Empresa empresa = obtenerPorId(id);
        empresa.setEstado("ACTIVA");

        return empresaRepository.save(empresa);
    }

    // Validar datos obligatorios
    private void validarEmpresa(Empresa empresa) {

        if (empresa == null ||
                empresa.getNombre() == null ||
                empresa.getNombre().isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El nombre de la empresa es obligatorio"
            );
        }
    }

    // Evitar registros duplicados
    private void validarDuplicados(Empresa empresa, Long idActual) {

        if (empresa.getNumeroDocumento() != null &&
                !empresa.getNumeroDocumento().isBlank() &&
                empresaRepository.existsByNumeroDocumento(
                        empresa.getNumeroDocumento().trim()
                )) {

            Empresa existente = empresaRepository.findAll()
                    .stream()
                    .filter(e -> empresa.getNumeroDocumento().trim()
                            .equals(e.getNumeroDocumento()))
                    .findFirst()
                    .orElse(null);

            if (existente != null &&
                    !existente.getId().equals(idActual)) {

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "El documento de la empresa ya está registrado"
                );
            }
        }

        if (empresa.getNombreComercial() != null &&
                !empresa.getNombreComercial().isBlank() &&
                empresaRepository.existsByNombreComercialIgnoreCase(
                        empresa.getNombreComercial().trim()
                )) {

            Empresa existente = empresaRepository.findAll()
                    .stream()
                    .filter(e -> e.getNombreComercial() != null &&
                            e.getNombreComercial().equalsIgnoreCase(
                                    empresa.getNombreComercial().trim()
                            ))
                    .findFirst()
                    .orElse(null);

            if (existente != null &&
                    !existente.getId().equals(idActual)) {

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "El nombre comercial ya está registrado"
                );
            }
        }

        if (empresa.getCorreo() != null &&
                !empresa.getCorreo().isBlank()) {

            empresaRepository.findByCorreoIgnoreCase(
                    empresa.getCorreo().trim()
            ).ifPresent(existente -> {

                if (!existente.getId().equals(idActual)) {
                    throw new ResponseStatusException(
                            HttpStatus.CONFLICT,
                            "El correo de la empresa ya está registrado"
                    );
                }
            });
        }
    }
}
