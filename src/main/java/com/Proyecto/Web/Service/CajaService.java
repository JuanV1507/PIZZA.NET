package com.Proyecto.Web.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.Proyecto.Web.DTO.ResumenCajaDTO;
import com.Proyecto.Web.Model.Caja;
import com.Proyecto.Web.Model.Devolucion;
import com.Proyecto.Web.Model.Empleado;
import com.Proyecto.Web.Model.MovimientoCaja;
import com.Proyecto.Web.Model.Usuario;
import com.Proyecto.Web.Model.Venta;
import com.Proyecto.Web.Repository.CajaRepository;
import com.Proyecto.Web.Repository.DevolucionRepository;
import com.Proyecto.Web.Repository.EmpleadoRepository;
import com.Proyecto.Web.Repository.MovimientoCajaRepository;
import com.Proyecto.Web.Repository.UsuarioRepository;
import com.Proyecto.Web.Repository.VentaRepository;

@Service
public class CajaService {

    public static final String PUNTO_VENTA_PRINCIPAL = "PRINCIPAL";

    private final CajaRepository cajaRepository;
    private final MovimientoCajaRepository movimientoCajaRepository;
    private final VentaRepository ventaRepository;
    private final DevolucionRepository devolucionRepository;
    private final UsuarioRepository usuarioRepository;
    private final EmpleadoRepository empleadoRepository;

    public CajaService(
            CajaRepository cajaRepository,
            MovimientoCajaRepository movimientoCajaRepository,
            VentaRepository ventaRepository,
            DevolucionRepository devolucionRepository,
            UsuarioRepository usuarioRepository,
            EmpleadoRepository empleadoRepository) {
        this.cajaRepository = cajaRepository;
        this.movimientoCajaRepository = movimientoCajaRepository;
        this.ventaRepository = ventaRepository;
        this.devolucionRepository = devolucionRepository;
        this.usuarioRepository = usuarioRepository;
        this.empleadoRepository = empleadoRepository;
    }

    public record UsuarioSesion(Long idUsuario, String nombreResponsable) {}

