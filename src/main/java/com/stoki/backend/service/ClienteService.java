package com.stoki.backend.service;

import com.stoki.backend.entity.Cliente;
import com.stoki.backend.entity.Empresa;
import com.stoki.backend.repository.ClienteRepository;
import com.stoki.backend.repository.EmpresaRepository;
import com.stoki.backend.repository.FacturaRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@Transactional
public class ClienteService {

    private final ClienteRepository clienteRepository;
    private final EmpresaRepository empresaRepository;
    private final FacturaRepository facturaRepository;
    private final UsuarioActualService usuarioActualService;

    public ClienteService(
            ClienteRepository clienteRepository,
            EmpresaRepository empresaRepository,
            FacturaRepository facturaRepository,
            UsuarioActualService usuarioActualService) {

        this.clienteRepository = clienteRepository;
        this.empresaRepository = empresaRepository;
        this.facturaRepository = facturaRepository;
        this.usuarioActualService = usuarioActualService;
    }

    @Transactional(readOnly = true)
    public List<Cliente> listarClientes() {
        Long empresaId = usuarioActualService.obtenerEmpresaIdActual();
        return clienteRepository.findByEmpresa_IdOrderByNombreAsc(empresaId);
    }

    @Transactional(readOnly = true)
    public Cliente obtenerPorId(Long id) {
        Long empresaId = usuarioActualService.obtenerEmpresaIdActual();
        return clienteRepository.findByIdAndEmpresa_Id(id, empresaId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Cliente no encontrado en esta empresa"));
    }

    // Map clienteId -> resumen {cantidadCompras, totalComprado}
    @Transactional(readOnly = true)
    public Map<Long, ResumenCompras> obtenerResumenComprasClientes() {
        Long empresaId = usuarioActualService.obtenerEmpresaIdActual();
        List<Object[]> filas =
                facturaRepository.obtenerResumenComprasPorCliente(empresaId);

        Map<Long, ResumenCompras> resumen = new HashMap<>();
        for (Object[] fila : filas) {
            Long clienteId = ((Number) fila[0]).longValue();
            long cantidad = ((Number) fila[1]).longValue();
            BigDecimal total = fila[2] instanceof BigDecimal
                    ? (BigDecimal) fila[2]
                    : new BigDecimal(fila[2].toString());

            resumen.put(clienteId, new ResumenCompras(cantidad, total));
        }
        return resumen;
    }

    public Cliente crearCliente(Cliente datos) {
        validarCliente(datos);
        Long empresaId = usuarioActualService.obtenerEmpresaIdActual();
        Empresa empresa = obtenerEmpresa(empresaId);

        Cliente cliente = new Cliente();
        cliente.setId(null);
        cliente.setNombre(datos.getNombre().trim());
        cliente.setTelefono(datos.getTelefono());
        cliente.setEmpresa(empresa);
        return clienteRepository.save(cliente);
    }

    public Cliente actualizarCliente(Long id, Cliente datos) {
        validarCliente(datos);
        Cliente cliente = obtenerPorId(id);
        cliente.setNombre(datos.getNombre().trim());
        cliente.setTelefono(datos.getTelefono());
        return clienteRepository.save(cliente);
    }

    public void eliminarCliente(Long id) {
        Cliente cliente = obtenerPorId(id);
        clienteRepository.delete(cliente);
    }

    @Transactional(readOnly = true)
    public List<Cliente> buscarPorNombre(String nombre) {
        Long empresaId = usuarioActualService.obtenerEmpresaIdActual();
        if (nombre == null || nombre.isBlank()) return listarClientes();

        return clienteRepository.findByEmpresa_IdAndNombreContainingIgnoreCase(
                empresaId, nombre.trim());
    }

    private Empresa obtenerEmpresa(Long empresaId) {
        Empresa empresa = empresaRepository.findById(empresaId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Empresa no encontrada"));

        if (!"ACTIVA".equalsIgnoreCase(empresa.getEstado())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN, "La empresa está inactiva");
        }
        return empresa;
    }

    private void validarCliente(Cliente cliente) {
        if (cliente == null || cliente.getNombre() == null
                || cliente.getNombre().isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "El nombre del cliente es obligatorio");
        }
        if (cliente.getNombre().trim().length() > 100) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "El nombre no puede superar 100 caracteres");
        }
        if (cliente.getTelefono() != null && cliente.getTelefono().length() > 25) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "El teléfono no puede superar 25 caracteres");
        }
    }

    public record ResumenCompras(long cantidadCompras, BigDecimal totalComprado) {}
}
