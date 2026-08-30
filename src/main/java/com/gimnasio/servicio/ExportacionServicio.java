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

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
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

    public void exportarReportePdf(BigDecimal ingresosMesActual, BigDecimal ingresosMesAnterior,
                                    long sociosActivos, long sociosInactivos, File destino) throws IOException {
        try (PDDocument documento = new PDDocument()) {
            PDPage pagina = new PDPage(PDRectangle.A4);
            documento.addPage(pagina);

            PDType1Font fuenteTitulo = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
            PDType1Font fuenteTexto = new PDType1Font(Standard14Fonts.FontName.HELVETICA);

            try (PDPageContentStream contenido = new PDPageContentStream(documento, pagina)) {
                float margen = 60;
                float y = pagina.getMediaBox().getHeight() - margen;

                contenido.beginText();
                contenido.setFont(fuenteTitulo, 18);
                contenido.newLineAtOffset(margen, y);
                contenido.showText("Reporte del gimnasio");
                contenido.endText();

                y -= 26;
                contenido.beginText();
                contenido.setFont(fuenteTexto, 10);
                contenido.newLineAtOffset(margen, y);
                contenido.showText("Generado el " + Fechas.formatear(LocalDate.now()));
                contenido.endText();

                y -= 40;
                String[] lineas = {
                        "Ingresos del mes actual: " + Moneda.formatear(ingresosMesActual),
                        "Ingresos del mes anterior: " + Moneda.formatear(ingresosMesAnterior),
                        "Clientes activos: " + sociosActivos,
                        "Clientes inactivos: " + sociosInactivos
                };

                for (String linea : lineas) {
                    contenido.beginText();
                    contenido.setFont(fuenteTexto, 13);
                    contenido.newLineAtOffset(margen, y);
                    contenido.showText(linea);
                    contenido.endText();
                    y -= 24;
                }
            }

            documento.save(destino);
        }
    }

    private String vacioSiNulo(String valor) {
        return valor != null ? valor : "";
    }
}
