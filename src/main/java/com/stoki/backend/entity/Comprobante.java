
package com.stoki.backend.entity;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(
        name = "comprobantes",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_comprobante_empresa_numero",
                        columnNames = {"empresa_id", "numero_comprobante"}
                ),
                @UniqueConstraint(
                        name = "uk_comprobante_empresa_operacion",
                        columnNames = {"empresa_id", "id_operacion"}
                )
        }
)
public class Comprobante {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(
            name = "numero_comprobante",
            nullable = false,
            length = 40
    )
    private String numeroComprobante;

    @Column(
            name = "codigo_verificacion",
            nullable = false,
            unique = true,
            length = 36
    )
    private String codigoVerificacion;

    @Column(name = "fecha_emision",
            nullable = false,
            updatable = false)
    private LocalDateTime fechaEmision;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal subtotal;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal impuestos = BigDecimal.ZERO;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal total;

    @Column(nullable = false, length = 10)
    private String moneda = "USD";

    // EMITIDO o ANULADO
    @Column(nullable = false, length = 20)
    private String estado = "EMITIDO";

    // Identificador de operación para sincronización
    @Column(name = "id_operacion",
            nullable = false,
            length = 36)
    private String idOperacion;

    // Relación con Factura se completará en la integración
    @Column(name = "factura_id", nullable = false)
    private Long facturaId;

    // Empresa propietaria del comprobante
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "empresa_id", nullable = false)
    private Empresa empresa;

    // Usuario que emitió el comprobante
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    public Comprobante() {
    }

    @PrePersist
    public void antesDeGuardar() {

        if (fechaEmision == null) {
            fechaEmision = LocalDateTime.now();
        }

        if (impuestos == null) {
            impuestos = BigDecimal.ZERO;
        }

        if (moneda == null) {
            moneda = "USD";
        }

        if (estado == null) {
            estado = "EMITIDO";
        }
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getNumeroComprobante() {
        return numeroComprobante;
    }

    public void setNumeroComprobante(String numeroComprobante) {
        this.numeroComprobante = numeroComprobante;
    }

    public String getCodigoVerificacion() {
        return codigoVerificacion;
    }

    public void setCodigoVerificacion(String codigoVerificacion) {
        this.codigoVerificacion = codigoVerificacion;
    }

    public LocalDateTime getFechaEmision() {
        return fechaEmision;
    }

    public void setFechaEmision(LocalDateTime fechaEmision) {
        this.fechaEmision = fechaEmision;
    }

    public BigDecimal getSubtotal() {
        return subtotal;
    }

    public void setSubtotal(BigDecimal subtotal) {
        this.subtotal = subtotal;
    }

    public BigDecimal getImpuestos() {
        return impuestos;
    }

    public void setImpuestos(BigDecimal impuestos) {
        this.impuestos = impuestos;
    }

    public BigDecimal getTotal() {
        return total;
    }

    public void setTotal(BigDecimal total) {
        this.total = total;
    }

    public String getMoneda() {
        return moneda;
    }

    public void setMoneda(String moneda) {
        this.moneda = moneda;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    public String getIdOperacion() {
        return idOperacion;
    }

    public void setIdOperacion(String idOperacion) {
        this.idOperacion = idOperacion;
    }

    public Long getFacturaId() {
        return facturaId;
    }

    public void setFacturaId(Long facturaId) {
        this.facturaId = facturaId;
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
