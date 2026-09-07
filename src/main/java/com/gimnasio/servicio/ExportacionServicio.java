package com.gimnasio.servicio;

import com.gimnasio.modelo.Fechas;
import com.gimnasio.modelo.Moneda;
import com.gimnasio.modelo.SocioConEstado;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.awt.Color;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Genera los archivos que se descargan desde la app: el listado de socios
 * en Excel, y el reporte mensual en PDF.
 */
public class ExportacionServicio {

    public void exportarSociosExcel(List<SocioConEstado> socios, File destino) throws IOException {
        try (Workbook libro = new XSSFWorkbook()) {
            Sheet hoja = libro.createSheet("Clientes");

            CellStyle estiloEncabezado = libro.createCellStyle();
            Font fuenteEncabezado = libro.createFont();
            fuenteEncabezado.setBold(true);
            estiloEncabezado.setFont(fuenteEncabezado);

            String[] columnas = {
                    "Nombre", "Apellido", "C.I", "Teléfono", "Email",
                    "Plan", "Último pago", "Vence", "Estado"
            };
            Row filaEncabezado = hoja.createRow(0);
            for (int i = 0; i < columnas.length; i++) {
                Cell celda = filaEncabezado.createCell(i);
                celda.setCellValue(columnas[i]);
                celda.setCellStyle(estiloEncabezado);
            }

            int numFila = 1;
            for (SocioConEstado sce : socios) {
                Row fila = hoja.createRow(numFila++);
                fila.createCell(0).setCellValue(sce.getSocio().getNombre());
                fila.createCell(1).setCellValue(sce.getSocio().getApellido());
                fila.createCell(2).setCellValue(vacioSiNulo(sce.getSocio().getDni()));
                fila.createCell(3).setCellValue(vacioSiNulo(sce.getSocio().getTelefono()));
                fila.createCell(4).setCellValue(vacioSiNulo(sce.getSocio().getEmail()));
                fila.createCell(5).setCellValue(sce.getPlan() != null ? sce.getPlan().getNombre() : "");
                fila.createCell(6).setCellValue(sce.getUltimoMonto() != null ? Moneda.formatear(sce.getUltimoMonto()) : "");
                fila.createCell(7).setCellValue(sce.getProximoVencimiento() != null ? Fechas.formatear(sce.getProximoVencimiento()) : "");
                fila.createCell(8).setCellValue(sce.getEstado().getEtiqueta());
            }

            for (int i = 0; i < columnas.length; i++) {
                hoja.autoSizeColumn(i);
            }

            try (FileOutputStream salida = new FileOutputStream(destino)) {
                libro.write(salida);
            }
        }
    }

    private static final Color NEGRO = new Color(0x1C, 0x1C, 0x1C);
    private static final Color GRIS_TEXTO = new Color(0x33, 0x33, 0x33);
    private static final Color GRIS_SUAVE = new Color(0x66, 0x66, 0x66);
    private static final Color LINEA_GRIS = new Color(0xDD, 0xDD, 0xDD);
    private static final Color VERDE_SUBIDA = new Color(0x1A, 0x7A, 0x3A);
    private static final Color ROJO_BAJADA = new Color(0xB3, 0x44, 0x1C);

