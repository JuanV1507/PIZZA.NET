package com.Proyecto.Web.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.Proyecto.Web.Model.Caja;
import com.Proyecto.Web.Model.Devolucion;
import com.Proyecto.Web.Model.MovimientoCaja;
import com.Proyecto.Web.Model.Venta;
import com.Proyecto.Web.Repository.DevolucionRepository;
import com.Proyecto.Web.Repository.VentaRepository;

@Service
public class DevolucionService {

    private final DevolucionRepository devolucionRepository;

    @Autowired
    private VentaRepository ventaRepository;

    @Autowired
    private CajaService cajaService;

    public DevolucionService(DevolucionRepository devolucionRepository) {
        this.devolucionRepository = devolucionRepository;
    }

    public List<Devolucion> listarTodas() {
        return devolucionRepository.findAll();
    }

    /**
     * Guarda la devolución simple (compatibilidad con método anterior).
     */
    @Transactional
    public Devolucion guardar(Devolucion devolucion) {
        return devolucionRepository.save(devolucion);
    }

    /**
     * Busca la venta de referencia por folio.
     */
    public Venta buscarVentaPorFolio(String folio) {
        return ventaRepository.findByFolioVenta(folio);
    }

    /**
     * Procesa una devolución completa:
     * 1. Rellena los datos de la devolución desde la venta.
     * 2. Guarda la devolución.
     * 3. Marca la venta original como CANCELADA para excluirla de reportes.
     */
    @Transactional
    public Devolucion procesarDevolucion(Devolucion devolucion, String folioVenta) {
        return procesarDevolucion(devolucion, folioVenta, "total", null);
    }

    /**
     * Procesa una devolución completa integrada con Caja:
     * 1. Identifica el método de pago original de la venta y el monto a devolver (total o parcial).
     * 2. Si el reembolso es en EFECTIVO, exige una caja abierta y registra automáticamente el movimiento DEVOLUCION_EFECTIVO.
     * 3. Si el reembolso es con TARJETA o TRANSFERENCIA, se vincula a la caja abierta (si existe) sin afectar el efectivo físico.
     * 4. Marca la venta original como CANCELADA para excluirla de reportes.
     */
    @Transactional
    public Devolucion procesarDevolucion(Devolucion devolucion, String folioVenta, String tipoDevolucion, BigDecimal montoParcial) {
        // Cargar la venta de referencia
        Venta venta = ventaRepository.findByFolioVenta(folioVenta);
        if (venta == null) {
            throw new IllegalArgumentException("No se encontró ninguna venta con el folio: " + folioVenta);
        }
        if (venta.getEstado() == Venta.estado.CANCELADA) {
            throw new IllegalStateException("La venta " + folioVenta + " ya fue cancelada anteriormente.");
        }

        // Determinar método de pago original (ventas antiguas sin método se consideran EFECTIVO)
        Venta.metodo_pago metodoOriginal = venta.getMetodoPago() != null
                ? venta.getMetodoPago()
                : Venta.metodo_pago.EFECTIVO;

        // Calcular monto devuelto
        BigDecimal totalVenta = BigDecimal.valueOf(venta.getTotal()).setScale(2, RoundingMode.HALF_UP);
        boolean esParcial = "parcial".equalsIgnoreCase(tipoDevolucion);
        BigDecimal montoADevolver;
        if (esParcial) {
            if (montoParcial == null || montoParcial.compareTo(BigDecimal.ZERO) <= 0) {
                throw new IllegalArgumentException("Debes indicar un monto parcial válido mayor a $0.00.");
            }
            if (montoParcial.compareTo(totalVenta) > 0) {
                throw new IllegalArgumentException("El monto parcial no puede superar el total de la venta ($" + totalVenta + ").");
            }
            montoADevolver = montoParcial.setScale(2, RoundingMode.HALF_UP);
        } else {
            montoADevolver = totalVenta;
        }

        // Vincular con caja abierta según método de pago original
        Optional<Caja> optCajaAbierta = cajaService.obtenerCajaAbierta();
        if (metodoOriginal == Venta.metodo_pago.EFECTIVO) {
            if (optCajaAbierta.isEmpty()) {
                throw new IllegalStateException(
                        "Para procesar una devolución en efectivo debe existir una caja abierta.");
            }
            devolucion.setIdCaja(optCajaAbierta.get().getIdCaja());
        } else if (optCajaAbierta.isPresent()) {
            // Para tarjeta o transferencia solo se vincula al corte sin restar efectivo físico
            devolucion.setIdCaja(optCajaAbierta.get().getIdCaja());
        }

        // Completar datos de la devolución
        devolucion.setFolioVentaReferencia(folioVenta);
        devolucion.setTipoServicio(
            venta.getTipo_servicio() != null ? venta.getTipo_servicio().name() : "COMEDOR"
        );
        devolucion.setTipoDevolucion(esParcial ? "PARCIAL" : "TOTAL");
        devolucion.setMontoDevuelto(montoADevolver);
        devolucion.setMetodoPagoOriginal(metodoOriginal.name());

        // Guardar la devolución
        Devolucion saved = devolucionRepository.save(devolucion);

        // Registrar movimiento de caja SOLO cuando la venta original fue en EFECTIVO
        if (metodoOriginal == Venta.metodo_pago.EFECTIVO) {
            String desc = "Devolución " + (esParcial ? "parcial" : "total") + " folio " + folioVenta
                    + " — " + devolucion.getMotivo();
            if (desc.length() > 500) {
                desc = desc.substring(0, 497) + "...";
            }
            cajaService.registrarMovimiento(
                    MovimientoCaja.TipoMovimiento.DEVOLUCION_EFECTIVO,
                    montoADevolver,
                    desc,
                    folioVenta);
        }

        // Marcar la venta original como CANCELADA
        venta.setEstado(Venta.estado.CANCELADA);
        ventaRepository.save(venta);

        return saved;
    }
}
