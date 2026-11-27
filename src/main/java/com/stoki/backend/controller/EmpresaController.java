
package com.stoki.backend.controller;

import com.stoki.backend.entity.Empresa;
import com.stoki.backend.service.EmpresaService;
import com.stoki.backend.service.UsuarioActualService;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/empresas")
@PreAuthorize("hasRole('ADMINISTRADOR')")
public class EmpresaController {

    private final EmpresaService empresaService;
    private final UsuarioActualService usuarioActualService;

    public EmpresaController(
            EmpresaService empresaService,
            UsuarioActualService usuarioActualService) {

        this.empresaService = empresaService;
        this.usuarioActualService = usuarioActualService;
    }

    // Consultar la empresa del administrador autenticado
    @GetMapping("/mi-empresa")
    public ResponseEntity<Empresa> obtenerMiEmpresa() {

        Long empresaId =
                usuarioActualService.obtenerEmpresaIdActual();

        return ResponseEntity.ok(
                empresaService.obtenerPorId(empresaId)
        );
    }

    // Actualizar información de la empresa propia
    @PutMapping("/mi-empresa")
    public ResponseEntity<Empresa> actualizarMiEmpresa(
            @RequestBody Empresa datos) {

        Long empresaId =
                usuarioActualService.obtenerEmpresaIdActual();

        return ResponseEntity.ok(
                empresaService.actualizar(empresaId, datos)
        );
    }

    // Consultar una empresa verificando su propietario
    @GetMapping("/{id}")
    public ResponseEntity<Empresa> obtenerPorId(
            @PathVariable Long id) {

        Long empresaActual =
                usuarioActualService.obtenerEmpresaIdActual();

        if (!empresaActual.equals(id)) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.NOT_FOUND,
                    "Empresa no encontrada"
            );
        }

        return ResponseEntity.ok(
                empresaService.obtenerPorId(id)
        );
    }
}

