
package com.stoki.backend.controller;

import com.stoki.backend.entity.Categoria;
import com.stoki.backend.entity.Empresa;

import com.stoki.backend.repository.CategoriaRepository;
import com.stoki.backend.repository.EmpresaRepository;

import com.stoki.backend.service.UsuarioActualService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import org.springframework.security.access.prepost.PreAuthorize;

import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import com.stoki.backend.service.AuditoriaService;
import org.springframework.transaction.annotation.Transactional;

@RestController
@RequestMapping("/api/categorias")
@CrossOrigin(origins = "*")
@PreAuthorize("hasAnyRole('ADMINISTRADOR', 'VENDEDOR')")
public class CategoriaController {

    private final CategoriaRepository categoriaRepository;
    private final EmpresaRepository empresaRepository;
    private final UsuarioActualService usuarioActualService;
    private final AuditoriaService auditoriaService;
    // constructor
    public CategoriaController(
            CategoriaRepository categoriaRepository,
            EmpresaRepository empresaRepository,
            UsuarioActualService usuarioActualService,
            AuditoriaService auditoriaService) {

        this.categoriaRepository = categoriaRepository;
        this.empresaRepository = empresaRepository;
        this.usuarioActualService = usuarioActualService;
        this.auditoriaService = auditoriaService;
    }


    // LISTAR CATEGORIAS DE LA EMPRESA


    @GetMapping
    public ResponseEntity<List<CategoriaResponse>> listarCategorias() {

        Long empresaId =
                usuarioActualService.obtenerEmpresaIdActual();

        List<CategoriaResponse> categorias =
                categoriaRepository
                        .findByEmpresa_IdOrderByNombreAsc(empresaId)
                        .stream()
                        .map(this::convertirRespuesta)
                        .toList();

        return ResponseEntity.ok(categorias);
    }


    // CONSULTAR CATEGORIA POR ID


    @GetMapping("/{id}")
    public ResponseEntity<CategoriaResponse> obtenerCategoria(
            @PathVariable Long id) {

        Long empresaId =
                usuarioActualService.obtenerEmpresaIdActual();

        Categoria categoria = buscarCategoria(id, empresaId);

        return ResponseEntity.ok(
                convertirRespuesta(categoria)
        );
    }

    // CREAR CATEGORIA
    @PostMapping
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @Transactional
    public ResponseEntity<CategoriaResponse> crearCategoria(
            @RequestBody CategoriaRequest request) {

        validarNombre(request);

        Long empresaId =
                usuarioActualService.obtenerEmpresaIdActual();

        Long usuarioId =
                usuarioActualService.obtenerUsuarioIdActual();

        Empresa empresa = obtenerEmpresa(empresaId);

        Categoria categoria = new Categoria();

        categoria.setId(null);
        categoria.setNombre(request.nombre().trim());
        categoria.setEmpresa(empresa);

        Categoria guardada = categoriaRepository.save(categoria);

        auditoriaService.registrar(
                empresaId,
                usuarioId,
                null,
                "CREAR",
                "CATEGORIA",
                String.valueOf(guardada.getId()),
                "Se creó la categoría: " + guardada.getNombre(),
                null,
                null
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(convertirRespuesta(guardada));
    }

    // ACTUALIZAR CATEGORIA


    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @Transactional
    public ResponseEntity<CategoriaResponse> actualizarCategoria(
            @PathVariable Long id,
            @RequestBody CategoriaRequest datos) {

        validarNombre(datos);

        Long empresaId =
                usuarioActualService.obtenerEmpresaIdActual();

        Long usuarioId =
                usuarioActualService.obtenerUsuarioIdActual();

        Categoria categoria = buscarCategoria(id, empresaId);

        categoria.setNombre(datos.nombre().trim());

        Categoria actualizada =
                categoriaRepository.save(categoria);

        auditoriaService.registrar(
                empresaId,
                usuarioId,
                null,
                "ACTUALIZAR",
                "CATEGORIA",
                String.valueOf(actualizada.getId()),
                "Se actualizó la categoría: " + actualizada.getNombre(),
                null,
                null
        );

        return ResponseEntity.ok(
                convertirRespuesta(actualizada)
        );
    }


    // ELIMINAR CATEGORIA


    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @Transactional
    public ResponseEntity<Void> eliminarCategoria(
            @PathVariable Long id) {

        Long empresaId =
                usuarioActualService.obtenerEmpresaIdActual();

        Long usuarioId =
                usuarioActualService.obtenerUsuarioIdActual();

        Categoria categoria = buscarCategoria(id, empresaId);

        String nombreCategoria = categoria.getNombre();

        categoriaRepository.delete(categoria);

        auditoriaService.registrar(
                empresaId,
                usuarioId,
                null,
                "ELIMINAR",
                "CATEGORIA",
                String.valueOf(id),
                "Se eliminó la categoría: " + nombreCategoria,
                null,
                null
        );

        return ResponseEntity.noContent().build();
    }

    // BUSCAR CATEGORIA PERTENECIENTE A EMPRESA


    private Categoria buscarCategoria(
            Long categoriaId,
            Long empresaId) {

        if (categoriaId == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El identificador de categoría es obligatorio"
            );
        }

        return categoriaRepository
                .findByIdAndEmpresa_Id(categoriaId, empresaId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Categoría no encontrada en esta empresa"
                ));
    }

    // ==========================================
    // OBTENER EMPRESA AUTENTICADA
    // ==========================================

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

    // ==========================================
    // VALIDAR SOLICITUD
    // ==========================================

    private void validarNombre(CategoriaRequest request) {

        if (request == null ||
                request.nombre() == null ||
                request.nombre().isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El nombre de la categoría es obligatorio"
            );
        }

        if (request.nombre().trim().length() > 100) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El nombre no puede superar 100 caracteres"
            );
        }
    }

    // ==========================================
    // CONVERTIR ENTIDAD A DTO
    // ==========================================

    private CategoriaResponse convertirRespuesta(
            Categoria categoria) {

        return new CategoriaResponse(
                categoria.getId(),
                categoria.getNombre(),
                categoria.getEmpresa().getId()
        );
    }

    // ==========================================
    // DTO DE ENTRADA
    // ==========================================

    public record CategoriaRequest(
            String nombre
    ) {}

    // ==========================================
    // DTO DE RESPUESTA
    // ==========================================

    public record CategoriaResponse(
            Long id,
            String nombre,
            Long empresaId
    ) {}
}
