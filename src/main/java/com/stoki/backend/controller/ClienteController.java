
package com.stoki.backend.controller;

import com.stoki.backend.entity.Cliente;
import com.stoki.backend.service.ClienteService;
import com.stoki.backend.service.UsuarioActualService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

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

    // ==========================================
    // LISTAR CLIENTES
    // ==========================================

    @GetMapping
    public ResponseEntity<List<ClienteResponse>> listarClientes() {

        Long empresaId =
                usuarioActualService.obtenerEmpresaIdActual();

        List<ClienteResponse> clientes =
                clienteService.listarClientes()
                        .stream()
                        .map(cliente ->
                                convertirRespuesta(cliente, empresaId))
                        .toList();

        return ResponseEntity.ok(clientes);
    }

    // ==========================================
    // CONSULTAR CLIENTE POR ID
    // ==========================================

    @GetMapping("/{id}")
    public ResponseEntity<ClienteResponse> obtenerCliente(
            @PathVariable Long id) {

        Long empresaId =
                usuarioActualService.obtenerEmpresaIdActual();

        Cliente cliente = clienteService.obtenerPorId(id);

        return ResponseEntity.ok(
                convertirRespuesta(cliente, empresaId)
        );
    }

    // ==========================================
    // BUSCAR CLIENTES POR NOMBRE
    // ==========================================

    @GetMapping("/buscar")
    public ResponseEntity<List<ClienteResponse>> buscarClientes(
            @RequestParam String nombre) {

        Long empresaId =
                usuarioActualService.obtenerEmpresaIdActual();

        List<ClienteResponse> clientes =
                clienteService.buscarPorNombre(nombre)
                        .stream()
                        .map(cliente ->
                                convertirRespuesta(cliente, empresaId))
                        .toList();

        return ResponseEntity.ok(clientes);
    }

    // ==========================================
    // REGISTRAR CLIENTE
    // ==========================================

    @PostMapping
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public ResponseEntity<ClienteResponse> crearCliente(
            @RequestBody ClienteRequest request) {

        Cliente datos = new Cliente();

        datos.setNombre(request.nombre());
        datos.setTelefono(request.telefono());

        Cliente nuevoCliente =
                clienteService.crearCliente(datos);

        Long empresaId =
                usuarioActualService.obtenerEmpresaIdActual();

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(convertirRespuesta(nuevoCliente, empresaId));
    }

    // ==========================================
    // ACTUALIZAR CLIENTE
    // ==========================================

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public ResponseEntity<ClienteResponse> actualizarCliente(
            @PathVariable Long id,
            @RequestBody ClienteRequest request) {

        Cliente datos = new Cliente();

        datos.setNombre(request.nombre());
        datos.setTelefono(request.telefono());

        Cliente actualizado =
                clienteService.actualizarCliente(id, datos);

        Long empresaId =
                usuarioActualService.obtenerEmpresaIdActual();

        return ResponseEntity.ok(
                convertirRespuesta(actualizado, empresaId)
        );
    }

    // ==========================================
    // ELIMINAR CLIENTE
    // ==========================================

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public ResponseEntity<Void> eliminarCliente(
            @PathVariable Long id) {

        clienteService.eliminarCliente(id);

        return ResponseEntity.noContent().build();
    }

    // ==========================================
    // CONVERTIR ENTIDAD A DTO
    // ==========================================

    private ClienteResponse convertirRespuesta(
            Cliente cliente,
            Long empresaId) {

        return new ClienteResponse(
                cliente.getId(),
                cliente.getNombre(),
                cliente.getTelefono(),
                empresaId
        );
    }

    // ==========================================
    // SOLICITUD DE CLIENTE
    // ==========================================

    public record ClienteRequest(
            String nombre,
            String telefono
    ) {}

    // ==========================================
    // RESPUESTA DE CLIENTE
    // ==========================================

    public record ClienteResponse(
            Long id,
            String nombre,
            String telefono,
            Long empresaId
    ) {}
}
