package com.tecsup.smre.result.domain.service;

import com.tecsup.smre.assignment.domain.model.Assignment;
import com.tecsup.smre.assignment.domain.port.out.AssignmentRepositoryPort;
import com.tecsup.smre.auth.domain.model.Role;
import com.tecsup.smre.auth.domain.model.Usuario;
import com.tecsup.smre.career.domain.service.CarreraService;
import com.tecsup.smre.common.service.PeriodoAcademicoService;
import com.tecsup.smre.exception.ResourceNotFoundException;
import org.springframework.security.access.AccessDeniedException;
import com.tecsup.smre.interview.domain.model.Entrevista;
import com.tecsup.smre.result.application.dto.response.ResultadoResponseDto;
import com.tecsup.smre.result.domain.port.in.ExportarHistorialAlumnoUseCase;
import com.tecsup.smre.result.domain.port.in.ExportarResultadoUseCase;
import com.tecsup.smre.result.domain.port.in.GetHistorialEntrevistasUseCase;
import com.tecsup.smre.result.domain.port.in.GetResultadoEntrevistaUseCase;
import com.tecsup.smre.result.domain.port.out.ResultadoRepositoryPort;
import com.tecsup.smre.student.domain.model.Alumno;
import com.tecsup.smre.student.domain.port.out.StudentRepositoryPort;
import com.tecsup.smre.user.domain.port.out.TutorPeriodoRepositoryPort;
import com.tecsup.smre.user.infrastructure.adapter.out.persistence.JpaTutorRepository;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

