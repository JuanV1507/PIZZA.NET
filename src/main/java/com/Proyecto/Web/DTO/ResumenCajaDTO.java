package com.Proyecto.Web.DTO;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class ResumenCajaDTO {

    private Long idCaja;
    private String estado;
    private String responsableApertura;
    private String responsableCierre;
    private LocalDateTime fechaApertura;
    private LocalDateTime fechaCierre;

    private BigDecimal montoInicial = BigDecimal.ZERO;
    private BigDecimal totalVentasEfectivo = BigDecimal.ZERO;
    private BigDecimal totalVentasTarjeta = BigDecimal.ZERO;
    private BigDecimal totalVentasTransferencia = BigDecimal.ZERO;
    private BigDecimal totalVentasGeneral = BigDecimal.ZERO;
    private int cantidadVentas;

    private BigDecimal totalEntradas = BigDecimal.ZERO;
    private BigDecimal totalRetiros = BigDecimal.ZERO;
    private BigDecimal totalGastos = BigDecimal.ZERO;
    private BigDecimal totalRetirosYGastos = BigDecimal.ZERO;
    private BigDecimal totalDevolucionesEfectivo = BigDecimal.ZERO;
    private BigDecimal totalDevolucionesTarjeta = BigDecimal.ZERO;
    private BigDecimal totalDevolucionesTransferencia = BigDecimal.ZERO;

    private BigDecimal efectivoEsperado = BigDecimal.ZERO;
    private BigDecimal efectivoContado;
    private BigDecimal diferencia;

    private String observacionesApertura;
    private String observacionesCierre;

    public Long getIdCaja() { return idCaja; }
    public void setIdCaja(Long idCaja) { this.idCaja = idCaja; }

    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }

    public String getResponsableApertura() { return responsableApertura; }
    public void setResponsableApertura(String responsableApertura) { this.responsableApertura = responsableApertura; }

    public String getResponsableCierre() { return responsableCierre; }
    public void setResponsableCierre(String responsableCierre) { this.responsableCierre = responsableCierre; }

    public LocalDateTime getFechaApertura() { return fechaApertura; }
    public void setFechaApertura(LocalDateTime fechaApertura) { this.fechaApertura = fechaApertura; }

    public LocalDateTime getFechaCierre() { return fechaCierre; }
    public void setFechaCierre(LocalDateTime fechaCierre) { this.fechaCierre = fechaCierre; }

    public BigDecimal getMontoInicial() { return montoInicial; }
    public void setMontoInicial(BigDecimal montoInicial) { this.montoInicial = montoInicial; }

    public BigDecimal getTotalVentasEfectivo() { return totalVentasEfectivo; }
    public void setTotalVentasEfectivo(BigDecimal totalVentasEfectivo) { this.totalVentasEfectivo = totalVentasEfectivo; }

    public BigDecimal getTotalVentasTarjeta() { return totalVentasTarjeta; }
    public void setTotalVentasTarjeta(BigDecimal totalVentasTarjeta) { this.totalVentasTarjeta = totalVentasTarjeta; }

    public BigDecimal getTotalVentasTransferencia() { return totalVentasTransferencia; }
    public void setTotalVentasTransferencia(BigDecimal totalVentasTransferencia) { this.totalVentasTransferencia = totalVentasTransferencia; }

    public BigDecimal getTotalVentasGeneral() { return totalVentasGeneral; }
    public void setTotalVentasGeneral(BigDecimal totalVentasGeneral) { this.totalVentasGeneral = totalVentasGeneral; }

    public int getCantidadVentas() { return cantidadVentas; }
    public void setCantidadVentas(int cantidadVentas) { this.cantidadVentas = cantidadVentas; }

    public BigDecimal getTotalEntradas() { return totalEntradas; }
    public void setTotalEntradas(BigDecimal totalEntradas) { this.totalEntradas = totalEntradas; }

    public BigDecimal getTotalRetiros() { return totalRetiros; }
    public void setTotalRetiros(BigDecimal totalRetiros) { this.totalRetiros = totalRetiros; }

    public BigDecimal getTotalGastos() { return totalGastos; }
    public void setTotalGastos(BigDecimal totalGastos) { this.totalGastos = totalGastos; }

    public BigDecimal getTotalRetirosYGastos() { return totalRetirosYGastos; }
    public void setTotalRetirosYGastos(BigDecimal totalRetirosYGastos) { this.totalRetirosYGastos = totalRetirosYGastos; }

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

    public String getObservacionesApertura() { return observacionesApertura; }
    public void setObservacionesApertura(String observacionesApertura) { this.observacionesApertura = observacionesApertura; }

    public String getObservacionesCierre() { return observacionesCierre; }
    public void setObservacionesCierre(String observacionesCierre) { this.observacionesCierre = observacionesCierre; }

    public String getEstadoCuadre() {
        if (diferencia == null) return "PENDIENTE";
        int cmp = diferencia.compareTo(BigDecimal.ZERO);
        if (cmp == 0) return "CUADRADA";
        return cmp > 0 ? "SOBRANTE" : "FALTANTE";
    }
}
