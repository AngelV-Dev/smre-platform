package com.tecsup.smre.common.excel;

import org.apache.poi.hssf.usermodel.HeaderFooter;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFCellStyle;
import org.apache.poi.xssf.usermodel.XSSFColor;
import org.apache.poi.xssf.usermodel.XSSFFont;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.time.format.DateTimeFormatter;

public final class ExcelStyleHelper {

    public static final DateTimeFormatter FECHA_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    public static final String FOOTER_CONFIDENCIAL = "Documento confidencial - uso interno";

    private ExcelStyleHelper() {
    }

    public static int crearEncabezadoInstitucional(Sheet sheet, Styles s, String titulo, String subtitulo, int numCols) {
        int lastCol = Math.max(1, numCols - 1);
        Row r0 = sheet.createRow(0);
        r0.setHeightInPoints(26);
        for (int c = 0; c <= lastCol; c++) {
            Cell cell = r0.createCell(c);
            if (c == 0) cell.setCellValue(titulo);
            cell.setCellStyle(s.bannerTitle);
        }
        sheet.addMergedRegion(new CellRangeAddress(0, 0, 0, lastCol));

        Row r1 = sheet.createRow(1);
        r1.setHeightInPoints(20);
        for (int c = 0; c <= lastCol; c++) {
            Cell cell = r1.createCell(c);
            if (c == 0) cell.setCellValue(subtitulo);
            cell.setCellStyle(s.bannerSub);
        }
        sheet.addMergedRegion(new CellRangeAddress(1, 1, 0, lastCol));

        sheet.createRow(2);
        return 3;
    }

    public static void configurarPaginaYFooter(Sheet sheet, boolean landscape) {
        Footer footer = sheet.getFooter();
        footer.setLeft(FOOTER_CONFIDENCIAL);
        footer.setRight("Página " + HeaderFooter.page() + " de " + HeaderFooter.numPages());

        sheet.setFitToPage(true);
        PrintSetup ps = sheet.getPrintSetup();
        ps.setLandscape(landscape);
        ps.setFitWidth((short) 1);
        ps.setFitHeight((short) 0);
    }

    public static void ajustarColumnasAuto(Sheet sheet, int numCols, int minChars, int maxChars) {
        for (int c = 0; c < numCols; c++) {
            sheet.autoSizeColumn(c);
            int currentChars = sheet.getColumnWidth(c) / 256;
            int padded = Math.max(minChars, Math.min(maxChars, currentChars + 4));
            sheet.setColumnWidth(c, padded * 256);
        }
    }

    public static class Styles {
        public final XSSFCellStyle bannerTitle;
        public final XSSFCellStyle bannerSub;
        public final XSSFCellStyle tableHeader;
        public final XSSFCellStyle cell;
        public final XSSFCellStyle cellAlt;
        public final XSSFCellStyle cellCenter;
        public final XSSFCellStyle cellCenterAlt;
        public final XSSFCellStyle cellWrap;
        public final XSSFCellStyle cellWrapAlt;
        public final XSSFCellStyle bold;
        public final XSSFCellStyle boldAlt;
        public final XSSFCellStyle integer;
        public final XSSFCellStyle intAlt;
        public final XSSFCellStyle pct;
        public final XSSFCellStyle pctAlt;
        public final XSSFCellStyle date;
        public final XSSFCellStyle dateAlt;
        public final XSSFCellStyle totalLabel;
        public final XSSFCellStyle totalInt;
        public final XSSFCellStyle totalPct;
        public final XSSFCellStyle italicMuted;
        public final XSSFCellStyle riesgoAlto;
        public final XSSFCellStyle riesgoMedio;
        public final XSSFCellStyle riesgoBajo;

