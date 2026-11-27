package com.stoki.backend.service;

import com.stoki.backend.entity.Producto;
import com.stoki.backend.entity.Categoria;
import com.stoki.backend.entity.Empresa;

import com.stoki.backend.repository.ProductoRepository;
import com.stoki.backend.repository.CategoriaRepository;
import com.stoki.backend.repository.EmpresaRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;

@Service
@Transactional
public class ProductoService {

    private final ProductoRepository productoRepository;
    private final CategoriaRepository categoriaRepository;
    private final EmpresaRepository empresaRepository;
    private final UsuarioActualService usuarioActualService;
    private final AuditoriaService auditoriaService;

    public ProductoService(
            ProductoRepository productoRepository,
            CategoriaRepository categoriaRepository,
            EmpresaRepository empresaRepository,
            UsuarioActualService usuarioActualService,
            AuditoriaService auditoriaService) {

        this.productoRepository = productoRepository;
        this.categoriaRepository = categoriaRepository;
        this.empresaRepository = empresaRepository;
        this.usuarioActualService = usuarioActualService;
        this.auditoriaService = auditoriaService;
    }

    // ==========================================
    // LISTAR PRODUCTOS
    // ==========================================

    @Transactional(readOnly = true)
    public List<Producto> listarProductos() {

        Long empresaId =
                usuarioActualService.obtenerEmpresaIdActual();

        return productoRepository
                .findByEmpresa_IdOrderByNombreAsc(empresaId);
    }

    public List<Producto> listarPorEmpresa() {
        return listarProductos();
    }

    // ==========================================
    // OBTENER PRODUCTO POR ID
    // ==========================================

