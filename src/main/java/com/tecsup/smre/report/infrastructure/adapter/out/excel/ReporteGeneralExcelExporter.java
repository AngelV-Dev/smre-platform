package com.tecsup.smre.report.infrastructure.adapter.out.excel;

import com.tecsup.smre.common.excel.ExcelStyleHelper;
import com.tecsup.smre.common.excel.ExcelStyleHelper.Styles;
import com.tecsup.smre.report.application.dto.response.ReporteGeneralData;
import com.tecsup.smre.report.application.dto.response.ReporteGeneralData.*;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;

@Component
public class ReporteGeneralExcelExporter {

    public byte[] exportar(ReporteGeneralData data, boolean incluirDetalle) {
        try (XSSFWorkbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Styles styles = new Styles(wb);

            crearHojaResumenGeneral(wb, styles, data);
            crearHojaPorTutor(wb, styles, data);
            crearHojaPorCarrera(wb, styles, data);
            crearHojaPorClase(wb, styles, data);
            crearHojaSinEntrevistar(wb, styles, data);
            crearHojaAlumnosEspeciales(wb, styles, data);
            if (incluirDetalle) {
                crearHojaDetalleEntrevistas(wb, styles, data);
            }
            crearHojaNotasYCriterios(wb, styles);

            wb.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new RuntimeException("Error al generar el archivo Excel del reporte general", e);
        }
    }

    private void crearHojaResumenGeneral(XSSFWorkbook wb, Styles s, ReporteGeneralData data) {
        Sheet sheet = wb.createSheet("Resumen general");
        int rowIdx = crearEncabezadoInstitucional(sheet, s, "REPORTE GENERAL DE TUTORÍA - RESUMEN EJECUTIVO", data, 3);

        Row header = sheet.createRow(rowIdx++);
        crearCelda(header, 0, "Indicador", s.tableHeader);
        crearCelda(header, 1, "Valor", s.tableHeader);
        crearCelda(header, 2, "Observación", s.tableHeader);

        Object[][] filas = {
                {"Periodo académico", data.getPeriodo(), "Periodo seleccionado para el consolidado"},
                {"Fecha y hora de generación", data.getFechaGeneracion() != null ? data.getFechaGeneracion().format(ExcelStyleHelper.FECHA_FMT) : "-", "Hora del servidor"},
                {"Generado por", data.getGeneradoPor(), "Usuario solicitante"},
                {"Total de alumnos del periodo", data.getTotalAlumnos(), "Alumnos activos pertenecientes al periodo"},
                {"Alumnos entrevistados", data.getAlumnosEntrevistados(), "Con al menos una entrevista en el periodo"},
                {"Porcentaje de cobertura", data.getPorcentajeCobertura(), "Alumnos entrevistados / Total de alumnos"},
                {"Distribución - Riesgo ALTO", data.getRiesgoAlto(), "Última entrevista del periodo en nivel ALTO"},
                {"Distribución - Riesgo MEDIO", data.getRiesgoMedio(), "Última entrevista del periodo en nivel MEDIO"},
                {"Distribución - Riesgo BAJO", data.getRiesgoBajo(), "Última entrevista del periodo en nivel BAJO"},
                {"Alumnos sin evaluar", data.getSinEvaluar(), "Activos del periodo sin entrevistas registradas"},
                {"Total de entrevistas realizadas", data.getTotalEntrevistas(), "Total de atenciones registradas en el periodo"},
                {"Total de tutores habilitados", data.getTotalTutoresHabilitados(), "Tutores habilitados para trabajar en el periodo"},
                {"Total de alumnos especiales", data.getTotalAlumnosEspeciales(), "Alumnos con modalidad Alumno Especial en el periodo"},
                {"Alumnos especiales sin tutor", data.getAlumnosEspecialesSinTutor(), "Pendientes de asignación/reasignación"}
        };

        for (int i = 0; i < filas.length; i++) {
            Row r = sheet.createRow(rowIdx++);
            boolean alt = i % 2 == 1;
            crearCelda(r, 0, (String) filas[i][0], alt ? s.boldAlt : s.bold);
            Object val = filas[i][1];
            if (val instanceof Double d) {
                Cell c = r.createCell(1);
                c.setCellValue(d);
                c.setCellStyle(alt ? s.pctAlt : s.pct);
            } else if (val instanceof Integer n) {
                Cell c = r.createCell(1);
                c.setCellValue(n);
                c.setCellStyle(alt ? s.intAlt : s.integer);
            } else {
                crearCelda(r, 1, String.valueOf(val), alt ? s.cellAlt : s.cell);
            }
            crearCelda(r, 2, (String) filas[i][2], alt ? s.cellAlt : s.cell);
        }

        sheet.createFreezePane(0, 5);
        ajustarColumnas(sheet, 3, new int[]{36, 24, 48});
        configurarPaginaYFooter(sheet);
    }