        public Styles(XSSFWorkbook wb) {
            DataFormat df = wb.createDataFormat();
            short intFmt = df.getFormat("#,##0");
            short pctFmt = df.getFormat("0.0%");
            short dateFmt = df.getFormat("dd/MM/yyyy HH:mm");

            XSSFColor navy = new XSSFColor(new byte[]{(byte) 27, (byte) 54, (byte) 93}, null);
            XSSFColor slateLight = new XSSFColor(new byte[]{(byte) 226, (byte) 232, (byte) 240}, null);
            XSSFColor zebra = new XSSFColor(new byte[]{(byte) 248, (byte) 250, (byte) 252}, null);
            XSSFColor totalBg = new XSSFColor(new byte[]{(byte) 219, (byte) 234, (byte) 254}, null);
            XSSFColor headerDark = new XSSFColor(new byte[]{(byte) 30, (byte) 64, (byte) 115}, null);

            XSSFColor altoBg = new XSSFColor(new byte[]{(byte) 254, (byte) 226, (byte) 226}, null);
            XSSFColor altoFg = new XSSFColor(new byte[]{(byte) 153, (byte) 27, (byte) 27}, null);
            XSSFColor medioBg = new XSSFColor(new byte[]{(byte) 254, (byte) 243, (byte) 199}, null);
            XSSFColor medioFg = new XSSFColor(new byte[]{(byte) 146, (byte) 64, (byte) 14}, null);
            XSSFColor bajoBg = new XSSFColor(new byte[]{(byte) 220, (byte) 252, (byte) 231}, null);
            XSSFColor bajoFg = new XSSFColor(new byte[]{(byte) 22, (byte) 101, (byte) 52}, null);

            XSSFFont whiteBold12 = wb.createFont();
            whiteBold12.setBold(true);
            whiteBold12.setFontHeightInPoints((short) 12);
            whiteBold12.setColor(IndexedColors.WHITE.getIndex());

            XSSFFont whiteBold10 = wb.createFont();
            whiteBold10.setBold(true);
            whiteBold10.setFontHeightInPoints((short) 10);
            whiteBold10.setColor(IndexedColors.WHITE.getIndex());

            XSSFFont boldFont = wb.createFont();
            boldFont.setBold(true);
            boldFont.setFontHeightInPoints((short) 10);

            XSSFFont regularFont = wb.createFont();
            regularFont.setFontHeightInPoints((short) 10);

            XSSFFont mutedFont = wb.createFont();
            mutedFont.setFontHeightInPoints((short) 10);
            mutedFont.setItalic(true);
            mutedFont.setColor(IndexedColors.GREY_50_PERCENT.getIndex());

            bannerTitle = wb.createCellStyle();
            bannerTitle.setFont(whiteBold12);
            bannerTitle.setFillForegroundColor(navy);
            bannerTitle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            bannerTitle.setAlignment(HorizontalAlignment.CENTER);
            bannerTitle.setVerticalAlignment(VerticalAlignment.CENTER);

            bannerSub = wb.createCellStyle();
            bannerSub.setFont(boldFont);
            bannerSub.setFillForegroundColor(slateLight);
            bannerSub.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            bannerSub.setAlignment(HorizontalAlignment.CENTER);
            bannerSub.setVerticalAlignment(VerticalAlignment.CENTER);

            tableHeader = wb.createCellStyle();
            tableHeader.setFont(whiteBold10);
            tableHeader.setFillForegroundColor(headerDark);
            tableHeader.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            tableHeader.setAlignment(HorizontalAlignment.CENTER);
            tableHeader.setVerticalAlignment(VerticalAlignment.CENTER);
            aplicarBordes(tableHeader);

            cell = crearBase(wb, regularFont, null);
            cellAlt = crearBase(wb, regularFont, zebra);

            cellCenter = crearBase(wb, regularFont, null);
            cellCenter.setAlignment(HorizontalAlignment.CENTER);
            cellCenterAlt = crearBase(wb, regularFont, zebra);
            cellCenterAlt.setAlignment(HorizontalAlignment.CENTER);

            cellWrap = crearBase(wb, regularFont, null);
            cellWrap.setWrapText(true);
            cellWrapAlt = crearBase(wb, regularFont, zebra);
            cellWrapAlt.setWrapText(true);

            bold = crearBase(wb, boldFont, null);
            boldAlt = crearBase(wb, boldFont, zebra);

            integer = crearBase(wb, regularFont, null);
            integer.setDataFormat(intFmt);
            integer.setAlignment(HorizontalAlignment.RIGHT);
            intAlt = crearBase(wb, regularFont, zebra);
            intAlt.setDataFormat(intFmt);
            intAlt.setAlignment(HorizontalAlignment.RIGHT);

            pct = crearBase(wb, regularFont, null);
            pct.setDataFormat(pctFmt);
            pct.setAlignment(HorizontalAlignment.RIGHT);
            pctAlt = crearBase(wb, regularFont, zebra);
            pctAlt.setDataFormat(pctFmt);
            pctAlt.setAlignment(HorizontalAlignment.RIGHT);

            date = crearBase(wb, regularFont, null);
            date.setDataFormat(dateFmt);
            date.setAlignment(HorizontalAlignment.CENTER);
            dateAlt = crearBase(wb, regularFont, zebra);
            dateAlt.setDataFormat(dateFmt);
            dateAlt.setAlignment(HorizontalAlignment.CENTER);

            totalLabel = crearBase(wb, boldFont, totalBg);
            totalLabel.setBorderTop(BorderStyle.MEDIUM);
            totalInt = crearBase(wb, boldFont, totalBg);
            totalInt.setDataFormat(intFmt);
            totalInt.setAlignment(HorizontalAlignment.RIGHT);
            totalInt.setBorderTop(BorderStyle.MEDIUM);
            totalPct = crearBase(wb, boldFont, totalBg);
            totalPct.setDataFormat(pctFmt);
            totalPct.setAlignment(HorizontalAlignment.RIGHT);
            totalPct.setBorderTop(BorderStyle.MEDIUM);

            italicMuted = crearBase(wb, mutedFont, null);
            italicMuted.setAlignment(HorizontalAlignment.CENTER);

            riesgoAlto = crearEstiloRiesgo(wb, altoBg, altoFg);
            riesgoMedio = crearEstiloRiesgo(wb, medioBg, medioFg);
            riesgoBajo = crearEstiloRiesgo(wb, bajoBg, bajoFg);
        }

