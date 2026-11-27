package com.stoki.backend.controller;

import com.stoki.backend.entity.Producto;
import com.stoki.backend.entity.Categoria;
import com.stoki.backend.service.ProductoService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import org.springframework.security.access.prepost.PreAuthorize;

import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/productos")
@CrossOrigin(origins = "*")
@PreAuthorize("hasAnyRole('ADMINISTRADOR', 'VENDEDOR')")
public class ProductoController {

    private final ProductoService productoService;

    public ProductoController(ProductoService productoService) {
        this.productoService = productoService;
    }

    // ==========================================
    // LISTAR PRODUCTOS
    // ==========================================

    @GetMapping
    public ResponseEntity<List<ProductoResponse>> listarProductos() {

        List<ProductoResponse> productos =
                productoService.listarProductos()
                        .stream()
                        .map(this::convertirRespuesta)
                        .toList();

        return ResponseEntity.ok(productos);
    }

    // ==========================================
    // CONSULTAR PRODUCTO POR ID
    // ==========================================

    @GetMapping("/{id}")
    public ResponseEntity<ProductoResponse> obtenerProducto(
            @PathVariable Long id) {

        Producto producto =
                productoService.obtenerProductoPorId(id);

        return ResponseEntity.ok(
                convertirRespuesta(producto)
        );
    }

    // ==========================================
    // CREAR PRODUCTO
    // ==========================================

    @PostMapping
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public ResponseEntity<ProductoResponse> crearProducto(
            @RequestBody ProductoRequest request) {

        Producto producto = convertirSolicitud(request);

        Producto nuevoProducto =
                productoService.crearProducto(producto);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(convertirRespuesta(nuevoProducto));
    }

    // ==========================================
    // ACTUALIZAR PRODUCTO
    // ==========================================

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public ResponseEntity<ProductoResponse> actualizarProducto(
            @PathVariable Long id,
            @RequestBody ProductoRequest request) {

        Producto datos = convertirSolicitud(request);

        Producto actualizado =
                productoService.actualizarProducto(id, datos);

        return ResponseEntity.ok(
                convertirRespuesta(actualizado)
        );
    }

    // ==========================================
    // ELIMINAR PRODUCTO
    // ==========================================

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public ResponseEntity<Void> eliminarProducto(
            @PathVariable Long id) {

        productoService.eliminarProducto(id);

        return ResponseEntity.noContent().build();
    }

    // ==========================================
    // BUSCAR PRODUCTOS POR NOMBRE
    // ==========================================

    @GetMapping("/buscar")
    public ResponseEntity<List<ProductoResponse>> buscarProductos(
            @RequestParam String nombre) {

        List<ProductoResponse> productos =
                productoService.buscarPorNombre(nombre)
                        .stream()
                        .map(this::convertirRespuesta)
                        .toList();

        return ResponseEntity.ok(productos);
    }

    // ==========================================
    // PRODUCTOS CON BAJO STOCK
    // ==========================================

    @GetMapping("/bajo-stock")
    public ResponseEntity<List<ProductoResponse>> obtenerProductosBajoStock() {

        List<ProductoResponse> productos =
                productoService.obtenerProductosBajoStock()
                        .stream()
                        .map(this::convertirRespuesta)
                        .toList();

        return ResponseEntity.ok(productos);
    }

    // ==========================================
    // VALOR TOTAL DEL INVENTARIO
    // ==========================================

    @GetMapping("/valor-inventario")
    public ResponseEntity<BigDecimal> calcularValorInventario() {

        BigDecimal valor =
                productoService.calcularValorTotalInventario();

        return ResponseEntity.ok(valor);
    }

    // ==========================================
    // CONVERTIR SOLICITUD A ENTIDAD
    // ==========================================

    private Producto convertirSolicitud(ProductoRequest request) {

        Producto producto = new Producto();

        producto.setNombre(request.nombre());
        producto.setDescripcion(request.descripcion());
        producto.setPrecio(request.precio());
        producto.setStock(request.stock());
        producto.setStockMinimo(request.stockMinimo());

        if (request.categoriaId() != null) {

            Categoria categoria = new Categoria();
            categoria.setId(request.categoriaId());

            producto.setCategoria(categoria);

        } else {
            producto.setCategoria(null);
        }

        return producto;
    }

    // ==========================================
    // CONVERTIR ENTIDAD A RESPUESTA
    // ==========================================

    private ProductoResponse convertirRespuesta(Producto producto) {

        return new ProductoResponse(
                producto.getId(),
                producto.getNombre(),
                producto.getDescripcion(),
                producto.getPrecio(),
                producto.getStock(),
                producto.getStockMinimo(),
                producto.getCategoria() != null
                        ? producto.getCategoria().getId()
                        : null,
                producto.getEmpresa() != null
                        ? producto.getEmpresa().getId()
                        : null
        );
    }

    // ==========================================
    // DTO DE ENTRADA
    // ==========================================

    public record ProductoRequest(
            String nombre,
            String descripcion,
            BigDecimal precio,
            Integer stock,
            Integer stockMinimo,
            Long categoriaId
    ) {}

    // ==========================================
    // DTO DE RESPUESTA
    // ==========================================

    public record ProductoResponse(
            Long id,
            String nombre,
            String descripcion,
            BigDecimal precio,
            Integer stock,
            Integer stockMinimo,
            Long categoriaId,
            Long empresaId
    ) {}
}