    private void crearHojaPorTutor(XSSFWorkbook wb, Styles s, ReporteGeneralData data) {
        Sheet sheet = wb.createSheet("Por tutor");
        String[] cols = {
                "Tutor", "Estado en el periodo", "Clases asignadas",
                "Alumnos", "Entrevistados", "Entrevistas realizadas",
                "% Cobertura", "Riesgo Alto", "Riesgo Medio", "Riesgo Bajo",
                "Sin evaluar", "Última entrevista"
        };
        int headerIdx = crearEncabezadoInstitucional(sheet, s, "CONSOLIDADO POR TUTOR", data, cols.length);
        crearFilaCabecera(sheet, headerIdx, cols, s);

        int rIdx = headerIdx + 1;
        int sumAlumnos = 0, sumEntrevistados = 0, sumRealizadas = 0, sumAlto = 0, sumMedio = 0, sumBajo = 0, sumSin = 0;
        List<ResumenTutorRow> rows = data.getPorTutor();
        for (int i = 0; i < rows.size(); i++) {
            ResumenTutorRow item = rows.get(i);
            boolean alt = i % 2 == 1;
            Row r = sheet.createRow(rIdx++);
            crearCelda(r, 0, item.getTutorNombre(), alt ? s.cellAlt : s.cell);
            crearCelda(r, 1, item.getEstadoPeriodo(), alt ? s.cellCenterAlt : s.cellCenter);
            crearCelda(r, 2, item.getClasesAsignadas(), alt ? s.cellWrapAlt : s.cellWrap);
            crearCeldaInt(r, 3, item.getAlumnosAsignados(), alt ? s.intAlt : s.integer);
            crearCeldaInt(r, 4, item.getEntrevistados(), alt ? s.intAlt : s.integer);
            crearCeldaInt(r, 5, item.getEntrevistasRealizadas(), alt ? s.intAlt : s.integer);
            crearCeldaPct(r, 6, item.getPorcentajeCobertura(), alt ? s.pctAlt : s.pct);
            crearCeldaInt(r, 7, item.getRiesgoAlto(), alt ? s.intAlt : s.integer);
            crearCeldaInt(r, 8, item.getRiesgoMedio(), alt ? s.intAlt : s.integer);
            crearCeldaInt(r, 9, item.getRiesgoBajo(), alt ? s.intAlt : s.integer);
            crearCeldaInt(r, 10, item.getSinEvaluar(), alt ? s.intAlt : s.integer);
            crearCeldaFecha(r, 11, item.getUltimaEntrevista(), alt ? s.dateAlt : s.date);

            sumAlumnos += item.getAlumnosAsignados();
            sumEntrevistados += item.getEntrevistados();
            sumRealizadas += item.getEntrevistasRealizadas();
            sumAlto += item.getRiesgoAlto();
            sumMedio += item.getRiesgoMedio();
            sumBajo += item.getRiesgoBajo();
            sumSin += item.getSinEvaluar();
        }

        // Fila de totales
        Row tot = sheet.createRow(rIdx);
        crearCelda(tot, 0, "TOTAL GENERAL", s.totalLabel);
        crearCelda(tot, 1, "", s.totalLabel);
        crearCelda(tot, 2, "", s.totalLabel);
        crearCeldaInt(tot, 3, sumAlumnos, s.totalInt);
        crearCeldaInt(tot, 4, sumEntrevistados, s.totalInt);
        crearCeldaInt(tot, 5, sumRealizadas, s.totalInt);
        crearCeldaPct(tot, 6, sumAlumnos > 0 ? (double) sumEntrevistados / sumAlumnos : 0.0, s.totalPct);
        crearCeldaInt(tot, 7, sumAlto, s.totalInt);
        crearCeldaInt(tot, 8, sumMedio, s.totalInt);
        crearCeldaInt(tot, 9, sumBajo, s.totalInt);
        crearCeldaInt(tot, 10, sumSin, s.totalInt);
        crearCelda(tot, 11, "", s.totalLabel);

        aplicarFreezeYAutoFilter(sheet, headerIdx, rIdx - 1, cols.length - 1);
        ajustarColumnas(sheet, cols.length, new int[]{28, 18, 42, 11, 13, 18, 13, 12, 13, 12, 12, 18});
        configurarPaginaYFooter(sheet);
    }

