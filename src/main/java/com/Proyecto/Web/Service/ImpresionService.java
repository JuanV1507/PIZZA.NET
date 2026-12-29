package com.Proyecto.Web.Service;

import com.Proyecto.Web.DTO.DetalleVentaRequestDTO;
import com.Proyecto.Web.DTO.VentaRequestDTO;
import com.Proyecto.Web.Model.Venta;
import org.springframework.stereotype.Service;

import javax.print.Doc;
import javax.print.DocFlavor;
import javax.print.DocPrintJob;
import javax.print.PrintService;
import javax.print.PrintServiceLookup;
import javax.print.SimpleDoc;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

@Service
public class ImpresionService {

    private static final int ANCHO_PAPEL = 32;
    private static final String SEP_FINO = "--------------------------------\n";
    private static final String SEP_DOBLE = "================================\n";

    // Comandos ESC/POS estándar
    private static final byte[] INIT = {0x1B, 0x40};
    private static final byte[] ALINEAR_IZQUIERDA = {0x1B, 0x61, 0x00};
    private static final byte[] ALINEAR_CENTRO = {0x1B, 0x61, 0x01};
    private static final byte[] NEGRITA_ON = {0x1B, 0x45, 0x01};
    private static final byte[] NEGRITA_OFF = {0x1B, 0x45, 0x00};

    private static final byte[] TEXTO_NORMAL = {0x1D, 0x21, 0x00};
    private static final byte[] TEXTO_DOBLE_ALTO = {0x1D, 0x21, 0x01};

    private static final byte[] CORTAR_PAPEL = {0x1D, 0x56, 0x41, 0x00};

