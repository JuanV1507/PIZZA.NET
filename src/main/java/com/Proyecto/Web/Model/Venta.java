package com.Proyecto.Web.Model;

import java.time.LocalDateTime;

import org.springframework.format.annotation.DateTimeFormat;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "ventas")
public class Venta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id_venta;

   @Column(name = "folio_venta")
   private String folioVenta;


    private int id_cliente;

    private int id_usuario;

    // ENUMS
    public enum tipo_servicio {
        COMEDOR,
        ESPERANDO,
        DOMICILIO
    }

    public enum estado {
        ACTIVA,
        CANCELADA
    }

    public enum metodo_pago {
        EFECTIVO,
        TARJETA,
        TRANSFERENCIA
    }

    // CAMPOS EN BD (USAMOS COLUMN NAME PARA EVITAR DUPLICADOS)
    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_servicio")
    private tipo_servicio tipo_servicio;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado")
    private estado estado;

    @Enumerated(EnumType.STRING)
    @Column(name = "metodo_pago", length = 20)
    private metodo_pago metodoPago;

    @Column(name = "id_caja")
    private Long idCaja;

    @Column(name = "fecha", updatable = false)
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime fecha;

    private double total;

    // GETTERS Y SETTERS
    public Long getId_venta() {
        return id_venta;
    }

    public void setId_venta(Long id_venta) {
        this.id_venta = id_venta;
    }

    public String getFolioVenta() {
        return folioVenta;
    }
    public void setFolioVenta(String folioVenta) {
        this.folioVenta = folioVenta;
    }

    public int getId_cliente() {
        return id_cliente;
    }

    public void setId_cliente(int id_cliente) {
        this.id_cliente = id_cliente;
    }

    public int getId_usuario() {
        return id_usuario;
    }

    public void setId_usuario(int id_usuario) {
        this.id_usuario = id_usuario;
    }

    public tipo_servicio getTipo_servicio() {
        return tipo_servicio;
    }

    public void setTipo_servicio(tipo_servicio tipo_servicio) {
        this.tipo_servicio = tipo_servicio;
    }

    public estado getEstado() {
        return estado;
    }

    public void setEstado(estado estado) {
        this.estado = estado;
    }

    public LocalDateTime getFecha() {
        return fecha;
    }

    public void setFecha(LocalDateTime fecha) {
        this.fecha = fecha;
    }

    public double getTotal() {
        return total;
    }

    public void setTotal(double total) {
        this.total = total;
    }

    public metodo_pago getMetodoPago() {
        return metodoPago;
    }

    public void setMetodoPago(metodo_pago metodoPago) {
        this.metodoPago = metodoPago;
    }

    public Long getIdCaja() {
        return idCaja;
    }

    public void setIdCaja(Long idCaja) {
        this.idCaja = idCaja;
    }
}