    private void crearHojaPorCarrera(XSSFWorkbook wb, Styles s, ReporteGeneralData data) {
        Sheet sheet = wb.createSheet("Por carrera");
        String[] cols = {
                "Carrera", "Clases con tutor", "Alumnos", "Entrevistados",
                "% Cobertura", "Riesgo Alto", "Riesgo Medio", "Riesgo Bajo", "Sin evaluar"
        };
        int headerIdx = crearEncabezadoInstitucional(sheet, s, "CONSOLIDADO POR CARRERA", data, cols.length);
        crearFilaCabecera(sheet, headerIdx, cols, s);

        int rIdx = headerIdx + 1;
        int sumClases = 0, sumAlumnos = 0, sumEntrevistados = 0, sumAlto = 0, sumMedio = 0, sumBajo = 0, sumSin = 0;
        List<ResumenCarreraRow> rows = data.getPorCarrera();
        for (int i = 0; i < rows.size(); i++) {
            ResumenCarreraRow item = rows.get(i);
            boolean alt = i % 2 == 1;
            Row r = sheet.createRow(rIdx++);
            crearCelda(r, 0, item.getCarrera(), alt ? s.cellAlt : s.cell);
            crearCeldaInt(r, 1, item.getClasesConTutor(), alt ? s.intAlt : s.integer);
            crearCeldaInt(r, 2, item.getAlumnos(), alt ? s.intAlt : s.integer);
            crearCeldaInt(r, 3, item.getEntrevistados(), alt ? s.intAlt : s.integer);
            crearCeldaPct(r, 4, item.getPorcentajeCobertura(), alt ? s.pctAlt : s.pct);
            crearCeldaInt(r, 5, item.getRiesgoAlto(), alt ? s.intAlt : s.integer);
            crearCeldaInt(r, 6, item.getRiesgoMedio(), alt ? s.intAlt : s.integer);
            crearCeldaInt(r, 7, item.getRiesgoBajo(), alt ? s.intAlt : s.integer);
            crearCeldaInt(r, 8, item.getSinEvaluar(), alt ? s.intAlt : s.integer);

            sumClases += item.getClasesConTutor();
            sumAlumnos += item.getAlumnos();
            sumEntrevistados += item.getEntrevistados();
            sumAlto += item.getRiesgoAlto();
            sumMedio += item.getRiesgoMedio();
            sumBajo += item.getRiesgoBajo();
            sumSin += item.getSinEvaluar();
        }

        Row tot = sheet.createRow(rIdx);
        crearCelda(tot, 0, "TOTAL GENERAL", s.totalLabel);
        crearCeldaInt(tot, 1, sumClases, s.totalInt);
        crearCeldaInt(tot, 2, sumAlumnos, s.totalInt);
        crearCeldaInt(tot, 3, sumEntrevistados, s.totalInt);
        crearCeldaPct(tot, 4, sumAlumnos > 0 ? (double) sumEntrevistados / sumAlumnos : 0.0, s.totalPct);
        crearCeldaInt(tot, 5, sumAlto, s.totalInt);
        crearCeldaInt(tot, 6, sumMedio, s.totalInt);
        crearCeldaInt(tot, 7, sumBajo, s.totalInt);
        crearCeldaInt(tot, 8, sumSin, s.totalInt);

        aplicarFreezeYAutoFilter(sheet, headerIdx, rIdx - 1, cols.length - 1);
        ajustarColumnas(sheet, cols.length, new int[]{42, 16, 12, 14, 13, 12, 13, 12, 12});
        configurarPaginaYFooter(sheet);
    }

