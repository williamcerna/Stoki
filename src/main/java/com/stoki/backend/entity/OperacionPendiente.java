
package com.stoki.backend.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "operaciones_pendientes",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_operacion_pendiente_empresa_uuid",
                        columnNames = {"empresa_id", "id_operacion"}
                )
        }
)
public class OperacionPendiente {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "id_operacion",
            nullable = false,
            length = 36)
    private String idOperacion;

    @Column(name = "dispositivo_id",
            nullable = false,
            length = 100)
    private String dispositivoId;

    @Column(nullable = false, length = 40)
    private String entidad;

    @Column(name = "tipo_operacion",
            nullable = false,
            length = 20)
    private String tipoOperacion;

    // Contenido JSON recibido desde el dispositivo
    @Column(name = "datos_json",
            nullable = false,
            columnDefinition = "TEXT")
    private String datosJson;

    // PENDIENTE, PROCESADA o ERROR
    @Column(nullable = false, length = 20)
    private String estado = "PENDIENTE";

    @Column(name = "fecha_cliente")
    private LocalDateTime fechaCliente;

    @Column(name = "fecha_recepcion",
            nullable = false,
            updatable = false)
    private LocalDateTime fechaRecepcion;

    @Column(name = "fecha_procesamiento")
    private LocalDateTime fechaProcesamiento;

    @Column(name = "mensaje_resultado", length = 500)
    private String mensajeResultado;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "empresa_id", nullable = false)
    private Empresa empresa;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    public OperacionPendiente() {
    }

    @PrePersist
    public void antesDeGuardar() {

        if (fechaRecepcion == null) {
            fechaRecepcion = LocalDateTime.now();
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

    public String getDatosJson() {
        return datosJson;
    }

    public void setDatosJson(String datosJson) {
        this.datosJson = datosJson;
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

    public LocalDateTime getFechaRecepcion() {
        return fechaRecepcion;
    }

    public void setFechaRecepcion(LocalDateTime fechaRecepcion) {
        this.fechaRecepcion = fechaRecepcion;
    }

    public LocalDateTime getFechaProcesamiento() {
        return fechaProcesamiento;
    }

    public void setFechaProcesamiento(LocalDateTime fechaProcesamiento) {
        this.fechaProcesamiento = fechaProcesamiento;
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