    public void imprimirTicket(Venta venta, VentaRequestDTO request) {
        try {
            PrintService defaultPrintService = PrintServiceLookup.lookupDefaultPrintService();
            if (defaultPrintService == null) {
                System.out.println("No se encontró impresora predeterminada en el servidor.");
                return;
            }

            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            baos.write(INIT);

            // =========================================================
            // 1. ENCABEZADO DEL ESTABLECIMIENTO (limpio y compacto)
            // =========================================================
            baos.write(ALINEAR_CENTRO);
            baos.write(NEGRITA_ON);
            baos.write(TEXTO_DOBLE_ALTO);
            escribir(baos, "PIZZERIA UNICORNIO\n");
            baos.write(TEXTO_NORMAL);
            baos.write(NEGRITA_OFF);

            escribir(baos, "C.19 x 20 y 22, Col. Centro\n");
            escribir(baos, "Acanceh, Yucatan\n");
            escribir(baos, "Tel: 988-912-6258\n");
            escribir(baos, SEP_FINO);

            // =========================================================
            // 2. DATOS DE LA VENTA (fecha/hora UNA sola vez)
            // =========================================================
            baos.write(ALINEAR_IZQUIERDA);

            SimpleDateFormat sdfFecha = new SimpleDateFormat("dd/MM/yyyy hh:mm a", new Locale("es", "MX"));
            String folioStr = venta.getFolioVenta() != null ? venta.getFolioVenta() : "S/F";
            String tipoStr = request.getTipoOrden() != null ? request.getTipoOrden().toUpperCase() : "COMEDOR";

            escribir(baos, lineaEtiqueta("Folio", folioStr) + "\n");
            escribir(baos, lineaEtiqueta("Fecha", sdfFecha.format(new Date())) + "\n");
            if (venta.getIdCaja() != null) {
                escribir(baos, lineaEtiqueta("Caja", "#" + venta.getIdCaja()) + "\n");
            }
            escribir(baos, lineaEtiqueta("Servicio", tipoStr) + "\n");

            if ("comedor".equalsIgnoreCase(request.getTipoOrden())
                    && request.getMesa() != null && !request.getMesa().isBlank()) {
                escribir(baos, lineaEtiqueta("Mesa", request.getMesa().trim()) + "\n");
            }
            if (request.getNombre() != null && !request.getNombre().isBlank()) {
                escribirConAjuste(baos, "Cliente: ", request.getNombre().trim());
            }
            if ("domicilio".equalsIgnoreCase(request.getTipoOrden())) {
                if (request.getTelefono() != null && !request.getTelefono().isBlank()) {
                    escribir(baos, lineaEtiqueta("Tel", request.getTelefono().trim()) + "\n");
                }
                if (request.getDireccion() != null && !request.getDireccion().isBlank()) {
                    escribirConAjuste(baos, "Dir: ", request.getDireccion().trim());
                }
            }
            if (request.getNota() != null && !request.getNota().isBlank()) {
                escribirConAjuste(baos, "Nota: ", request.getNota().trim());
            }

            // =========================================================
            // 3. PRODUCTOS (Cantidad, Descripción, P. Unitario e Importe)
            // =========================================================
            escribir(baos, SEP_FINO);
            baos.write(NEGRITA_ON);
            escribir(baos, "DESCRIPCION\n");
            escribir(baos, lineaDosColumnas("  CANT x P.UNIT", "IMPORTE") + "\n");
            baos.write(NEGRITA_OFF);
            escribir(baos, SEP_FINO);

            if (request.getCarrito() != null) {
                for (DetalleVentaRequestDTO item : request.getCarrito()) {
                    double precioUnit = item.getPrecio();
                    double importe = item.getCantidad() * precioUnit;
                    String nombre = item.getNombre() != null ? item.getNombre().trim() : "Producto";
                    escribirEnvuelto(baos, nombre, 0);
                    String detalle = String.format(Locale.US, "  %d x $%.2f", item.getCantidad(), precioUnit);
                    String importeStr = String.format(Locale.US, "$%.2f", importe);
                    escribir(baos, lineaDosColumnas(detalle, importeStr) + "\n");
                }
            }

            // =========================================================
            // 4. TOTAL DESTACADO Y MÉTODO DE PAGO
            // =========================================================
            escribir(baos, SEP_DOBLE);
            baos.write(NEGRITA_ON);
            baos.write(TEXTO_DOBLE_ALTO);
            escribir(baos, lineaDosColumnas("TOTAL:", String.format(Locale.US, "$%.2f", request.getTotal())) + "\n");
            baos.write(TEXTO_NORMAL);
            baos.write(NEGRITA_OFF);
            escribir(baos, SEP_DOBLE);

            String metodo = venta.getMetodoPago() != null ? venta.getMetodoPago().name() : "EFECTIVO";
            escribir(baos, lineaDosColumnas("Metodo de pago:", metodo) + "\n");

            if ("EFECTIVO".equalsIgnoreCase(metodo)) {
                double pago = request.getPago();
                double cambio = Math.max(0, pago - request.getTotal());
                escribir(baos, lineaDosColumnas("Recibido:", String.format(Locale.US, "$%.2f", pago)) + "\n");
                baos.write(NEGRITA_ON);
                escribir(baos, lineaDosColumnas("Cambio:", String.format(Locale.US, "$%.2f", cambio)) + "\n");
                baos.write(NEGRITA_OFF);
            }

            // =========================================================
            // 5. DESPEDIDA (sin repetir fecha ni hora)
            // =========================================================
            escribir(baos, SEP_FINO);
            baos.write(ALINEAR_CENTRO);
            escribir(baos, "Gracias por su preferencia\n");
            escribir(baos, "\n\n\n\n");
            baos.write(CORTAR_PAPEL);

            // EJECUTAR IMPRESION
            byte[] bytes = baos.toByteArray();
            DocFlavor flavor = DocFlavor.BYTE_ARRAY.AUTOSENSE;
            Doc doc = new SimpleDoc(bytes, flavor, null);

            DocPrintJob job = defaultPrintService.createPrintJob();
            job.print(doc, null);

            System.out.println("Ticket ESC/POS impreso correctamente en: " + defaultPrintService.getName());

        } catch (Exception e) {
            System.err.println("Error al intentar imprimir ticket ESC/POS: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void escribir(ByteArrayOutputStream baos, String texto) throws IOException {
        baos.write(texto.getBytes("Cp850"));
    }

    private String lineaEtiqueta(String etiqueta, String valor) {
        String prefix = String.format("%-9s: ", etiqueta);
        return prefix + valor;
    }

    private String lineaDosColumnas(String izquierda, String derecha) {
        int espacios = ANCHO_PAPEL - izquierda.length() - derecha.length();
        if (espacios < 1) espacios = 1;
        return izquierda + " ".repeat(espacios) + derecha;
    }

    private void escribirConAjuste(ByteArrayOutputStream baos, String prefijo, String valor) throws IOException {
        String completo = prefijo + valor;
        escribirEnvuelto(baos, completo, prefijo.length());
    }

    private void escribirEnvuelto(ByteArrayOutputStream baos, String texto, int sangriaContinuacion) throws IOException {
        String restante = texto;
        boolean primera = true;
        while (!restante.isEmpty()) {
            int indent = primera ? 0 : Math.min(sangriaContinuacion, 10);
            int maxLen = ANCHO_PAPEL - indent;
            if (restante.length() <= maxLen) {
                escribir(baos, " ".repeat(indent) + restante + "\n");
                break;
            }
            int corte = restante.lastIndexOf(' ', maxLen);
            if (corte <= 0) corte = maxLen;
            escribir(baos, " ".repeat(indent) + restante.substring(0, corte).trim() + "\n");
            restante = restante.substring(corte).trim();
            primera = false;
        }
    }
}