    private void crearHojaPorClase(XSSFWorkbook wb, Styles s, ReporteGeneralData data) {
        Sheet sheet = wb.createSheet("Por clase");
        String[] cols = {
                "Carrera", "Ciclo", "Sección", "Tutor", "Alumnos", "Entrevistados",
                "% Cobertura", "Riesgo Alto", "Riesgo Medio", "Riesgo Bajo", "Sin evaluar"
        };
        int headerIdx = crearEncabezadoInstitucional(sheet, s, "CONSOLIDADO POR CLASE (CARRERA - CICLO - SECCIÓN)", data, cols.length);
        crearFilaCabecera(sheet, headerIdx, cols, s);

        int rIdx = headerIdx + 1;
        int sumAlumnos = 0, sumEntrevistados = 0, sumAlto = 0, sumMedio = 0, sumBajo = 0, sumSin = 0;
        List<ResumenClaseRow> rows = data.getPorClase();
        for (int i = 0; i < rows.size(); i++) {
            ResumenClaseRow item = rows.get(i);
            boolean alt = i % 2 == 1;
            Row r = sheet.createRow(rIdx++);
            crearCelda(r, 0, item.getCarrera(), alt ? s.cellAlt : s.cell);
            crearCelda(r, 1, item.getCiclo(), alt ? s.cellCenterAlt : s.cellCenter);
            crearCelda(r, 2, item.getSeccion(), alt ? s.cellCenterAlt : s.cellCenter);
            crearCelda(r, 3, item.getTutorNombre(), alt ? s.cellAlt : s.cell);
            crearCeldaInt(r, 4, item.getAlumnos(), alt ? s.intAlt : s.integer);
            crearCeldaInt(r, 5, item.getEntrevistados(), alt ? s.intAlt : s.integer);
            crearCeldaPct(r, 6, item.getPorcentajeCobertura(), alt ? s.pctAlt : s.pct);
            crearCeldaInt(r, 7, item.getRiesgoAlto(), alt ? s.intAlt : s.integer);
            crearCeldaInt(r, 8, item.getRiesgoMedio(), alt ? s.intAlt : s.integer);
            crearCeldaInt(r, 9, item.getRiesgoBajo(), alt ? s.intAlt : s.integer);
            crearCeldaInt(r, 10, item.getSinEvaluar(), alt ? s.intAlt : s.integer);

            sumAlumnos += item.getAlumnos();
            sumEntrevistados += item.getEntrevistados();
            sumAlto += item.getRiesgoAlto();
            sumMedio += item.getRiesgoMedio();
            sumBajo += item.getRiesgoBajo();
            sumSin += item.getSinEvaluar();
        }

        Row tot = sheet.createRow(rIdx);
        crearCelda(tot, 0, "TOTAL GENERAL", s.totalLabel);
        crearCelda(tot, 1, "", s.totalLabel);
        crearCelda(tot, 2, "", s.totalLabel);
        crearCelda(tot, 3, "", s.totalLabel);
        crearCeldaInt(tot, 4, sumAlumnos, s.totalInt);
        crearCeldaInt(tot, 5, sumEntrevistados, s.totalInt);
        crearCeldaPct(tot, 6, sumAlumnos > 0 ? (double) sumEntrevistados / sumAlumnos : 0.0, s.totalPct);
        crearCeldaInt(tot, 7, sumAlto, s.totalInt);
        crearCeldaInt(tot, 8, sumMedio, s.totalInt);
        crearCeldaInt(tot, 9, sumBajo, s.totalInt);
        crearCeldaInt(tot, 10, sumSin, s.totalInt);

        aplicarFreezeYAutoFilter(sheet, headerIdx, rIdx - 1, cols.length - 1);
        ajustarColumnas(sheet, cols.length, new int[]{38, 10, 10, 26, 11, 14, 13, 12, 13, 12, 12});
        configurarPaginaYFooter(sheet);
    }