        public CellStyle estiloRiesgo(String nivel, CellStyle fallback) {
            if (nivel == null) return fallback;
            String n = nivel.trim().toUpperCase();
            if ("ALTO".equals(n)) return riesgoAlto;
            if ("MEDIO".equals(n)) return riesgoMedio;
            if ("BAJO".equals(n)) return riesgoBajo;
            return fallback;
        }

        private XSSFCellStyle crearEstiloRiesgo(XSSFWorkbook wb, XSSFColor bg, XSSFColor fg) {
            XSSFFont f = wb.createFont();
            f.setBold(true);
            f.setFontHeightInPoints((short) 10);
            f.setColor(fg);
            XSSFCellStyle st = crearBase(wb, f, bg);
            st.setAlignment(HorizontalAlignment.CENTER);
            return st;
        }

        private XSSFCellStyle crearBase(XSSFWorkbook wb, XSSFFont font, XSSFColor bg) {
            XSSFCellStyle st = wb.createCellStyle();
            st.setFont(font);
            st.setVerticalAlignment(VerticalAlignment.CENTER);
            if (bg != null) {
                st.setFillForegroundColor(bg);
                st.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            }
            aplicarBordes(st);
            return st;
        }

        private void aplicarBordes(CellStyle st) {
            st.setBorderTop(BorderStyle.THIN);
            st.setBorderBottom(BorderStyle.THIN);
            st.setBorderLeft(BorderStyle.THIN);
            st.setBorderRight(BorderStyle.THIN);
            st.setTopBorderColor(IndexedColors.GREY_25_PERCENT.getIndex());
            st.setBottomBorderColor(IndexedColors.GREY_25_PERCENT.getIndex());
            st.setLeftBorderColor(IndexedColors.GREY_25_PERCENT.getIndex());
            st.setRightBorderColor(IndexedColors.GREY_25_PERCENT.getIndex());
        }
    }
}
