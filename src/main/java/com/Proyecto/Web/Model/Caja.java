package com.Proyecto.Web.Model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

@Entity
@Table(name = "cajas")
public class Caja {

    public enum EstadoCaja {
        ABIERTA,
        CERRADA
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_caja")
    private Long idCaja;

    @Column(name = "punto_venta", nullable = false, length = 60)
    private String puntoVenta = "PRINCIPAL";

    @Column(name = "id_usuario_apertura", nullable = false)
    private Long idUsuarioApertura;

    @Column(name = "responsable_apertura", nullable = false, length = 120)
    private String responsableApertura;

    @Column(name = "id_usuario_cierre")
    private Long idUsuarioCierre;

    @Column(name = "responsable_cierre", length = 120)
    private String responsableCierre;

    @Column(name = "fecha_apertura", nullable = false, updatable = false)
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime fechaApertura;

    @Column(name = "fecha_cierre")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime fechaCierre;

    @Column(name = "monto_inicial", nullable = false, precision = 12, scale = 2)
    private BigDecimal montoInicial = BigDecimal.ZERO;

    @Column(name = "observaciones_apertura", length = 500)
    private String observacionesApertura;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado", nullable = false, length = 20)
    private EstadoCaja estado = EstadoCaja.ABIERTA;

    // Totales congelados al cerrar la caja (inmutables después del cierre)
    @Column(name = "total_ventas_efectivo", precision = 12, scale = 2)
    private BigDecimal totalVentasEfectivo = BigDecimal.ZERO;

    @Column(name = "total_ventas_tarjeta", precision = 12, scale = 2)
    private BigDecimal totalVentasTarjeta = BigDecimal.ZERO;

    @Column(name = "total_ventas_transferencia", precision = 12, scale = 2)
    private BigDecimal totalVentasTransferencia = BigDecimal.ZERO;

    @Column(name = "total_entradas", precision = 12, scale = 2)
    private BigDecimal totalEntradas = BigDecimal.ZERO;

    @Column(name = "total_retiros", precision = 12, scale = 2)
    private BigDecimal totalRetiros = BigDecimal.ZERO;

    @Column(name = "total_gastos", precision = 12, scale = 2)
    private BigDecimal totalGastos = BigDecimal.ZERO;

    @Column(name = "total_devoluciones_efectivo", precision = 12, scale = 2)
    private BigDecimal totalDevolucionesEfectivo = BigDecimal.ZERO;

    @Column(name = "total_devoluciones_tarjeta", precision = 12, scale = 2)
    private BigDecimal totalDevolucionesTarjeta = BigDecimal.ZERO;

    @Column(name = "total_devoluciones_transferencia", precision = 12, scale = 2)
    private BigDecimal totalDevolucionesTransferencia = BigDecimal.ZERO;

    @Column(name = "efectivo_esperado", precision = 12, scale = 2)
    private BigDecimal efectivoEsperado = BigDecimal.ZERO;

    @Column(name = "efectivo_contado", precision = 12, scale = 2)
    private BigDecimal efectivoContado;

    @Column(name = "diferencia", precision = 12, scale = 2)
    private BigDecimal diferencia;

    @Column(name = "observaciones_cierre", length = 500)
    private String observacionesCierre;

    @OneToMany(mappedBy = "caja", cascade = CascadeType.ALL)
    @OrderBy("fechaHora DESC")
    private List<MovimientoCaja> movimientos = new ArrayList<>();

    @PrePersist
    protected void onCreate() {
        if (this.fechaApertura == null) {
            this.fechaApertura = LocalDateTime.now();
        }
        if (this.estado == null) {
            this.estado = EstadoCaja.ABIERTA;
        }
        if (this.puntoVenta == null || this.puntoVenta.trim().isEmpty()) {
            this.puntoVenta = "PRINCIPAL";
        }
        if (this.montoInicial == null) {
            this.montoInicial = BigDecimal.ZERO;
        }
    }

    // Getters y Setters
    public Long getIdCaja() { return idCaja; }
    public void setIdCaja(Long idCaja) { this.idCaja = idCaja; }

    public String getPuntoVenta() { return puntoVenta; }
    public void setPuntoVenta(String puntoVenta) { this.puntoVenta = puntoVenta; }

    public Long getIdUsuarioApertura() { return idUsuarioApertura; }
    public void setIdUsuarioApertura(Long idUsuarioApertura) { this.idUsuarioApertura = idUsuarioApertura; }