    /**
     * 07/09/2026: rediseño del "Reporte mensual" (antes era un título +
     * cuatro líneas sueltas, sin ninguna estructura). Ahora es un
     * encabezado con el período, dos tablas (ingresos y clientes) y un
     * pie de página con la fecha/hora exacta de generación. Bocetado
     * antes de tocar código en reporte-mensual-boceto.html (Propuesta A).
     */
    public void exportarReportePdf(YearMonth periodo, BigDecimal ingresosMesActual, BigDecimal ingresosMesAnterior,
                                    long sociosActivos, long sociosInactivos, File destino) throws IOException {
        try (PDDocument documento = new PDDocument()) {
            PDPage pagina = new PDPage(PDRectangle.A4);
            documento.addPage(pagina);

            PDType1Font fuenteTitulo = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
            PDType1Font fuenteTexto = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
            PDType1Font fuenteNegrita = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);

            float margen = 50;
            float anchoUtil = pagina.getMediaBox().getWidth() - (margen * 2);

            try (PDPageContentStream c = new PDPageContentStream(documento, pagina)) {
                float y = pagina.getMediaBox().getHeight() - margen;

                // Encabezado: nombre del sistema a la izquierda, período a la derecha.
                texto(c, fuenteTitulo, 15, NEGRO, margen, y, "Gimnasio");
                textoDerecha(c, fuenteTexto, 10, GRIS_SUAVE, margen + anchoUtil, y + 3,
                        "Reporte mensual");
                textoDerecha(c, fuenteNegrita, 12, NEGRO, margen + anchoUtil, y - 11,
                        Fechas.formatearMes(periodo));

                y -= 16;
                dibujarLinea(c, margen, y, margen + anchoUtil, y, NEGRO, 1.6f);

                // Tabla de ingresos.
                y -= 34;
                texto(c, fuenteNegrita, 12, NEGRO, margen, y, "Ingresos");
                y -= 10;

                String variacion = calcularVariacion(ingresosMesActual, ingresosMesAnterior);
                Color colorVariacion = variacion.startsWith("-") ? ROJO_BAJADA : VERDE_SUBIDA;

                float[] anchosIngresos = {anchoUtil * 0.45f, anchoUtil * 0.35f, anchoUtil * 0.20f};
                y = dibujarFilaTabla(c, margen, y, anchosIngresos, fuenteNegrita, 9.5f, NEGRO, true,
                        colores(Color.WHITE, Color.WHITE, Color.WHITE), "Período", "Monto", "Variación");
                y = dibujarFilaTabla(c, margen, y, anchosIngresos, fuenteNegrita, 10.5f, null, false,
                        colores(NEGRO, NEGRO, colorVariacion), "Mes actual", Moneda.formatear(ingresosMesActual), variacion);
                dibujarLinea(c, margen, y, margen + anchoUtil, y, LINEA_GRIS, 0.6f);
                y = dibujarFilaTabla(c, margen, y, anchosIngresos, fuenteTexto, 10.5f, null, false,
                        colores(GRIS_TEXTO, GRIS_TEXTO, GRIS_TEXTO), "Mes anterior", Moneda.formatear(ingresosMesAnterior), "—");
                dibujarLinea(c, margen, y, margen + anchoUtil, y, LINEA_GRIS, 0.6f);

                // Tabla de clientes.
                y -= 26;
                texto(c, fuenteNegrita, 12, NEGRO, margen, y, "Clientes");
                y -= 10;

                float[] anchosClientes = {anchoUtil * 0.7f, anchoUtil * 0.3f};
                y = dibujarFilaTabla(c, margen, y, anchosClientes, fuenteNegrita, 9.5f, NEGRO, true,
                        colores(Color.WHITE, Color.WHITE), "Estado", "Cantidad");
                y = dibujarFilaTabla(c, margen, y, anchosClientes, fuenteNegrita, 10.5f, null, false,
                        colores(NEGRO, NEGRO), "Activos", String.valueOf(sociosActivos));
                dibujarLinea(c, margen, y, margen + anchoUtil, y, LINEA_GRIS, 0.6f);
                y = dibujarFilaTabla(c, margen, y, anchosClientes, fuenteTexto, 10.5f, null, false,
                        colores(GRIS_TEXTO, GRIS_TEXTO), "Inactivos", String.valueOf(sociosInactivos));
                dibujarLinea(c, margen, y, margen + anchoUtil, y, LINEA_GRIS, 0.6f);

                // Pie de página.
                float yPie = margen + 6;
                dibujarLinea(c, margen, yPie + 20, margen + anchoUtil, yPie + 20, LINEA_GRIS, 0.6f);
                texto(c, fuenteTexto, 8.5f, GRIS_SUAVE, margen, yPie, "Gimnasio");
                String marcaTiempo = "Generado el " + LocalDateTime.now().format(
                        DateTimeFormatter.ofPattern("dd/MM/yyyy, HH:mm"));
                textoDerecha(c, fuenteTexto, 8.5f, GRIS_SUAVE, margen + anchoUtil, yPie, marcaTiempo);
            }

            documento.save(destino);
        }
    }

    private String calcularVariacion(BigDecimal actual, BigDecimal anterior) {
        if (anterior == null || anterior.compareTo(BigDecimal.ZERO) == 0 || actual == null) {
            return "—";
        }
        BigDecimal variacion = actual.subtract(anterior)
                .divide(anterior, 4, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(100));
        String signo = variacion.signum() >= 0 ? "+" : "";
        return signo + variacion.setScale(1, RoundingMode.HALF_UP) + "%";
    }

    private void texto(PDPageContentStream c, PDType1Font fuente, float tamano, Color color,
                        float x, float y, String valor) throws IOException {
        c.setNonStrokingColor(color);
        c.beginText();
        c.setFont(fuente, tamano);
        c.newLineAtOffset(x, y);
        c.showText(valor);
        c.endText();
    }

    private void textoDerecha(PDPageContentStream c, PDType1Font fuente, float tamano, Color color,
                               float xDerecha, float y, String valor) throws IOException {
        float ancho = fuente.getStringWidth(valor) / 1000 * tamano;
        texto(c, fuente, tamano, color, xDerecha - ancho, y, valor);
    }

    private Color[] colores(Color... valores) {
        return valores;
    }

    private static final float PADDING_IZQUIERDO_CELDA = 8;
    private static final float PADDING_DERECHO_CELDA = 10;

    /**
     * Dibuja una fila de tabla con anchos de columna fijos y devuelve el Y
     * donde debería arrancar la próxima fila. Si esEncabezado es true, pinta
     * un fondo (colorFondo) detrás del texto; coloresColumna trae un color
     * de texto por columna (así la columna de variación puede ir en verde/
     * rojo mientras el resto de la fila va en negro, sin tener que "parchar"
     * nada encima).
     *
     * 07/09/2026: antes, el margen derecho de las columnas alineadas a la
     * derecha se calculaba arrastrando el mismo "+6" del margen izquierdo
     * en cursorX y restándolo de nuevo al alinear — el resultado neto era
     * CERO margen real, así que el texto de la última columna (p. ej.
     * "Variación") quedaba pegado justo al borde de la tabla/página y
     * cualquier letra con curva (n, d) sobresalía un pelo del recuadro
     * negro, dando la sensación de "cortado" (reportado por Dan). Ahora
     * cada columna calcula su propio borde izquierdo real (columnaX) y
     * aplica el padding una sola vez, del lado que corresponde.
     */
    private float dibujarFilaTabla(PDPageContentStream c, float x, float y, float[] anchos,
                                    PDType1Font fuente, float tamano, Color colorFondo,
                                    boolean esEncabezado, Color[] coloresColumna, String... valores) throws IOException {
        float altoFila = esEncabezado ? 20 : 22;
        if (colorFondo != null) {
            c.setNonStrokingColor(colorFondo);
            float anchoTotal = 0;
            for (float a : anchos) {
                anchoTotal += a;
            }
            c.addRect(x, y - altoFila + 6, anchoTotal, altoFila);
            c.fill();
        }

        float offsetVertical = offsetVerticalCentrado(fuente, tamano, altoFila);
        float columnaX = x;
        for (int i = 0; i < valores.length; i++) {
            boolean esColumnaNumerica = i > 0;
            Color colorCelda = coloresColumna[i];
            if (esColumnaNumerica) {
                float ancho = fuente.getStringWidth(valores[i]) / 1000 * tamano;
                texto(c, fuente, tamano, colorCelda,
                        columnaX + anchos[i] - ancho - PADDING_DERECHO_CELDA, y - altoFila + offsetVertical, valores[i]);
            } else {
                texto(c, fuente, tamano, colorCelda, columnaX + PADDING_IZQUIERDO_CELDA, y - altoFila + offsetVertical, valores[i]);
            }
            columnaX += anchos[i];
        }

        return y - altoFila;
    }

    /**
     * 07/09/2026: Dan reportó que el texto de las filas (sobre todo el gris,
     * "Mes anterior"/"Inactivos") quedaba pegado contra la línea de arriba.
     * El "+14" fijo que había antes dejaba menos de 1pt entre la línea y la
     * parte de arriba de las letras, y casi 12pt libres debajo — en vez de
     * otro número mágico, esto centra el texto de verdad usando las
     * métricas reales de la fuente (alto de mayúsculas y descendente),
     * para que quede bien sin importar el tamaño de letra que se use.
     */
    private float offsetVerticalCentrado(PDType1Font fuente, float tamano, float altoFila) throws IOException {
        float alturaMayuscula = fuente.getFontDescriptor().getCapHeight() / 1000f * tamano;
        float descenso = -fuente.getFontDescriptor().getDescent() / 1000f * tamano;
        return (altoFila + descenso - alturaMayuscula) / 2f;
    }

    private void dibujarLinea(PDPageContentStream c, float x1, float y1, float x2, float y2,
                               Color color, float grosor) throws IOException {
        c.setStrokingColor(color);
        c.setLineWidth(grosor);
        c.moveTo(x1, y1);
        c.lineTo(x2, y2);
        c.stroke();
    }

    private String vacioSiNulo(String valor) {
        return valor != null ? valor : "";
    }
}