    private void crearHojaSinEntrevistar(XSSFWorkbook wb, Styles s, ReporteGeneralData data) {
        Sheet sheet = wb.createSheet("Sin entrevistar");
        String[] cols = {"Código", "Alumno", "Carrera", "Ciclo / Semestre", "Sección", "Tutor asignado", "Modalidad"};
        int headerIdx = crearEncabezadoInstitucional(sheet, s, "ALUMNOS PENDIENTES DE ENTREVISTA EN EL PERIODO", data, cols.length);
        crearFilaCabecera(sheet, headerIdx, cols, s);

        int rIdx = headerIdx + 1;
        List<SinEntrevistarRow> rows = data.getSinEntrevistar();
        for (int i = 0; i < rows.size(); i++) {
            SinEntrevistarRow item = rows.get(i);
            boolean alt = i % 2 == 1;
            Row r = sheet.createRow(rIdx++);
            crearCelda(r, 0, item.getCodigo(), alt ? s.cellCenterAlt : s.cellCenter);
            crearCelda(r, 1, item.getNombreCompleto(), alt ? s.cellAlt : s.cell);
            crearCelda(r, 2, item.getCarrera(), alt ? s.cellAlt : s.cell);
            crearCelda(r, 3, item.getCicloOSemestre(), alt ? s.cellCenterAlt : s.cellCenter);
            crearCelda(r, 4, item.getSeccion(), alt ? s.cellCenterAlt : s.cellCenter);
            crearCelda(r, 5, item.getTutorNombre(), alt ? s.cellAlt : s.cell);
            crearCelda(r, 6, item.getTipoAlumno(), alt ? s.cellCenterAlt : s.cellCenter);
        }

        Row tot = sheet.createRow(rIdx);
        crearCelda(tot, 0, "TOTAL PENDIENTES", s.totalLabel);
        crearCeldaInt(tot, 1, rows.size(), s.totalInt);
        for (int c = 2; c < cols.length; c++) crearCelda(tot, c, "", s.totalLabel);

        aplicarFreezeYAutoFilter(sheet, headerIdx, Math.max(headerIdx, rIdx - 1), cols.length - 1);
        ajustarColumnas(sheet, cols.length, new int[]{14, 30, 36, 16, 10, 26, 14});
        configurarPaginaYFooter(sheet);
    }

    private void crearHojaAlumnosEspeciales(XSSFWorkbook wb, Styles s, ReporteGeneralData data) {
        Sheet sheet = wb.createSheet("Alumnos especiales");
        String[] cols = {"Código", "Alumno", "Estado", "Carrera de origen", "Carrera de tutoría", "Clase de tutoría", "Tutor", "Nivel de riesgo"};
        int headerIdx = crearEncabezadoInstitucional(sheet, s, "SEGUIMIENTO DE ALUMNOS ESPECIALES", data, cols.length);
        crearFilaCabecera(sheet, headerIdx, cols, s);

        int rIdx = headerIdx + 1;
        List<AlumnoEspecialRow> rows = data.getAlumnosEspeciales();
        for (int i = 0; i < rows.size(); i++) {
            AlumnoEspecialRow item = rows.get(i);
            boolean alt = i % 2 == 1;
            Row r = sheet.createRow(rIdx++);
            crearCelda(r, 0, item.getCodigo(), alt ? s.cellCenterAlt : s.cellCenter);
            crearCelda(r, 1, item.getNombreCompleto(), alt ? s.cellAlt : s.cell);
            crearCelda(r, 2, item.getEstado(), alt ? s.cellCenterAlt : s.cellCenter);
            crearCelda(r, 3, item.getCarreraOrigen(), alt ? s.cellAlt : s.cell);
            crearCelda(r, 4, item.getCarreraTutoria(), alt ? s.cellAlt : s.cell);
            crearCelda(r, 5, item.getClaseTutoria(), alt ? s.cellCenterAlt : s.cellCenter);
            crearCelda(r, 6, item.getTutorNombre(), alt ? s.cellAlt : s.cell);
            crearCelda(r, 7, item.getNivelRiesgo(), alt ? s.cellCenterAlt : s.cellCenter);
        }

        Row tot = sheet.createRow(rIdx);
        crearCelda(tot, 0, "TOTAL ESPECIALES", s.totalLabel);
        crearCeldaInt(tot, 1, rows.size(), s.totalInt);
        for (int c = 2; c < cols.length; c++) crearCelda(tot, c, "", s.totalLabel);

        aplicarFreezeYAutoFilter(sheet, headerIdx, Math.max(headerIdx, rIdx - 1), cols.length - 1);
        ajustarColumnas(sheet, cols.length, new int[]{14, 28, 13, 32, 32, 20, 24, 15});
        configurarPaginaYFooter(sheet);
    }

