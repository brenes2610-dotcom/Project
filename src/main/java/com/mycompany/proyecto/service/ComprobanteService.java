package com.mycompany.proyecto.service;

import com.mycompany.proyecto.domain.DetallePedido;
import com.mycompany.proyecto.domain.Pedido;
import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import org.openpdf.text.Document;
import org.openpdf.text.Element;
import org.openpdf.text.Font;
import org.openpdf.text.FontFactory;
import org.openpdf.text.PageSize;
import org.openpdf.text.Paragraph;
import org.openpdf.text.Phrase;
import org.openpdf.text.pdf.PdfPCell;
import org.openpdf.text.pdf.PdfPTable;
import org.openpdf.text.pdf.PdfWriter;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Service;

/**
 * Funcionalidad investigada: genera el comprobante de un pedido en PDF con la
 * librería OpenPDF, en el idioma que el cliente tiene seleccionado.
 */
@Service
public class ComprobanteService {

    private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final MessageSource messageSource;

    public ComprobanteService(MessageSource messageSource) {
        this.messageSource = messageSource;
    }

    public byte[] generarPdf(Pedido pedido, Locale locale) {
        Font titulo = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18);
        Font negrita = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11);
        Font normal = FontFactory.getFont(FontFactory.HELVETICA, 11);

        ByteArrayOutputStream salida = new ByteArrayOutputStream();
        Document documento = new Document(PageSize.LETTER, 50, 50, 50, 50);
        PdfWriter.getInstance(documento, salida);
        documento.open();

        documento.add(new Paragraph("Off Road Parts 4x4", titulo));
        documento.add(new Paragraph(texto("pdf.titulo", locale) + " #" + pedido.getId(), negrita));

        Paragraph datos = new Paragraph();
        datos.setSpacingBefore(12);
        agregarDato(datos, "pdf.fecha", pedido.getFecha().format(FORMATO_FECHA), negrita, normal, locale);
        agregarDato(datos, "pdf.cliente",
                pedido.getUsuario().getNombre() + " (" + pedido.getUsuario().getCorreo() + ")", negrita, normal, locale);
        agregarDato(datos, "pdf.direccion", pedido.getDireccionEntrega(), negrita, normal, locale);
        agregarDato(datos, "pdf.metodoPago",
                messageSource.getMessage("pago." + pedido.getMetodoPago(), null, pedido.getMetodoPago(), locale),
                negrita, normal, locale);
        agregarDato(datos, "pdf.estado", texto("estado." + pedido.getEstado(), locale), negrita, normal, locale);
        documento.add(datos);

        PdfPTable tabla = new PdfPTable(new float[] {5, 1.5f, 2.5f, 2.5f});
        tabla.setWidthPercentage(100);
        tabla.setSpacingBefore(16);
        for (String clave : new String[] {"tabla.repuesto", "tabla.cantidad", "tabla.precio", "tabla.subtotal"}) {
            PdfPCell encabezado = new PdfPCell(new Phrase(texto(clave, locale), negrita));
            encabezado.setBackgroundColor(new Color(230, 230, 230));
            tabla.addCell(encabezado);
        }
        for (DetallePedido detalle : pedido.getDetalles()) {
            tabla.addCell(new Phrase(detalle.getProducto().getNombre(), normal));
            tabla.addCell(new Phrase(String.valueOf(detalle.getCantidad()), normal));
            tabla.addCell(new Phrase(monto(detalle.getPrecioUnitario()), normal));
            tabla.addCell(new Phrase(monto(detalle.getSubtotal()), normal));
        }
        documento.add(tabla);

        Paragraph total = new Paragraph(texto("pdf.total", locale) + ": " + monto(pedido.getTotal()), titulo);
        total.setAlignment(Element.ALIGN_RIGHT);
        total.setSpacingBefore(12);
        documento.add(total);

        Paragraph gracias = new Paragraph(texto("pdf.gracias", locale), normal);
        gracias.setSpacingBefore(24);
        documento.add(gracias);

        documento.close();
        return salida.toByteArray();
    }

    private void agregarDato(Paragraph destino, String clave, String valor,
                             Font negrita, Font normal, Locale locale) {
        destino.add(new Phrase(texto(clave, locale) + ": ", negrita));
        destino.add(new Phrase(valor + "\n", normal));
    }

    private String texto(String clave, Locale locale) {
        return messageSource.getMessage(clave, null, locale);
    }

    // Las fuentes estándar del PDF no traen el símbolo ₡, por eso se usa el código CRC
    private String monto(BigDecimal valor) {
        return "CRC " + String.format(Locale.US, "%,.2f", valor);
    }
}
