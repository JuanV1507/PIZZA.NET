package com.Proyecto.Web.Controller;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.Proyecto.Web.DTO.ResumenCajaDTO;
import com.Proyecto.Web.Model.Caja;
import com.Proyecto.Web.Model.MovimientoCaja;
import com.Proyecto.Web.Model.Venta;
import com.Proyecto.Web.Service.CajaService;

@Controller
@RequestMapping("/cajas")
public class CajaController {

    private final CajaService cajaService;

    public CajaController(CajaService cajaService) {
        this.cajaService = cajaService;
    }

    @GetMapping
    public String panel(Model model) {
        Optional<Caja> optAbierta = cajaService.obtenerCajaAbierta();
        model.addAttribute("cajaAbierta", optAbierta.orElse(null));

        if (optAbierta.isPresent()) {
            Caja caja = optAbierta.get();
            model.addAttribute("resumen", cajaService.calcularResumen(caja));
            model.addAttribute("movimientos", cajaService.listarMovimientos(caja.getIdCaja()));
            model.addAttribute("ventasTurno", cajaService.listarVentasDeCaja(caja.getIdCaja()));
        } else {
            model.addAttribute("resumen", null);
            model.addAttribute("movimientos", List.of());
            model.addAttribute("ventasTurno", List.of());
        }

        List<Caja> historial = cajaService.listarHistorial();
        List<ResumenCajaDTO> historialResumen = historial.stream()
                .map(cajaService::calcularResumen)
                .toList();
        model.addAttribute("historial", historialResumen);
        model.addAttribute("tiposMovimiento", MovimientoCaja.TipoMovimiento.values());

        try {
            model.addAttribute("responsableSesion", cajaService.obtenerUsuarioEnSesion().nombreResponsable());
        } catch (Exception e) {
            model.addAttribute("responsableSesion", "Usuario");
        }

        return "cajas";
    }

    @GetMapping("/{id}")
    public String detalle(@PathVariable Long id, Model model, RedirectAttributes redirectAttrs) {
        try {
            Caja caja = cajaService.obtenerPorId(id);
            model.addAttribute("caja", caja);
            model.addAttribute("resumen", cajaService.calcularResumen(caja));
            model.addAttribute("movimientos", cajaService.listarMovimientos(caja.getIdCaja()));
            List<Venta> ventas = cajaService.listarVentasDeCaja(caja.getIdCaja());
            model.addAttribute("ventasTurno", ventas);
            return "caja-detalle";
        } catch (Exception e) {
            redirectAttrs.addFlashAttribute("mensaje", e.getMessage());
            redirectAttrs.addFlashAttribute("tipoMensaje", "error");
            return "redirect:/cajas";
        }
    }

    @PostMapping("/abrir")
    public String abrir(
            @RequestParam("montoInicial") BigDecimal montoInicial,
            @RequestParam(value = "observaciones", required = false) String observaciones,
            @RequestParam(value = "returnTo", required = false) String returnTo,
            RedirectAttributes redirectAttrs) {
        try {
            Caja caja = cajaService.abrirCaja(montoInicial, observaciones);
            redirectAttrs.addFlashAttribute("mensaje",
                    "Caja #" + caja.getIdCaja() + " abierta correctamente con base inicial de $" + caja.getMontoInicial() + ".");
            redirectAttrs.addFlashAttribute("tipoMensaje", "success");
        } catch (Exception e) {
            redirectAttrs.addFlashAttribute("mensaje", e.getMessage());
            redirectAttrs.addFlashAttribute("tipoMensaje", "error");
        }

        if ("/ventas".equals(returnTo)) {
            return "redirect:/ventas";
        }
        return "redirect:/cajas";
    }

    @PostMapping("/movimientos")
    public String registrarMovimiento(
            @RequestParam("tipo") MovimientoCaja.TipoMovimiento tipo,
            @RequestParam("importe") BigDecimal importe,
            @RequestParam("descripcion") String descripcion,
            @RequestParam(value = "folioReferencia", required = false) String folioReferencia,
            RedirectAttributes redirectAttrs) {
        try {
            MovimientoCaja mov = cajaService.registrarMovimiento(tipo, importe, descripcion, folioReferencia);
            redirectAttrs.addFlashAttribute("mensaje",
                    "Movimiento '" + mov.getTipo().getEtiqueta() + "' por $" + mov.getImporte() + " registrado correctamente.");
            redirectAttrs.addFlashAttribute("tipoMensaje", "success");
        } catch (Exception e) {
            redirectAttrs.addFlashAttribute("mensaje", e.getMessage());
            redirectAttrs.addFlashAttribute("tipoMensaje", "error");
        }
        return "redirect:/cajas";
    }

    @PostMapping("/cerrar")
    public String cerrar(
            @RequestParam("efectivoContado") BigDecimal efectivoContado,
            @RequestParam(value = "observacionesCierre", required = false) String observacionesCierre,
            RedirectAttributes redirectAttrs) {
        try {
            Caja cerrada = cajaService.cerrarCaja(efectivoContado, observacionesCierre);
            BigDecimal diff = cerrada.getDiferencia();
            String cuadre = diff.compareTo(BigDecimal.ZERO) == 0
                    ? "Caja cuadrada ($0.00)."
                    : (diff.compareTo(BigDecimal.ZERO) > 0
                        ? "Sobrante de efectivo: +$" + diff + "."
                        : "Faltante de efectivo: -$" + diff.abs() + ".");
            redirectAttrs.addFlashAttribute("mensaje",
                    "Caja #" + cerrada.getIdCaja() + " cerrada correctamente. " + cuadre);
            redirectAttrs.addFlashAttribute("tipoMensaje", "success");
            return "redirect:/cajas/" + cerrada.getIdCaja();
        } catch (Exception e) {
            redirectAttrs.addFlashAttribute("mensaje", e.getMessage());
            redirectAttrs.addFlashAttribute("tipoMensaje", "error");
            return "redirect:/cajas";
        }
    }

    @GetMapping("/estado")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> estadoActual() {
        Map<String, Object> response = new HashMap<>();
        Optional<Caja> opt = cajaService.obtenerCajaAbierta();
        response.put("abierta", opt.isPresent());
        if (opt.isPresent()) {
            ResumenCajaDTO resumen = cajaService.calcularResumen(opt.get());
            response.put("idCaja", resumen.getIdCaja());
            response.put("responsable", resumen.getResponsableApertura());
            response.put("montoInicial", resumen.getMontoInicial());
            response.put("efectivoEsperado", resumen.getEfectivoEsperado());
        }
        return ResponseEntity.ok(response);
    }
}