    private void crearHojaDetalleEntrevistas(XSSFWorkbook wb, Styles s, ReporteGeneralData data) {
        Sheet sheet = wb.createSheet("Detalle de Entrevistas");
        String[] cols = {"Fecha", "Código", "Alumno", "Carrera", "Tutor", "Puntaje", "Nivel de riesgo", "Recomendación", "Observaciones"};
        int headerIdx = crearEncabezadoInstitucional(sheet, s, "DETALLE DE ENTREVISTAS REALIZADAS (CONFIDENCIAL)", data, cols.length);
        crearFilaCabecera(sheet, headerIdx, cols, s);

        int rIdx = headerIdx + 1;
        List<DetalleEntrevistaRow> rows = data.getDetalleEntrevistas();
        for (int i = 0; i < rows.size(); i++) {
            DetalleEntrevistaRow item = rows.get(i);
            boolean alt = i % 2 == 1;
            Row r = sheet.createRow(rIdx++);
            crearCeldaFecha(r, 0, item.getFecha(), alt ? s.dateAlt : s.date);
            crearCelda(r, 1, item.getCodigoAlumno(), alt ? s.cellCenterAlt : s.cellCenter);
            crearCelda(r, 2, item.getAlumnoNombre(), alt ? s.cellAlt : s.cell);
            crearCelda(r, 3, item.getCarrera(), alt ? s.cellAlt : s.cell);
            crearCelda(r, 4, item.getTutorNombre(), alt ? s.cellAlt : s.cell);
            crearCeldaInt(r, 5, item.getPuntajeTotal(), alt ? s.intAlt : s.integer);
            crearCelda(r, 6, item.getNivelRiesgo(), alt ? s.cellCenterAlt : s.cellCenter);
            crearCelda(r, 7, item.getRecomendacion(), alt ? s.cellWrapAlt : s.cellWrap);
            crearCelda(r, 8, item.getObservaciones(), alt ? s.cellWrapAlt : s.cellWrap);
        }

        Row tot = sheet.createRow(rIdx);
        crearCelda(tot, 0, "TOTAL ENTREVISTAS", s.totalLabel);
        crearCeldaInt(tot, 1, rows.size(), s.totalInt);
        for (int c = 2; c < cols.length; c++) crearCelda(tot, c, "", s.totalLabel);

        aplicarFreezeYAutoFilter(sheet, headerIdx, Math.max(headerIdx, rIdx - 1), cols.length - 1);
        ajustarColumnas(sheet, cols.length, new int[]{18, 12, 26, 30, 24, 10, 15, 36, 42});
        configurarPaginaYFooter(sheet);
    }