    /**
     * Obtiene el usuario autenticado actual y su nombre completo (desde Empleados si existe vínculo).
     */
    public UsuarioSesion obtenerUsuarioEnSesion() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() && !"anonymousUser".equals(auth.getPrincipal())) {
            String username = auth.getName();
            Optional<Usuario> optUsuario = usuarioRepository.findByUsername(username);
            if (optUsuario.isPresent()) {
                Usuario u = optUsuario.get();
                String nombre = u.getUsername();
                if (u.getId_empleado() != null) {
                    Optional<Empleado> optEmp = empleadoRepository.findById(u.getId_empleado());
                    if (optEmp.isPresent() && optEmp.get().getNombres() != null && !optEmp.get().getNombres().isBlank()) {
                        nombre = optEmp.get().getNombres().trim();
                    }
                }
                return new UsuarioSesion(u.getId_usuario(), nombre);
            }
            return new UsuarioSesion(0L, username);
        }
        throw new IllegalStateException("No hay un usuario autenticado para realizar esta operación de caja.");
    }

    public Optional<Caja> obtenerCajaAbierta() {
        return cajaRepository.findFirstByPuntoVentaAndEstadoOrderByFechaAperturaDesc(
                PUNTO_VENTA_PRINCIPAL, Caja.EstadoCaja.ABIERTA);
    }

    public Caja obtenerCajaAbiertaObligatoria() {
        return obtenerCajaAbierta()
                .orElseThrow(() -> new IllegalStateException(
                        "No existe una caja abierta. Abre una caja antes de realizar esta operación."));
    }

    public Caja obtenerPorId(Long idCaja) {
        return cajaRepository.findById(idCaja)
                .orElseThrow(() -> new IllegalArgumentException("No se encontró la caja #" + idCaja));
    }

    public List<Caja> listarHistorial() {
        return cajaRepository.findAllByOrderByFechaAperturaDesc();
    }

    public List<MovimientoCaja> listarMovimientos(Long idCaja) {
        return movimientoCajaRepository.findByCajaIdCajaOrderByFechaHoraDesc(idCaja);
    }

    public List<Venta> listarVentasDeCaja(Long idCaja) {
        return ventaRepository.findByIdCaja(idCaja);
    }

    /**
     * Abre una nueva caja para el punto de venta principal.
     */
    @Transactional
    public Caja abrirCaja(BigDecimal montoInicial, String observaciones) {
        if (cajaRepository.existsByPuntoVentaAndEstado(PUNTO_VENTA_PRINCIPAL, Caja.EstadoCaja.ABIERTA)) {
            throw new IllegalStateException(
                    "Ya existe una caja abierta para este punto de venta. Ciérrala antes de abrir una nueva.");
        }
        if (montoInicial == null || montoInicial.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("El monto inicial de efectivo debe ser mayor o igual a $0.00.");
        }

        UsuarioSesion sesion = obtenerUsuarioEnSesion();

        Caja caja = new Caja();
        caja.setPuntoVenta(PUNTO_VENTA_PRINCIPAL);
        caja.setIdUsuarioApertura(sesion.idUsuario());
        caja.setResponsableApertura(sesion.nombreResponsable());
        caja.setFechaApertura(LocalDateTime.now());
        caja.setMontoInicial(escalar(montoInicial));
        caja.setObservacionesApertura(limpiarTexto(observaciones));
        caja.setEstado(Caja.EstadoCaja.ABIERTA);
        caja.setEfectivoEsperado(escalar(montoInicial));

        return cajaRepository.save(caja);
    }

    /**
     * Registra un movimiento de efectivo en la caja actualmente abierta.
     */
    @Transactional
    public MovimientoCaja registrarMovimiento(
            MovimientoCaja.TipoMovimiento tipo,
            BigDecimal importe,
            String descripcion,
            String folioReferencia) {

        Caja caja = obtenerCajaAbiertaObligatoria();

        if (tipo == null) {
            throw new IllegalArgumentException("Debes seleccionar un tipo de movimiento válido.");
        }
        if (importe == null || importe.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("El importe del movimiento debe ser mayor a $0.00.");
        }
        if (descripcion == null || descripcion.trim().isEmpty()) {
            throw new IllegalArgumentException("La descripción o motivo del movimiento es obligatoria.");
        }
        // Evitar duplicar una devolución en efectivo para el mismo folio
        if (tipo == MovimientoCaja.TipoMovimiento.DEVOLUCION_EFECTIVO
                && folioReferencia != null && !folioReferencia.isBlank()
                && movimientoCajaRepository.existsByFolioReferenciaAndTipo(folioReferencia.trim().toUpperCase(), tipo)) {
            throw new IllegalStateException(
                    "Ya existe un movimiento de devolución en efectivo registrado para el folio " + folioReferencia + ".");
        }

        UsuarioSesion sesion = obtenerUsuarioEnSesion();

        MovimientoCaja mov = new MovimientoCaja();
        mov.setCaja(caja);
        mov.setTipo(tipo);
        mov.setImporte(escalar(importe));
        mov.setDescripcion(descripcion.trim());
        mov.setIdUsuario(sesion.idUsuario());
        mov.setResponsable(sesion.nombreResponsable());
        mov.setFechaHora(LocalDateTime.now());
        mov.setFolioReferencia(folioReferencia != null && !folioReferencia.isBlank()
                ? folioReferencia.trim().toUpperCase()
                : null);

        return movimientoCajaRepository.save(mov);
    }

    /**
     * Calcula el resumen financiero de una caja.
     * - Si está ABIERTA, se calcula en vivo desde ventas, devoluciones y movimientos asociados.
     * - Si está CERRADA, devuelve exactamente los valores históricos congelados al momento del cierre.
     */
    public ResumenCajaDTO calcularResumen(Caja caja) {
        ResumenCajaDTO dto = new ResumenCajaDTO();
        dto.setIdCaja(caja.getIdCaja());
        dto.setEstado(caja.getEstado().name());
        dto.setResponsableApertura(caja.getResponsableApertura());
        dto.setResponsableCierre(caja.getResponsableCierre());
        dto.setFechaApertura(caja.getFechaApertura());
        dto.setFechaCierre(caja.getFechaCierre());
        dto.setMontoInicial(escalar(caja.getMontoInicial()));
        dto.setObservacionesApertura(caja.getObservacionesApertura());
        dto.setObservacionesCierre(caja.getObservacionesCierre());

        if (caja.getEstado() == Caja.EstadoCaja.CERRADA) {
            dto.setTotalVentasEfectivo(escalar(caja.getTotalVentasEfectivo()));
            dto.setTotalVentasTarjeta(escalar(caja.getTotalVentasTarjeta()));
            dto.setTotalVentasTransferencia(escalar(caja.getTotalVentasTransferencia()));
            dto.setTotalVentasGeneral(dto.getTotalVentasEfectivo()
                    .add(dto.getTotalVentasTarjeta())
                    .add(dto.getTotalVentasTransferencia()));
            dto.setCantidadVentas(ventaRepository.findByIdCaja(caja.getIdCaja()).size());
            dto.setTotalEntradas(escalar(caja.getTotalEntradas()));
            dto.setTotalRetiros(escalar(caja.getTotalRetiros()));
            dto.setTotalGastos(escalar(caja.getTotalGastos()));
            dto.setTotalRetirosYGastos(dto.getTotalRetiros().add(dto.getTotalGastos()));
            dto.setTotalDevolucionesEfectivo(escalar(caja.getTotalDevolucionesEfectivo()));
            dto.setTotalDevolucionesTarjeta(escalar(caja.getTotalDevolucionesTarjeta()));
            dto.setTotalDevolucionesTransferencia(escalar(caja.getTotalDevolucionesTransferencia()));
            dto.setEfectivoEsperado(escalar(caja.getEfectivoEsperado()));
            dto.setEfectivoContado(caja.getEfectivoContado() != null ? escalar(caja.getEfectivoContado()) : null);
            dto.setDiferencia(caja.getDiferencia() != null ? escalar(caja.getDiferencia()) : null);
            return dto;
        }

        // Caja ABIERTA: cálculo en tiempo real sin duplicar ventas
        List<Venta> ventas = ventaRepository.findByIdCaja(caja.getIdCaja());
        Set<Long> ventasContabilizadas = new HashSet<>();

        BigDecimal ventasEfectivo = BigDecimal.ZERO;
        BigDecimal ventasTarjeta = BigDecimal.ZERO;
        BigDecimal ventasTransferencia = BigDecimal.ZERO;

        for (Venta v : ventas) {
            if (v.getId_venta() != null && !ventasContabilizadas.add(v.getId_venta())) {
                continue; // Previene doble contabilización
            }
            BigDecimal monto = escalar(BigDecimal.valueOf(v.getTotal()));
            Venta.metodo_pago mp = v.getMetodoPago() != null ? v.getMetodoPago() : Venta.metodo_pago.EFECTIVO;
            switch (mp) {
                case EFECTIVO -> ventasEfectivo = ventasEfectivo.add(monto);
                case TARJETA -> ventasTarjeta = ventasTarjeta.add(monto);
                case TRANSFERENCIA -> ventasTransferencia = ventasTransferencia.add(monto);
            }
        }

        // Movimientos de efectivo del turno
        List<MovimientoCaja> movimientos = movimientoCajaRepository.findByCajaIdCajaOrderByFechaHoraDesc(caja.getIdCaja());
        BigDecimal entradas = BigDecimal.ZERO;
        BigDecimal retiros = BigDecimal.ZERO;
        BigDecimal gastos = BigDecimal.ZERO;
        BigDecimal devEfectivo = BigDecimal.ZERO;

        for (MovimientoCaja m : movimientos) {
            BigDecimal imp = escalar(m.getImporte());
            switch (m.getTipo()) {
                case ENTRADA_EFECTIVO -> entradas = entradas.add(imp);
                case RETIRO_EFECTIVO -> retiros = retiros.add(imp);
                case GASTO -> gastos = gastos.add(imp);
                case DEVOLUCION_EFECTIVO -> devEfectivo = devEfectivo.add(imp);
            }
        }

        // Devoluciones con tarjeta y transferencia (NO afectan el efectivo físico)
        List<Devolucion> devoluciones = devolucionRepository.findByIdCaja(caja.getIdCaja());
        BigDecimal devTarjeta = BigDecimal.ZERO;
        BigDecimal devTransferencia = BigDecimal.ZERO;

        for (Devolucion d : devoluciones) {
            if (d.getMontoDevuelto() == null) continue;
            BigDecimal imp = escalar(d.getMontoDevuelto());
            if ("TARJETA".equalsIgnoreCase(d.getMetodoPagoOriginal())) {
                devTarjeta = devTarjeta.add(imp);
            } else if ("TRANSFERENCIA".equalsIgnoreCase(d.getMetodoPagoOriginal())) {
                devTransferencia = devTransferencia.add(imp);
            }
        }

        // Fórmula oficial:
        // Efectivo esperado = Base inicial + Ventas en efectivo + Entradas - Retiros - Gastos - Devoluciones en efectivo
        BigDecimal efectivoEsperado = escalar(caja.getMontoInicial())
                .add(ventasEfectivo)
                .add(entradas)
                .subtract(retiros)
                .subtract(gastos)
                .subtract(devEfectivo);

        dto.setTotalVentasEfectivo(escalar(ventasEfectivo));
        dto.setTotalVentasTarjeta(escalar(ventasTarjeta));
        dto.setTotalVentasTransferencia(escalar(ventasTransferencia));
        dto.setTotalVentasGeneral(escalar(ventasEfectivo.add(ventasTarjeta).add(ventasTransferencia)));
        dto.setCantidadVentas(ventasContabilizadas.size());
        dto.setTotalEntradas(escalar(entradas));
        dto.setTotalRetiros(escalar(retiros));
        dto.setTotalGastos(escalar(gastos));
        dto.setTotalRetirosYGastos(escalar(retiros.add(gastos)));
        dto.setTotalDevolucionesEfectivo(escalar(devEfectivo));
        dto.setTotalDevolucionesTarjeta(escalar(devTarjeta));
        dto.setTotalDevolucionesTransferencia(escalar(devTransferencia));
        dto.setEfectivoEsperado(escalar(efectivoEsperado));

        return dto;
    }

    /**
     * Cierra la caja actualmente abierta congelando todos sus totales históricos.
     */
    @Transactional
    public Caja cerrarCaja(BigDecimal efectivoContado, String observacionesCierre) {
        Caja caja = obtenerCajaAbiertaObligatoria();

        if (caja.getEstado() == Caja.EstadoCaja.CERRADA) {
            throw new IllegalStateException("Esta caja ya se encuentra cerrada y no puede cerrarse dos veces.");
        }
        if (efectivoContado == null || efectivoContado.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("El efectivo contado físicamente debe ser mayor o igual a $0.00.");
        }

        ResumenCajaDTO resumen = calcularResumen(caja);
        UsuarioSesion sesion = obtenerUsuarioEnSesion();

        BigDecimal contado = escalar(efectivoContado);
        BigDecimal esperado = escalar(resumen.getEfectivoEsperado());
        BigDecimal diferencia = escalar(contado.subtract(esperado));

        caja.setIdUsuarioCierre(sesion.idUsuario());
        caja.setResponsableCierre(sesion.nombreResponsable());
        caja.setFechaCierre(LocalDateTime.now());
        caja.setTotalVentasEfectivo(resumen.getTotalVentasEfectivo());
        caja.setTotalVentasTarjeta(resumen.getTotalVentasTarjeta());
        caja.setTotalVentasTransferencia(resumen.getTotalVentasTransferencia());
        caja.setTotalEntradas(resumen.getTotalEntradas());
        caja.setTotalRetiros(resumen.getTotalRetiros());
        caja.setTotalGastos(resumen.getTotalGastos());
        caja.setTotalDevolucionesEfectivo(resumen.getTotalDevolucionesEfectivo());
        caja.setTotalDevolucionesTarjeta(resumen.getTotalDevolucionesTarjeta());
        caja.setTotalDevolucionesTransferencia(resumen.getTotalDevolucionesTransferencia());
        caja.setEfectivoEsperado(esperado);
        caja.setEfectivoContado(contado);
        caja.setDiferencia(diferencia);
        caja.setObservacionesCierre(limpiarTexto(observacionesCierre));
        caja.setEstado(Caja.EstadoCaja.CERRADA);

        return cajaRepository.save(caja);
    }

    private BigDecimal escalar(BigDecimal valor) {
        return (valor == null ? BigDecimal.ZERO : valor).setScale(2, RoundingMode.HALF_UP);
    }

    private String limpiarTexto(String texto) {
        if (texto == null) return null;
        String t = texto.trim();
        return t.isEmpty() ? null : t;
    }
}