    @Transactional(readOnly = true)
    public Producto obtenerProductoPorId(Long id) {

        Long empresaId =
                usuarioActualService.obtenerEmpresaIdActual();

        return productoRepository
                .findByIdAndEmpresa_Id(id, empresaId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Producto no encontrado en esta empresa"
                ));
    }

    public Producto obtenerPorId(Long id) {
        return obtenerProductoPorId(id);
    }

    // ==========================================
    // CREAR PRODUCTO
    // ==========================================

    public Producto crearProducto(Producto producto) {

        validarProducto(producto);

        Long empresaId =
                usuarioActualService.obtenerEmpresaIdActual();

        Long usuarioId =
                usuarioActualService.obtenerUsuarioIdActual();

        Empresa empresa = obtenerEmpresa(empresaId);

        producto.setId(null);
        producto.setEmpresa(empresa);

        Categoria categoria = obtenerCategoria(
                producto.getCategoria(),
                empresaId
        );

        producto.setCategoria(categoria);

        Producto guardado = productoRepository.save(producto);

        // Registrar auditoría
        auditoriaService.registrar(
                empresaId,
                usuarioId,
                null,
                "CREAR",
                "PRODUCTO",
                String.valueOf(guardado.getId()),
                "Se creó el producto: " + guardado.getNombre(),
                null,
                null
        );

        return guardado;
    }

    public Producto registrar(Producto producto) {
        return crearProducto(producto);
    }

    // ==========================================
    // ACTUALIZAR PRODUCTO
    // ==========================================

    public Producto actualizarProducto(
            Long id,
            Producto datos) {

        validarProducto(datos);

        Long empresaId =
                usuarioActualService.obtenerEmpresaIdActual();

        Long usuarioId =
                usuarioActualService.obtenerUsuarioIdActual();

        Producto producto = obtenerProductoPorId(id);

        producto.setNombre(datos.getNombre().trim());
        producto.setDescripcion(datos.getDescripcion());
        producto.setPrecio(datos.getPrecio());
        producto.setStock(datos.getStock());
        producto.setStockMinimo(datos.getStockMinimo());

        Categoria categoria = obtenerCategoria(
                datos.getCategoria(),
                empresaId
        );

        producto.setCategoria(categoria);
        producto.setEmpresa(obtenerEmpresa(empresaId));

        Producto actualizado = productoRepository.save(producto);

        // Registrar auditoría
        auditoriaService.registrar(
                empresaId,
                usuarioId,
                null,
                "ACTUALIZAR",
                "PRODUCTO",
                String.valueOf(actualizado.getId()),
                "Se actualizó el producto: " + actualizado.getNombre(),
                null,
                null
        );

        return actualizado;
    }

    public Producto actualizar(Long id, Producto datos) {
        return actualizarProducto(id, datos);
    }

    // ==========================================
    // ELIMINAR PRODUCTO
    // ==========================================

    public void eliminarProducto(Long id) {

        Long empresaId =
                usuarioActualService.obtenerEmpresaIdActual();

        Long usuarioId =
                usuarioActualService.obtenerUsuarioIdActual();

        Producto producto = obtenerProductoPorId(id);

        String nombreProducto = producto.getNombre();

        productoRepository.delete(producto);

        // Registrar auditoría
        auditoriaService.registrar(
                empresaId,
                usuarioId,
                null,
                "ELIMINAR",
                "PRODUCTO",
                String.valueOf(id),
                "Se eliminó el producto: " + nombreProducto,
                null,
                null
        );
    }

    public void eliminar(Long id) {
        eliminarProducto(id);
    }

    // ==========================================
    // BUSCAR PRODUCTOS POR NOMBRE
    // ==========================================

    @Transactional(readOnly = true)
    public List<Producto> buscarPorNombre(String nombre) {

        Long empresaId =
                usuarioActualService.obtenerEmpresaIdActual();

        if (nombre == null || nombre.isBlank()) {
            return listarProductos();
        }

        return productoRepository
                .findByEmpresa_IdAndNombreContainingIgnoreCase(
                        empresaId,
                        nombre.trim()
                );
    }

    // ==========================================
    // PRODUCTOS CON BAJO STOCK
    // ==========================================

    @Transactional(readOnly = true)
    public List<Producto> obtenerProductosBajoStock() {

        return listarProductos()
                .stream()
                .filter(producto ->
                        producto.getStock() != null &&
                                producto.getStockMinimo() != null &&
                                producto.getStock() <= producto.getStockMinimo()
                )
                .toList();
    }

    // ==========================================
    // CALCULAR VALOR DEL INVENTARIO
    // ==========================================

    @Transactional(readOnly = true)
    public BigDecimal calcularValorTotalInventario() {

        return listarProductos()
                .stream()
                .filter(producto ->
                        producto.getPrecio() != null &&
                                producto.getStock() != null
                )
                .map(producto ->
                        producto.getPrecio().multiply(
                                BigDecimal.valueOf(producto.getStock())
                        )
                )
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    // ==========================================
    // OBTENER EMPRESA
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
    // VALIDAR CATEGORÍA
    // ==========================================

    private Categoria obtenerCategoria(
            Categoria categoriaDatos,
            Long empresaId) {

        if (categoriaDatos == null ||
                categoriaDatos.getId() == null) {
            return null;
        }

        return categoriaRepository
                .findByIdAndEmpresa_Id(
                        categoriaDatos.getId(),
                        empresaId
                )
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "La categoría no existe o pertenece a otra empresa"
                ));
    }

    // ==========================================
    // VALIDAR PRODUCTO
    // ==========================================

    private void validarProducto(Producto producto) {

        if (producto == null ||
                producto.getNombre() == null ||
                producto.getNombre().isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El nombre del producto es obligatorio"
            );
        }

        if (producto.getPrecio() == null ||
                producto.getPrecio().compareTo(BigDecimal.ZERO) < 0) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El precio no puede ser negativo ni estar vacío"
            );
        }

        if (producto.getStock() == null ||
                producto.getStock() < 0) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El stock no puede ser negativo ni estar vacío"
            );
        }

        if (producto.getStockMinimo() == null ||
                producto.getStockMinimo() < 0) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El stock mínimo no puede ser negativo ni estar vacío"
            );
        }
    }
}
