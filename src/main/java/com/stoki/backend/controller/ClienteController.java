package com.stoki.backend.controller;

import com.stoki.backend.entity.Cliente;
import com.stoki.backend.service.ClienteService;
import com.stoki.backend.service.ClienteService.ResumenCompras;
import com.stoki.backend.service.UsuarioActualService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/clientes")
@CrossOrigin(origins = "*")
@PreAuthorize("hasAnyRole('ADMINISTRADOR', 'VENDEDOR')")
public class ClienteController {

    private final ClienteService clienteService;
    private final UsuarioActualService usuarioActualService;

    public ClienteController(
            ClienteService clienteService,
            UsuarioActualService usuarioActualService) {
        this.clienteService = clienteService;
        this.usuarioActualService = usuarioActualService;
    }

    @GetMapping
    public ResponseEntity<List<ClienteResponse>> listarClientes() {
        Long empresaId = usuarioActualService.obtenerEmpresaIdActual();
        Map<Long, ResumenCompras> resumen =
                clienteService.obtenerResumenComprasClientes();

        List<ClienteResponse> clientes = clienteService.listarClientes()
                .stream()
                .map(cliente -> convertirRespuesta(cliente, empresaId, resumen))
                .toList();

        return ResponseEntity.ok(clientes);
    }

    @GetMapping("/{id}")
    public ResponseEntity<ClienteResponse> obtenerCliente(@PathVariable Long id) {
        Long empresaId = usuarioActualService.obtenerEmpresaIdActual();
        Map<Long, ResumenCompras> resumen =
                clienteService.obtenerResumenComprasClientes();

        Cliente cliente = clienteService.obtenerPorId(id);
        return ResponseEntity.ok(convertirRespuesta(cliente, empresaId, resumen));
    }

    @GetMapping("/buscar")
    public ResponseEntity<List<ClienteResponse>> buscarClientes(
            @RequestParam String nombre) {
        Long empresaId = usuarioActualService.obtenerEmpresaIdActual();
        Map<Long, ResumenCompras> resumen =
                clienteService.obtenerResumenComprasClientes();

        List<ClienteResponse> clientes = clienteService.buscarPorNombre(nombre)
                .stream()
                .map(cliente -> convertirRespuesta(cliente, empresaId, resumen))
                .toList();

        return ResponseEntity.ok(clientes);
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public ResponseEntity<ClienteResponse> crearCliente(
            @RequestBody ClienteRequest request) {
        Cliente datos = new Cliente();
        datos.setNombre(request.nombre());
        datos.setTelefono(request.telefono());

        Cliente nuevoCliente = clienteService.crearCliente(datos);
        Long empresaId = usuarioActualService.obtenerEmpresaIdActual();

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(convertirRespuesta(
                        nuevoCliente, empresaId,
                        clienteService.obtenerResumenComprasClientes()));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public ResponseEntity<ClienteResponse> actualizarCliente(
            @PathVariable Long id,
            @RequestBody ClienteRequest request) {
        Cliente datos = new Cliente();
        datos.setNombre(request.nombre());
        datos.setTelefono(request.telefono());

        Cliente actualizado = clienteService.actualizarCliente(id, datos);
        Long empresaId = usuarioActualService.obtenerEmpresaIdActual();

        return ResponseEntity.ok(convertirRespuesta(
                actualizado, empresaId,
                clienteService.obtenerResumenComprasClientes()));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public ResponseEntity<Void> eliminarCliente(@PathVariable Long id) {
        clienteService.eliminarCliente(id);
        return ResponseEntity.noContent().build();
    }

    private ClienteResponse convertirRespuesta(
            Cliente cliente,
            Long empresaId,
            Map<Long, ResumenCompras> resumen) {

        ResumenCompras datos = resumen.get(cliente.getId());
        long cantidad = datos != null ? datos.cantidadCompras() : 0L;
        BigDecimal total = datos != null
                ? datos.totalComprado()
                : BigDecimal.ZERO;

        return new ClienteResponse(
                cliente.getId(),
                cliente.getNombre(),
                cliente.getTelefono(),
                empresaId,
                cantidad,
                total
        );
    }

    public record ClienteRequest(String nombre, String telefono) {}

    public record ClienteResponse(
            Long id,
            String nombre,
            String telefono,
            Long empresaId,
            long cantidadCompras,
            BigDecimal totalComprado
    ) {}
}
