
package com.stoki.backend.service;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ObjectNode;

import com.stoki.backend.entity.OperacionPendiente;
import com.stoki.backend.entity.OperacionSincronizada;
import com.stoki.backend.entity.Producto;

import com.stoki.backend.repository.OperacionPendienteRepository;
import com.stoki.backend.repository.OperacionSincronizadaRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class ProcesadorSincronizacionService {

    private final OperacionPendienteRepository pendienteRepository;
    private final OperacionSincronizadaRepository sincronizadaRepository;
    private final ProductoService productoService;
    private final ObjectMapper objectMapper;
    private final TransactionTemplate transactionTemplate;

    public ProcesadorSincronizacionService(
            OperacionPendienteRepository pendienteRepository,
            OperacionSincronizadaRepository sincronizadaRepository,
            ProductoService productoService,
            ObjectMapper objectMapper,
            PlatformTransactionManager transactionManager) {

        this.pendienteRepository = pendienteRepository;
        this.sincronizadaRepository = sincronizadaRepository;
        this.productoService = productoService;
        this.objectMapper = objectMapper;
        this.transactionTemplate =
                new TransactionTemplate(transactionManager);
    }

    public List<Map<String, Object>> procesarProductos(Long empresaId) {

        List<OperacionPendiente> operaciones =
                pendienteRepository.findByEmpresa_IdAndEstadoOrderByFechaRecepcionAsc(
                        empresaId,
                        "PENDIENTE"
                );

        List<Map<String, Object>> resultados = new ArrayList<>();

        for (OperacionPendiente operacion : operaciones) {

            if (!"PRODUCTO".equalsIgnoreCase(operacion.getEntidad())) {
                continue;
            }

            try {
                Map<String, Object> resultado =
                        transactionTemplate.execute(status ->
                                procesarOperacion(
                                        operacion.getId(),
                                        empresaId
                                )
                        );

                if (resultado != null) {
                    resultados.add(resultado);
                }

            } catch (Exception e) {

                registrarError(
                        operacion.getId(),
                        empresaId,
                        e
                );

                Map<String, Object> error = new LinkedHashMap<>();

                error.put("idOperacion", operacion.getIdOperacion());
                error.put("entidad", "PRODUCTO");
                error.put("tipoOperacion", operacion.getTipoOperacion());
                error.put("estado", "ERROR");
                error.put("mensaje", mensajeSeguro(e));

                resultados.add(error);
            }
        }

        return resultados;
    }

    private Map<String, Object> procesarOperacion(
            Long id,
            Long empresaId) {

        OperacionPendiente operacion =
                pendienteRepository.findById(id)
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "Operación pendiente no encontrada"
                                )
                        );

        if (operacion.getEmpresa() == null ||
                !empresaId.equals(operacion.getEmpresa().getId())) {

            throw new IllegalArgumentException(
                    "La operación no pertenece a esta empresa"
            );
        }

        JsonNode datos;

        try {
            datos = objectMapper.readTree(
                    operacion.getDatosJson()
            );

        } catch (Exception e) {
            throw new IllegalArgumentException(
                    "Los datos JSON del producto no son válidos"
            );
        }

        String tipo =
                operacion.getTipoOperacion().toUpperCase();

        String localId = datos.hasNonNull("localId")
                ? datos.get("localId").asText()
                : null;

        Long serverId = null;

        switch (tipo) {

            case "CREAR" -> {

                Producto producto = convertirProducto(datos);

                Producto guardado =
                        productoService.crearProducto(producto);

                if (guardado == null || guardado.getId() == null) {
                    throw new IllegalStateException(
                            "El servidor no devolvió el ID del producto creado"
                    );
                }

                serverId = guardado.getId();
            }

            case "ACTUALIZAR" -> {

                Long idProducto = obtenerId(datos);

                Producto producto = convertirProducto(datos);

                productoService.actualizarProducto(
                        idProducto,
                        producto
                );

                serverId = idProducto;
            }

            case "ELIMINAR" -> {

                Long idProducto = obtenerId(datos);

                productoService.eliminarProducto(idProducto);

                serverId = idProducto;
            }

            default -> throw new IllegalArgumentException(
                    "Tipo de operación no soportado"
            );
        }

        operacion.setEstado("PROCESADA");
        operacion.setFechaProcesamiento(LocalDateTime.now());

        operacion.setMensajeResultado(
                "Producto sincronizado correctamente"
        );

        pendienteRepository.save(operacion);

        actualizarHistorial(
                operacion,
                "PROCESADA",
                "Producto sincronizado correctamente"
        );

        Map<String, Object> resultado = new LinkedHashMap<>();

        resultado.put("idOperacion", operacion.getIdOperacion());
        resultado.put("entidad", "PRODUCTO");
        resultado.put("tipoOperacion", tipo);
        resultado.put("estado", "PROCESADA");

        resultado.put(
                "mensaje",
                "Producto sincronizado correctamente"
        );

        // Enviar a Flutter la relación entre los identificadores.
        if (localId != null && serverId != null) {
            resultado.put("localId", localId);
            resultado.put("serverId", serverId);
        }

        return resultado;
    }

    private Producto convertirProducto(JsonNode datos) {

        try {

            if (!(datos instanceof ObjectNode)) {
                throw new IllegalArgumentException(
                        "Los datos del producto deben ser un objeto JSON"
                );
            }

            ObjectNode json = (ObjectNode) datos.deepCopy();

            json.remove("localId");
            json.remove("pendienteSincronizacion");

            if (json.has("categoriaId")) {

                ObjectNode categoria =
                        objectMapper.createObjectNode();

                categoria.set("id", json.get("categoriaId"));

                json.set("categoria", categoria);

                json.remove("categoriaId");
            }

            // El ID local no debe enviarse como ID definitivo.
            if (json.has("id") &&
                    !json.get("id").canConvertToLong()) {

                json.remove("id");
            }

            return objectMapper.treeToValue(
                    json,
                    Producto.class
            );

        } catch (Exception e) {

            throw new IllegalArgumentException(
                    "No se pudieron interpretar los datos del producto"
            );
        }
    }

    private Long obtenerId(JsonNode datos) {

        if (!datos.hasNonNull("id") ||
                !datos.get("id").canConvertToLong()) {

            throw new IllegalArgumentException(
                    "Falta un identificador válido del producto"
            );
        }

        return datos.get("id").asLong();
    }

    private void registrarError(
            Long id,
            Long empresaId,
            Exception error) {

        transactionTemplate.executeWithoutResult(status -> {

            OperacionPendiente operacion =
                    pendienteRepository.findById(id).orElse(null);

            if (operacion == null ||
                    operacion.getEmpresa() == null ||
                    !empresaId.equals(operacion.getEmpresa().getId())) {

                return;
            }

            operacion.setEstado("ERROR");
            operacion.setFechaProcesamiento(LocalDateTime.now());

            operacion.setMensajeResultado(
                    mensajeSeguro(error)
            );

            pendienteRepository.save(operacion);

            actualizarHistorial(
                    operacion,
                    "ERROR",
                    mensajeSeguro(error)
            );
        });
    }

    private void actualizarHistorial(
            OperacionPendiente operacion,
            String estado,
            String mensaje) {

        OperacionSincronizada historial =
                sincronizadaRepository
                        .findByEmpresa_IdAndIdOperacion(
                                operacion.getEmpresa().getId(),
                                operacion.getIdOperacion()
                        )
                        .orElseThrow(() ->
                                new IllegalStateException(
                                        "No se encontró el historial"
                                )
                        );

        historial.setEstado(estado);
        historial.setMensajeResultado(mensaje);

        sincronizadaRepository.save(historial);
    }

    private String mensajeSeguro(Exception error) {

        String mensaje = error.getMessage();

        if (mensaje == null || mensaje.isBlank()) {
            return "No fue posible procesar la operación";
        }

        return mensaje.length() > 500
                ? mensaje.substring(0, 500)
                : mensaje;
    }
}