    private void crearHojaNotasYCriterios(XSSFWorkbook wb, Styles s) {
        Sheet sheet = wb.createSheet("Notas y criterios");
        int rowIdx = 0;
        Row title = sheet.createRow(rowIdx++);
        Cell tc = title.createCell(0);
        tc.setCellValue("NOTAS METODOLÓGICAS Y CRITERIOS DEL REPORTE - SMRE");
        tc.setCellStyle(s.bannerTitle);
        title.createCell(1).setCellStyle(s.bannerTitle);
        sheet.addMergedRegion(new CellRangeAddress(0, 0, 0, 1));
        rowIdx++;

        Row hdr = sheet.createRow(rowIdx++);
        crearCelda(hdr, 0, "Criterio", s.tableHeader);
        crearCelda(hdr, 1, "Definición aplicada en el sistema", s.tableHeader);

        String[][] notas = {
                {"Alumno del periodo", "Se contabilizan únicamente alumnos en estado ACTIVO cuyo campo 'semestre' normalizado equivale al periodo seleccionado (ej. '2026-1' y '2026-I' son equivalentes). Si 'semestre' registra un ciclo corto (ej. 'IV'), se valida su pertenencia mediante las asignaciones del periodo."},
                {"Cálculo de % de cobertura", "Porcentaje = (Alumnos activos del periodo con al menos una entrevista realizada dentro del rango de fechas del periodo) / (Total de alumnos activos del periodo)."},
                {"Definición de nivel de riesgo", "Corresponde al nivel de riesgo ('ALTO', 'MEDIO' o 'BAJO') de la última entrevista registrada para el alumno dentro del periodo seleccionado. Si no posee entrevistas en el periodo, se clasifica como 'Sin evaluar'."},
                {"Alumnos especiales", "Los alumnos especiales se contabilizan en su carrera y clase de tutoría (carreraTutoria, cicloTutoria, seccionTutoria) y bajo su tutor asignado. Si su tutor fue retirado del periodo, aparecen bajo 'Sin tutor asignado' / 'Sin tutor' para reasignación."},
                {"Tutores en el periodo", "La hoja 'Por tutor' incluye tutores habilitados en el periodo seleccionado y también a quienes registren asignaciones o entrevistas en ese periodo aunque hoy figuren como 'No habilitado'. Los usuarios ADMIN puros no aparecen salvo que registren entrevistas en el periodo."},
                {"Consistencia de totales", "Cada alumno activo del periodo pertenece exactamente a una carrera efectiva y a un tutor (o a la fila 'Sin tutor asignado'), por lo que la suma de 'Por tutor' y de 'Por carrera' coincide con 'Resumen general'."}
        };

        for (int i = 0; i < notas.length; i++) {
            Row r = sheet.createRow(rowIdx++);
            boolean alt = i % 2 == 1;
            crearCelda(r, 0, notas[i][0], alt ? s.boldAlt : s.bold);
            crearCelda(r, 1, notas[i][1], alt ? s.cellWrapAlt : s.cellWrap);
        }

        sheet.setColumnWidth(0, 32 * 256);
        sheet.setColumnWidth(1, 95 * 256);
        configurarPaginaYFooter(sheet);
    }

    private int crearEncabezadoInstitucional(Sheet sheet, Styles s, String titulo, ReporteGeneralData data, int numCols) {
        String fechaStr = data.getFechaGeneracion() != null ? data.getFechaGeneracion().format(ExcelStyleHelper.FECHA_FMT) : "-";
        String sub = "Periodo: " + data.getPeriodo() + "   |   Generado: " + fechaStr + "   |   Por: " + data.getGeneradoPor();
        return ExcelStyleHelper.crearEncabezadoInstitucional(sheet, s, "TECSUP - SMRE | " + titulo, sub, numCols);
    }

    private void crearFilaCabecera(Sheet sheet, int rowIdx, String[] cols, Styles s) {
        Row row = sheet.createRow(rowIdx);
        row.setHeightInPoints(22);
        for (int c = 0; c < cols.length; c++) {
            crearCelda(row, c, cols[c], s.tableHeader);
        }
    }

    private void aplicarFreezeYAutoFilter(Sheet sheet, int headerIdx, int lastDataRowIdx, int lastColIdx) {
        sheet.createFreezePane(0, headerIdx + 1);
        if (lastDataRowIdx >= headerIdx) {
            sheet.setAutoFilter(new CellRangeAddress(headerIdx, lastDataRowIdx, 0, lastColIdx));
        }
    }

    private void ajustarColumnas(Sheet sheet, int numCols, int[] minWidths) {
        for (int c = 0; c < numCols; c++) {
            int widthChars = (minWidths != null && c < minWidths.length) ? minWidths[c] : 18;
            sheet.setColumnWidth(c, Math.min(60, widthChars) * 256);
        }
    }

    private void configurarPaginaYFooter(Sheet sheet) {
        ExcelStyleHelper.configurarPaginaYFooter(sheet, true);
    }

    private void crearCelda(Row r, int col, String val, CellStyle style) {
        Cell c = r.createCell(col);
        c.setCellValue(val != null ? val : "");
        c.setCellStyle(style);
    }

    private void crearCeldaInt(Row r, int col, int val, CellStyle style) {
        Cell c = r.createCell(col);
        c.setCellValue(val);
        c.setCellStyle(style);
    }

    private void crearCeldaPct(Row r, int col, double val, CellStyle style) {
        Cell c = r.createCell(col);
        c.setCellValue(val);
        c.setCellStyle(style);
    }

    private void crearCeldaFecha(Row r, int col, LocalDateTime fecha, CellStyle style) {
        Cell c = r.createCell(col);
        if (fecha != null) {
            c.setCellValue(fecha);
        } else {
            c.setCellValue("-");
        }
        c.setCellStyle(style);
    }
}
