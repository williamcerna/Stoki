
package com.stoki.backend.service;

import com.stoki.backend.entity.Cliente;
import com.stoki.backend.entity.Empresa;

import com.stoki.backend.repository.ClienteRepository;
import com.stoki.backend.repository.EmpresaRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@Transactional
public class ClienteService {

    private final ClienteRepository clienteRepository;
    private final EmpresaRepository empresaRepository;
    private final UsuarioActualService usuarioActualService;

    public ClienteService(
            ClienteRepository clienteRepository,
            EmpresaRepository empresaRepository,
            UsuarioActualService usuarioActualService) {

        this.clienteRepository = clienteRepository;
        this.empresaRepository = empresaRepository;
        this.usuarioActualService = usuarioActualService;
    }

    // ==========================================
    // LISTAR CLIENTES
    // ==========================================

    @Transactional(readOnly = true)
    public List<Cliente> listarClientes() {

        Long empresaId =
                usuarioActualService.obtenerEmpresaIdActual();

        return clienteRepository
                .findByEmpresa_IdOrderByNombreAsc(empresaId);
    }

    // ==========================================
    // OBTENER CLIENTE POR ID
    // ==========================================

    @Transactional(readOnly = true)
    public Cliente obtenerPorId(Long id) {

        Long empresaId =
                usuarioActualService.obtenerEmpresaIdActual();

        return clienteRepository
                .findByIdAndEmpresa_Id(id, empresaId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Cliente no encontrado en esta empresa"
                ));
    }

    // ==========================================
    // CREAR CLIENTE
    // ==========================================

    public Cliente crearCliente(Cliente datos) {

        validarCliente(datos);

        Long empresaId =
                usuarioActualService.obtenerEmpresaIdActual();

        Empresa empresa = obtenerEmpresa(empresaId);

        Cliente cliente = new Cliente();

        cliente.setId(null);
        cliente.setNombre(datos.getNombre().trim());
        cliente.setTelefono(datos.getTelefono());
        cliente.setEmpresa(empresa);

        return clienteRepository.save(cliente);
    }

    // ==========================================
    // ACTUALIZAR CLIENTE
    // ==========================================

    public Cliente actualizarCliente(
            Long id,
            Cliente datos) {

        validarCliente(datos);

        // Obtener cliente dentro de la empresa autenticada
        Cliente cliente = obtenerPorId(id);

        cliente.setNombre(datos.getNombre().trim());
        cliente.setTelefono(datos.getTelefono());

        return clienteRepository.save(cliente);
    }

    // ==========================================
    // ELIMINAR CLIENTE
    // ==========================================

    public void eliminarCliente(Long id) {

        Cliente cliente = obtenerPorId(id);

        clienteRepository.delete(cliente);
    }

    // ==========================================
    // BUSCAR CLIENTES POR NOMBRE
    // ==========================================

    @Transactional(readOnly = true)
    public List<Cliente> buscarPorNombre(String nombre) {

        Long empresaId =
                usuarioActualService.obtenerEmpresaIdActual();

        if (nombre == null || nombre.isBlank()) {
            return listarClientes();
        }

        return clienteRepository
                .findByEmpresa_IdAndNombreContainingIgnoreCase(
                        empresaId,
                        nombre.trim()
                );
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
    // VALIDAR CLIENTE
    // ==========================================

    private void validarCliente(Cliente cliente) {

        if (cliente == null ||
                cliente.getNombre() == null ||
                cliente.getNombre().isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El nombre del cliente es obligatorio"
            );
        }

        if (cliente.getNombre().trim().length() > 100) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El nombre no puede superar 100 caracteres"
            );
        }

        if (cliente.getTelefono() != null &&
                cliente.getTelefono().length() > 25) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El teléfono no puede superar 25 caracteres"
            );
        }
    }
}