    public String getResponsableApertura() { return responsableApertura; }
    public void setResponsableApertura(String responsableApertura) { this.responsableApertura = responsableApertura; }

    public Long getIdUsuarioCierre() { return idUsuarioCierre; }
    public void setIdUsuarioCierre(Long idUsuarioCierre) { this.idUsuarioCierre = idUsuarioCierre; }

    public String getResponsableCierre() { return responsableCierre; }
    public void setResponsableCierre(String responsableCierre) { this.responsableCierre = responsableCierre; }

    public LocalDateTime getFechaApertura() { return fechaApertura; }
    public void setFechaApertura(LocalDateTime fechaApertura) { this.fechaApertura = fechaApertura; }

    public LocalDateTime getFechaCierre() { return fechaCierre; }
    public void setFechaCierre(LocalDateTime fechaCierre) { this.fechaCierre = fechaCierre; }

    public BigDecimal getMontoInicial() { return montoInicial; }
    public void setMontoInicial(BigDecimal montoInicial) { this.montoInicial = montoInicial; }

    public String getObservacionesApertura() { return observacionesApertura; }
    public void setObservacionesApertura(String observacionesApertura) { this.observacionesApertura = observacionesApertura; }

    public EstadoCaja getEstado() { return estado; }
    public void setEstado(EstadoCaja estado) { this.estado = estado; }

    public BigDecimal getTotalVentasEfectivo() { return totalVentasEfectivo; }
    public void setTotalVentasEfectivo(BigDecimal totalVentasEfectivo) { this.totalVentasEfectivo = totalVentasEfectivo; }

    public BigDecimal getTotalVentasTarjeta() { return totalVentasTarjeta; }
    public void setTotalVentasTarjeta(BigDecimal totalVentasTarjeta) { this.totalVentasTarjeta = totalVentasTarjeta; }

    public BigDecimal getTotalVentasTransferencia() { return totalVentasTransferencia; }
    public void setTotalVentasTransferencia(BigDecimal totalVentasTransferencia) { this.totalVentasTransferencia = totalVentasTransferencia; }

    public BigDecimal getTotalEntradas() { return totalEntradas; }
    public void setTotalEntradas(BigDecimal totalEntradas) { this.totalEntradas = totalEntradas; }

    public BigDecimal getTotalRetiros() { return totalRetiros; }
    public void setTotalRetiros(BigDecimal totalRetiros) { this.totalRetiros = totalRetiros; }

    public BigDecimal getTotalGastos() { return totalGastos; }
    public void setTotalGastos(BigDecimal totalGastos) { this.totalGastos = totalGastos; }

    public BigDecimal getTotalDevolucionesEfectivo() { return totalDevolucionesEfectivo; }
    public void setTotalDevolucionesEfectivo(BigDecimal totalDevolucionesEfectivo) { this.totalDevolucionesEfectivo = totalDevolucionesEfectivo; }

    public BigDecimal getTotalDevolucionesTarjeta() { return totalDevolucionesTarjeta; }
    public void setTotalDevolucionesTarjeta(BigDecimal totalDevolucionesTarjeta) { this.totalDevolucionesTarjeta = totalDevolucionesTarjeta; }

    public BigDecimal getTotalDevolucionesTransferencia() { return totalDevolucionesTransferencia; }
    public void setTotalDevolucionesTransferencia(BigDecimal totalDevolucionesTransferencia) { this.totalDevolucionesTransferencia = totalDevolucionesTransferencia; }

    public BigDecimal getEfectivoEsperado() { return efectivoEsperado; }
    public void setEfectivoEsperado(BigDecimal efectivoEsperado) { this.efectivoEsperado = efectivoEsperado; }

    public BigDecimal getEfectivoContado() { return efectivoContado; }
    public void setEfectivoContado(BigDecimal efectivoContado) { this.efectivoContado = efectivoContado; }

    public BigDecimal getDiferencia() { return diferencia; }
    public void setDiferencia(BigDecimal diferencia) { this.diferencia = diferencia; }

    public String getObservacionesCierre() { return observacionesCierre; }
    public void setObservacionesCierre(String observacionesCierre) { this.observacionesCierre = observacionesCierre; }

    public List<MovimientoCaja> getMovimientos() { return movimientos; }
    public void setMovimientos(List<MovimientoCaja> movimientos) { this.movimientos = movimientos; }
}
