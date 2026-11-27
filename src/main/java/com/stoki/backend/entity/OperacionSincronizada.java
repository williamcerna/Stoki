
package com.stoki.backend.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "operaciones_sincronizadas",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_operacion_empresa",
                        columnNames = {"empresa_id", "id_operacion"}
                )
        }
)
public class OperacionSincronizada {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // UUID generado por el dispositivo móvil
    @Column(name = "id_operacion",
            nullable = false,
            length = 36)
    private String idOperacion;

    // Identificador del dispositivo que originó el cambio
    @Column(name = "dispositivo_id",
            nullable = false,
            length = 100)
    private String dispositivoId;

    // PRODUCTO, CLIENTE, FACTURA, PAGO, etc.
    @Column(nullable = false, length = 40)
    private String entidad;

    // CREAR, ACTUALIZAR o ELIMINAR
    @Column(name = "tipo_operacion",
            nullable = false,
            length = 20)
    private String tipoOperacion;

    // PENDIENTE, PROCESADA o ERROR
    @Column(nullable = false, length = 20)
    private String estado = "PENDIENTE";

    // Fecha registrada en el dispositivo
    @Column(name = "fecha_cliente")
    private LocalDateTime fechaCliente;

    // Fecha de recepción en el servidor
    @Column(name = "fecha_servidor",
            nullable = false,
            updatable = false)
    private LocalDateTime fechaServidor;

    // Mensaje de resultado del procesamiento
    @Column(name = "mensaje_resultado", length = 500)
    private String mensajeResultado;

    // Empresa propietaria de la operación
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "empresa_id", nullable = false)
    private Empresa empresa;

    // Usuario que envió la operación
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    public OperacionSincronizada() {
    }

    @PrePersist
    public void antesDeGuardar() {
        if (fechaServidor == null) {
            fechaServidor = LocalDateTime.now();
        }

        if (estado == null) {
            estado = "PENDIENTE";
        }
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getIdOperacion() {
        return idOperacion;
    }

    public void setIdOperacion(String idOperacion) {
        this.idOperacion = idOperacion;
    }

    public String getDispositivoId() {
        return dispositivoId;
    }

    public void setDispositivoId(String dispositivoId) {
        this.dispositivoId = dispositivoId;
    }

    public String getEntidad() {
        return entidad;
    }

    public void setEntidad(String entidad) {
        this.entidad = entidad;
    }

    public String getTipoOperacion() {
        return tipoOperacion;
    }

    public void setTipoOperacion(String tipoOperacion) {
        this.tipoOperacion = tipoOperacion;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    public LocalDateTime getFechaCliente() {
        return fechaCliente;
    }

    public void setFechaCliente(LocalDateTime fechaCliente) {
        this.fechaCliente = fechaCliente;
    }

    public LocalDateTime getFechaServidor() {
        return fechaServidor;
    }

    public void setFechaServidor(LocalDateTime fechaServidor) {
        this.fechaServidor = fechaServidor;
    }

    public String getMensajeResultado() {
        return mensajeResultado;
    }

    public void setMensajeResultado(String mensajeResultado) {
        this.mensajeResultado = mensajeResultado;
    }

    public Empresa getEmpresa() {
        return empresa;
    }

    public void setEmpresa(Empresa empresa) {
        this.empresa = empresa;
    }

    public Usuario getUsuario() {
        return usuario;
    }

    public void setUsuario(Usuario usuario) {
        this.usuario = usuario;
    }
}