public class ResultadoService implements
        GetResultadoEntrevistaUseCase,
        GetHistorialEntrevistasUseCase,
        ExportarResultadoUseCase,
        ExportarHistorialAlumnoUseCase {

    // Mismo orden que EntrevistaService.getCriterios() — usado para nombrar cada respuesta en el export
    private static final String[] PREGUNTAS = {
            "Rendimiento académico",
            "Bienestar emocional",
            "Trabajo en equipo",
            "Comunicación efectiva",
            "Trabajo / Economía",
            "Estrés - estado emocional"
    };

    private final ResultadoRepositoryPort resultadoRepositoryPort;
    private final StudentRepositoryPort studentRepositoryPort;
    private final CarreraService carreraService;
    private final com.tecsup.smre.student.infrastructure.adapter.out.persistence.JpaAlumnoCarreraHistorialRepository carreraHistorialRepository;
    private final PeriodoAcademicoService periodoAcademicoService;
    private final AssignmentRepositoryPort assignmentRepositoryPort;
    private final JpaTutorRepository jpaTutorRepository;
    private final TutorPeriodoRepositoryPort tutorPeriodoRepositoryPort;

    public ResultadoService(ResultadoRepositoryPort resultadoRepositoryPort,
                            StudentRepositoryPort studentRepositoryPort,
                            CarreraService carreraService) {
        this(resultadoRepositoryPort, studentRepositoryPort, carreraService, null, null, null, null, null);
    }

    public ResultadoService(ResultadoRepositoryPort resultadoRepositoryPort,
                            StudentRepositoryPort studentRepositoryPort,
                            CarreraService carreraService,
                            com.tecsup.smre.student.infrastructure.adapter.out.persistence.JpaAlumnoCarreraHistorialRepository carreraHistorialRepository) {
        this(resultadoRepositoryPort, studentRepositoryPort, carreraService, carreraHistorialRepository, null, null, null, null);
    }

    public ResultadoService(ResultadoRepositoryPort resultadoRepositoryPort,
                            StudentRepositoryPort studentRepositoryPort,
                            CarreraService carreraService,
                            com.tecsup.smre.student.infrastructure.adapter.out.persistence.JpaAlumnoCarreraHistorialRepository carreraHistorialRepository,
                            PeriodoAcademicoService periodoAcademicoService,
                            AssignmentRepositoryPort assignmentRepositoryPort,
                            JpaTutorRepository jpaTutorRepository,
                            TutorPeriodoRepositoryPort tutorPeriodoRepositoryPort) {
        this.resultadoRepositoryPort = resultadoRepositoryPort;
        this.studentRepositoryPort = studentRepositoryPort;
        this.carreraService = carreraService;
        this.carreraHistorialRepository = carreraHistorialRepository;
        this.periodoAcademicoService = periodoAcademicoService != null ? periodoAcademicoService : new PeriodoAcademicoService();
        this.assignmentRepositoryPort = assignmentRepositoryPort;
        this.jpaTutorRepository = jpaTutorRepository;
        this.tutorPeriodoRepositoryPort = tutorPeriodoRepositoryPort;
    }

    @Override
    public ResultadoResponseDto getResultado(Long entrevistaId, Usuario solicitante) {
        Entrevista entrevista = resultadoRepositoryPort.findById(entrevistaId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No existe la entrevista con id: " + entrevistaId));

        Long alumnoId = parseLongSafe(entrevista.getAlumnoId());
        TutorAccessContext ctx = resolverAccesoTutor(solicitante, alumnoId);
        if (!ctx.esAdmin && !ctx.accesoPorPeriodoActivo && !esEntrevistaDelTutor(entrevista, ctx)) {
            throw new AccessDeniedException("No tienes acceso al historial de este alumno");
        }
        return toResponse(entrevista);
    }

    @Override
    public List<ResultadoResponseDto> getHistorial(Long alumnoId, Usuario solicitante) {
        TutorAccessContext ctx = resolverAccesoTutor(solicitante, alumnoId);
        List<Entrevista> entrevistas = resultadoRepositoryPort.findHistorialByAlumnoId(alumnoId);

        if (ctx.esAdmin || ctx.accesoPorPeriodoActivo) {
            return entrevistas.stream()
                    .map(this::toResponse)
                    .toList();
        }

        List<Entrevista> propias = entrevistas.stream()
                .filter(e -> esEntrevistaDelTutor(e, ctx))
                .toList();

        if (propias.isEmpty()) {
            throw new AccessDeniedException("No tienes acceso al historial de este alumno");
        }

        return propias.stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    public byte[] exportar(Long entrevistaId, Usuario solicitante) {
        if (solicitante == null || (solicitante.getRol() != Role.ADMIN && solicitante.getRol() != Role.ADMIN_TUTOR)) {
            throw new AccessDeniedException("No tienes permiso para exportar el resultado de la entrevista");
        }
        ResultadoResponseDto resultado = getResultado(entrevistaId, solicitante);

        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("Entrevista");

            // Estilos
            Font boldFont = workbook.createFont();
            boldFont.setBold(true);

            CellStyle headerStyle = workbook.createCellStyle();
            headerStyle.setFont(boldFont);
            headerStyle.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
            headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            headerStyle.setBorderBottom(BorderStyle.THIN);
            headerStyle.setBorderTop(BorderStyle.THIN);
            headerStyle.setBorderLeft(BorderStyle.THIN);
            headerStyle.setBorderRight(BorderStyle.THIN);

            CellStyle boldLabelStyle = workbook.createCellStyle();
            boldLabelStyle.setFont(boldFont);

            CellStyle sectionHeaderStyle = workbook.createCellStyle();
            Font sectionFont = workbook.createFont();
            sectionFont.setBold(true);
            sectionFont.setColor(IndexedColors.WHITE.getIndex());
            sectionHeaderStyle.setFont(sectionFont);
            sectionHeaderStyle.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());
            sectionHeaderStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);

            int rowIndex = 0;

            // Encabezado principal
            Row titleRow = sheet.createRow(rowIndex++);
            Cell titleCell = titleRow.createCell(0);
            titleCell.setCellValue("REPORTE DE ENTREVISTA - SMRE");
            titleCell.setCellStyle(sectionHeaderStyle);
            titleRow.createCell(1).setCellStyle(sectionHeaderStyle);

            rowIndex++; // Línea en blanco

            // Encabezados de tabla
            Row headerRow = sheet.createRow(rowIndex++);
            Cell h1 = headerRow.createCell(0);
            h1.setCellValue("Campo");
            h1.setCellStyle(headerStyle);
            Cell h2 = headerRow.createCell(1);
            h2.setCellValue("Valor");
            h2.setCellStyle(headerStyle);

            // Datos del alumno y entrevista
            addRow(sheet, rowIndex++, boldLabelStyle, "ID Alumno", resultado.getAlumnoId() != null ? resultado.getAlumnoId().toString() : "");
            addRow(sheet, rowIndex++, boldLabelStyle, "Nombre del Alumno", resultado.getAlumnoNombre() + " " + resultado.getAlumnoApellido());
            addRow(sheet, rowIndex++, boldLabelStyle, "Tutor", resultado.getTutorNombre() != null ? resultado.getTutorNombre() : "");
            addRow(sheet, rowIndex++, boldLabelStyle, "Fecha", resultado.getFecha() != null ? resultado.getFecha().toString() : "");
            addRow(sheet, rowIndex++, boldLabelStyle, "Puntaje Total", resultado.getPuntajeTotal() != null ? resultado.getPuntajeTotal().toString() : "0");
            addRow(sheet, rowIndex++, boldLabelStyle, "Nivel de Riesgo", resultado.getNivelRiesgo() != null ? resultado.getNivelRiesgo() : "");
            addRow(sheet, rowIndex++, boldLabelStyle, "Recomendación", resultado.getRecomendacion() != null ? resultado.getRecomendacion() : "");
            addRow(sheet, rowIndex++, boldLabelStyle, "Observaciones", resultado.getObservaciones() != null ? resultado.getObservaciones() : "");

            rowIndex++; // Línea en blanco

            // Sección: Respuestas por Criterio
            Row secRow = sheet.createRow(rowIndex++);
            Cell secCell1 = secRow.createCell(0);
            secCell1.setCellValue("Criterio");
            secCell1.setCellStyle(headerStyle);
            Cell secCell2 = secRow.createCell(1);
            secCell2.setCellValue("Nivel Evaluado");
            secCell2.setCellStyle(headerStyle);

            if (resultado.getRespuestas() != null) {
                List<String> respuestas = resultado.getRespuestas();
                for (int i = 0; i < respuestas.size() && i < PREGUNTAS.length; i++) {
                    Row r = sheet.createRow(rowIndex++);
                    r.createCell(0).setCellValue(PREGUNTAS[i]);
                    r.createCell(1).setCellValue(respuestas.get(i));
                }
            }

            sheet.autoSizeColumn(0);
            sheet.autoSizeColumn(1);

            workbook.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new RuntimeException("Error al generar el archivo Excel", e);
        }
    }

    @Override
    public byte[] exportarHistorialAlumno(Long alumnoId, Usuario solicitante) {
        if (solicitante == null || (solicitante.getRol() != Role.ADMIN && solicitante.getRol() != Role.ADMIN_TUTOR)) {
            throw new AccessDeniedException("No tienes permiso para exportar el historial de entrevistas");
        }

        Alumno alumno = studentRepositoryPort.findById(alumnoId)
                .orElseThrow(() -> new ResourceNotFoundException("No se encontró el alumno con id: " + alumnoId));

        List<Entrevista> entrevistas = resultadoRepositoryPort.findHistorialByAlumnoId(alumnoId);

        // Ordenadas cronológicamente por fecha ascendente
        List<Entrevista> ordenadas = entrevistas.stream()
                .sorted(Comparator.comparing(Entrevista::getFecha, Comparator.nullsLast(Comparator.naturalOrder())))
                .toList();

        int duracionEsperada = carreraService.obtenerDuracionPorCarrera(alumno.getCarrera());
        int totalRealizadas = ordenadas.size();
        double porcentaje = duracionEsperada > 0 ? ((double) totalRealizadas / duracionEsperada) * 100.0 : 0.0;
        String porcentajeStr = String.format("%.1f%%", Math.min(porcentaje, 100.0));

        // Obtener historial de carreras anteriores
        List<com.tecsup.smre.student.infrastructure.adapter.out.persistence.AlumnoCarreraHistorialEntity> historialCarreras =
                carreraHistorialRepository != null ? carreraHistorialRepository.findByAlumnoIdOrderByFechaRegistroAsc(alumnoId) : List.of();

        String carrerasAnterioresDetalle = "Ninguna (permanece en su carrera actual)";
        if (!historialCarreras.isEmpty()) {
            // Filtrar carreras previas diferentes a la actual
            List<String> previas = new ArrayList<>();
            for (var h : historialCarreras) {
                if (h.getCarreraAnterior() != null && !h.getCarreraAnterior().isBlank()
                        && !h.getCarreraAnterior().equalsIgnoreCase(alumno.getCarrera())) {
                    previas.add(h.getCarreraAnterior() + " (Ciclo " + h.getCiclo() + ")");
                } else if (!h.getCarrera().equalsIgnoreCase(alumno.getCarrera())) {
                    previas.add(h.getCarrera() + " (Ciclo " + h.getCiclo() + ")");
                }
            }
            if (!previas.isEmpty()) {
                carrerasAnterioresDetalle = String.join(", ", previas.stream().distinct().toList());
            }
        }

        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Font boldFont = workbook.createFont();
            boldFont.setBold(true);

            CellStyle titleStyle = workbook.createCellStyle();
            Font titleFont = workbook.createFont();
            titleFont.setBold(true);
            titleFont.setFontHeightInPoints((short) 13);
            titleFont.setColor(IndexedColors.WHITE.getIndex());
            titleStyle.setFont(titleFont);
            titleStyle.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());
            titleStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);

            CellStyle metaLabelStyle = workbook.createCellStyle();
            metaLabelStyle.setFont(boldFont);

            CellStyle tableHeaderStyle = workbook.createCellStyle();
            tableHeaderStyle.setFont(boldFont);
            tableHeaderStyle.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
            tableHeaderStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            tableHeaderStyle.setBorderTop(BorderStyle.THIN);
            tableHeaderStyle.setBorderBottom(BorderStyle.THIN);
            tableHeaderStyle.setBorderLeft(BorderStyle.THIN);
            tableHeaderStyle.setBorderRight(BorderStyle.THIN);

            CellStyle cellStyle = workbook.createCellStyle();
            cellStyle.setBorderTop(BorderStyle.THIN);
            cellStyle.setBorderBottom(BorderStyle.THIN);
            cellStyle.setBorderLeft(BorderStyle.THIN);
            cellStyle.setBorderRight(BorderStyle.THIN);

            CellStyle noRealizadaStyle = workbook.createCellStyle();
            noRealizadaStyle.cloneStyleFrom(cellStyle);
            Font italicFont = workbook.createFont();
            italicFont.setColor(IndexedColors.GREY_50_PERCENT.getIndex());
            italicFont.setItalic(true);
            noRealizadaStyle.setFont(italicFont);

            // ==========================================
            // HOJA 1: RESUMEN DEL ALUMNO (Punto 9)
            // ==========================================
            Sheet sheet1 = workbook.createSheet("Resumen del Alumno");
            int r1 = 0;

            Row titleRow1 = sheet1.createRow(r1++);
            Cell tCell1 = titleRow1.createCell(0);
            tCell1.setCellValue("RESUMEN DEL ALUMNO - SMRE");
            tCell1.setCellStyle(titleStyle);
            r1++; // Espacio

            addRow(sheet1, r1++, metaLabelStyle, "Nombre del Alumno", alumno.getNombre() + " " + alumno.getApellido());
            addRow(sheet1, r1++, metaLabelStyle, "Código del Alumno", alumno.getCodigo());
            addRow(sheet1, r1++, metaLabelStyle, "Carrera Actual", alumno.getCarrera() != null ? alumno.getCarrera() : "No especificada");
            addRow(sheet1, r1++, metaLabelStyle, "Carreras Anteriores (con ciclos)", carrerasAnterioresDetalle);
            addRow(sheet1, r1++, metaLabelStyle, "Duración de la Carrera (Ciclos)", String.valueOf(duracionEsperada));
            addRow(sheet1, r1++, metaLabelStyle, "Entrevistas Realizadas", String.valueOf(totalRealizadas));
            addRow(sheet1, r1++, metaLabelStyle, "Entrevistas Esperadas", String.valueOf(duracionEsperada));
            addRow(sheet1, r1++, metaLabelStyle, "Porcentaje de Entrevistas Realizadas", porcentajeStr + " (" + totalRealizadas + " de " + duracionEsperada + ")");

            sheet1.autoSizeColumn(0);
            sheet1.autoSizeColumn(1);

            // ==========================================
            // HOJA 2: ENTREVISTAS POR CICLO (Punto 9)
            // ==========================================
            Sheet sheet2 = workbook.createSheet("Entrevistas");
            int r2 = 0;

            Row titleRow2 = sheet2.createRow(r2++);
            Cell tCell2 = titleRow2.createCell(0);
            tCell2.setCellValue("DETALLE DE ENTREVISTAS POR CICLO DE LA CARRERA");
            tCell2.setCellStyle(titleStyle);
            r2++; // Espacio

            String[] headers = {
                    "Ciclo", "Carrera en ese ciclo", "Tutor y grupo",
                    "Id de la entrevista", "Fecha de la entrevista", "Estado", "Resultado de la entrevista"
            };

            Row headerRow2 = sheet2.createRow(r2++);
            for (int col = 0; col < headers.length; col++) {
                Cell c = headerRow2.createCell(col);
                c.setCellValue(headers[col]);
                c.setCellStyle(tableHeaderStyle);
            }

            DateTimeFormatter dtf = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
            int totalCiclosFilas = Math.max(duracionEsperada, Math.max(ordenadas.size(), 1));

            for (int i = 1; i <= totalCiclosFilas; i++) {
                Row row = sheet2.createRow(r2++);
                int col = 0;
                String cicloLabel = "Ciclo " + i;

                if (i <= ordenadas.size()) {
                    Entrevista e = ordenadas.get(i - 1);

                    // Col 0: Ciclo
                    Cell c0 = row.createCell(col++);
                    c0.setCellValue(cicloLabel);
                    c0.setCellStyle(cellStyle);

                    // Col 1: Carrera en ese ciclo
                    Cell c1 = row.createCell(col++);
                    String carreraEnCiclo = alumno.getCarrera();
                    if (!historialCarreras.isEmpty()) {
                        for (var h : historialCarreras) {
                            if (h.getCiclo() != null && h.getCiclo().contains(String.valueOf(i))) {
                                carreraEnCiclo = h.getCarrera();
                                break;
                            }
                        }
                    }
                    c1.setCellValue(carreraEnCiclo != null ? carreraEnCiclo : "—");
                    c1.setCellStyle(cellStyle);

                    // Col 2: Tutor y grupo
                    Cell c2 = row.createCell(col++);
                    String tutorGrupo = (e.getTutorNombre() != null ? e.getTutorNombre() : "—")
                            + " (" + (alumno.getGrupo() != null ? alumno.getGrupo() : "—") + ")";
                    c2.setCellValue(tutorGrupo);
                    c2.setCellStyle(cellStyle);

                    // Col 3: Id de la entrevista
                    Cell c3 = row.createCell(col++);
                    c3.setCellValue(e.getId() != null ? String.valueOf(e.getId()) : "");
                    c3.setCellStyle(cellStyle);

                    // Col 4: Fecha de la entrevista
                    Cell c4 = row.createCell(col++);
                    c4.setCellValue(e.getFecha() != null ? e.getFecha().format(dtf) : "");
                    c4.setCellStyle(cellStyle);

                    // Col 5: Estado
                    Cell c5 = row.createCell(col++);
                    c5.setCellValue("Realizada");
                    c5.setCellStyle(cellStyle);

                    // Col 6: Resultado de la entrevista
                    Cell c6 = row.createCell(col++);
                    String resStr = (e.getNivelRiesgo() != null ? e.getNivelRiesgo().name() : "")
                            + (e.getPuntajeTotal() > 0 ? " (" + e.getPuntajeTotal() + " pts)" : "")
                            + (e.getRecomendacion() != null ? " - " + e.getRecomendacion() : "");
                    c6.setCellValue(resStr.trim());
                    c6.setCellStyle(cellStyle);
                } else {
                    // Entrevista no realizada
                    // Col 0: Ciclo
                    Cell c0 = row.createCell(col++);
                    c0.setCellValue(cicloLabel);
                    c0.setCellStyle(cellStyle);

                    // Col 1: Carrera en ese ciclo
                    Cell c1 = row.createCell(col++);
                    c1.setCellValue(alumno.getCarrera() != null ? alumno.getCarrera() : "—");
                    c1.setCellStyle(cellStyle);

                    // Col 2: Tutor y grupo
                    Cell c2 = row.createCell(col++);
                    c2.setCellValue("— (" + (alumno.getGrupo() != null ? alumno.getGrupo() : "—") + ")");
                    c2.setCellStyle(cellStyle);

                    // Col 3: Id de la entrevista (vacío)
                    Cell c3 = row.createCell(col++);
                    c3.setCellValue("");
                    c3.setCellStyle(noRealizadaStyle);

                    // Col 4: Fecha de la entrevista (vacía)
                    Cell c4 = row.createCell(col++);
                    c4.setCellValue("");
                    c4.setCellStyle(noRealizadaStyle);

                    // Col 5: Estado
                    Cell c5 = row.createCell(col++);
                    c5.setCellValue("No realizada");
                    c5.setCellStyle(noRealizadaStyle);

                    // Col 6: Resultado de la entrevista (vacío)
                    Cell c6 = row.createCell(col++);
                    c6.setCellValue("");
                    c6.setCellStyle(noRealizadaStyle);
                }
            }

            for (int col = 0; col < headers.length; col++) {
                sheet2.autoSizeColumn(col);
            }

            workbook.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new RuntimeException("Error al generar el archivo Excel de historial de alumno", e);
        }
    }

    private void addRow(Sheet sheet, int rowIndex, CellStyle labelStyle, String label, String value) {
        Row row = sheet.createRow(rowIndex);
        Cell labelCell = row.createCell(0);
        labelCell.setCellValue(label);
        labelCell.setCellStyle(labelStyle);
        Cell valueCell = row.createCell(1);
        valueCell.setCellValue(value);
    }

    private TutorAccessContext resolverAccesoTutor(Usuario solicitante, Long alumnoId) {
        if (solicitante == null) {
            throw new AccessDeniedException("No tienes acceso al historial de este alumno");
        }
        boolean esAdmin = solicitante.getRol() == Role.ADMIN || solicitante.getRol() == Role.ADMIN_TUTOR;
        if (esAdmin) {
            return new TutorAccessContext(true, true, solicitante.getId(), null);
        }
        if (solicitante.getRol() != Role.TUTOR) {
            throw new AccessDeniedException("No tienes acceso al historial de este alumno");
        }

        Long usuarioId = solicitante.getId();
        Long tutorEntityId = null;
        if (jpaTutorRepository != null && solicitante.getEmail() != null) {
            tutorEntityId = jpaTutorRepository.findAll().stream()
                    .filter(t -> t.getEmail() != null && t.getEmail().equalsIgnoreCase(solicitante.getEmail()))
                    .map(t -> t.getId())
                    .findFirst()
                    .orElse(null);
        }

        boolean habilitadoPeriodoActivo = true;
        if (tutorPeriodoRepositoryPort != null && tutorEntityId != null) {
            String periodoActivo = periodoAcademicoService.getPeriodoActivo();
            habilitadoPeriodoActivo = tutorPeriodoRepositoryPort.findByTutorId(tutorEntityId).stream()
                    .anyMatch(tp -> tp.isHabilitado() && periodoAcademicoService.sonEquivalentes(tp.getPeriodo(), periodoActivo));
        }

        boolean accesoPorPeriodoActivo = false;
        if (habilitadoPeriodoActivo && alumnoId != null && studentRepositoryPort != null && assignmentRepositoryPort != null) {
            Alumno alumno = studentRepositoryPort.findById(alumnoId).orElse(null);
            if (alumno != null) {
                final Long uId = usuarioId;
                final Long tId = tutorEntityId;
                List<Assignment> asignacionesTutor = assignmentRepositoryPort.findAll().stream()
                        .filter(asg -> esMismoTutorId(asg.getTutorId(), uId, tId))
                        .toList();
                accesoPorPeriodoActivo = periodoAcademicoService.alumnoEsVisibleParaTutor(
                        alumno, asignacionesTutor, uId, tId);
            }
        }

        return new TutorAccessContext(false, accesoPorPeriodoActivo, usuarioId, tutorEntityId);
    }

    private boolean esEntrevistaDelTutor(Entrevista e, TutorAccessContext ctx) {
        if (e == null || e.getTutorId() == null) return false;
        Long eTutorId = parseLongSafe(e.getTutorId());
        return esMismoTutorId(eTutorId, ctx.usuarioId, ctx.tutorEntityId);
    }

    private boolean esMismoTutorId(Long idEnRegistro, Long usuarioId, Long tutorEntityId) {
        if (idEnRegistro == null) return false;
        return (usuarioId != null && idEnRegistro.equals(usuarioId))
                || (tutorEntityId != null && idEnRegistro.equals(tutorEntityId));
    }

    private Long parseLongSafe(String val) {
        if (val == null || val.isBlank()) return null;
        try {
            return Long.parseLong(val.trim());
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private record TutorAccessContext(boolean esAdmin, boolean accesoPorPeriodoActivo, Long usuarioId, Long tutorEntityId) {}

    private ResultadoResponseDto toResponse(Entrevista entrevista) {
        return ResultadoResponseDto.builder()
                .entrevistaId(entrevista.getId())
                .alumnoId(entrevista.getAlumnoId() != null ? Long.valueOf(entrevista.getAlumnoId()) : null)
                .alumnoNombre(entrevista.getAlumnoNombre())
                .alumnoApellido(entrevista.getAlumnoApellido())
                .tutorNombre(entrevista.getTutorNombre())
                .puntajeTotal(entrevista.getPuntajeTotal())
                .nivelRiesgo(entrevista.getNivelRiesgo() != null ? entrevista.getNivelRiesgo().name() : null)
                .recomendacion(entrevista.getRecomendacion())
                .observaciones(entrevista.getObservaciones())
                .fecha(entrevista.getFecha())
                .respuestas(entrevista.getRespuestas() != null
                        ? Arrays.asList(entrevista.getRespuestas().split(","))
                        : List.of())
                .build();
    }
}
