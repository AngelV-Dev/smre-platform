package com.tecsup.smre.result.domain.service;

import com.tecsup.smre.assignment.domain.model.Assignment;
import com.tecsup.smre.assignment.domain.port.out.AssignmentRepositoryPort;
import com.tecsup.smre.auth.domain.model.Role;
import com.tecsup.smre.auth.domain.model.Usuario;
import com.tecsup.smre.career.domain.service.CarreraService;
import com.tecsup.smre.common.excel.ExcelStyleHelper;
import com.tecsup.smre.common.excel.ExcelStyleHelper.Styles;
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
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.LocalDateTime;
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

        try (XSSFWorkbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Styles s = new Styles(workbook);
            Sheet sheet = workbook.createSheet("Entrevista");

            String nombreCompleto = ((resultado.getAlumnoNombre() != null ? resultado.getAlumnoNombre() : "") + " " +
                    (resultado.getAlumnoApellido() != null ? resultado.getAlumnoApellido() : "")).trim();
            String periodoStr = resultado.getFecha() != null
                    ? periodoAcademicoService.calcularPeriodo(resultado.getFecha().toLocalDate())
                    : periodoAcademicoService.getPeriodoActivo();
            String fechaGenStr = LocalDateTime.now().format(ExcelStyleHelper.FECHA_FMT);
            String subtitulo = "Alumno: " + nombreCompleto + "   |   Periodo: " + periodoStr + "   |   Generado: " + fechaGenStr;

            int rowIndex = ExcelStyleHelper.crearEncabezadoInstitucional(
                    sheet, s, "REPORTE DE ENTREVISTA - SMRE", subtitulo, 2);

            Row headerRow = sheet.createRow(rowIndex++);
            headerRow.setHeightInPoints(22);
            Cell h1 = headerRow.createCell(0);
            h1.setCellValue("Campo");
            h1.setCellStyle(s.tableHeader);
            Cell h2 = headerRow.createCell(1);
            h2.setCellValue("Valor");
            h2.setCellStyle(s.tableHeader);

            String fechaEntrevistaStr = resultado.getFecha() != null
                    ? resultado.getFecha().format(ExcelStyleHelper.FECHA_FMT)
                    : "-";

            int filaDatos = 0;
            addStyledRow(sheet, rowIndex++, filaDatos++ % 2 == 1, s, "ID Alumno",
                    resultado.getAlumnoId() != null ? resultado.getAlumnoId().toString() : "", s.cell);
            addStyledRow(sheet, rowIndex++, filaDatos++ % 2 == 1, s, "Nombre del Alumno", nombreCompleto, s.cell);
            addStyledRow(sheet, rowIndex++, filaDatos++ % 2 == 1, s, "Tutor",
                    resultado.getTutorNombre() != null ? resultado.getTutorNombre() : "", s.cell);
            addStyledRow(sheet, rowIndex++, filaDatos++ % 2 == 1, s, "Fecha", fechaEntrevistaStr, s.cellCenter);
            addStyledRow(sheet, rowIndex++, filaDatos++ % 2 == 1, s, "Puntaje Total",
                    resultado.getPuntajeTotal() != null ? resultado.getPuntajeTotal().toString() : "0", s.cellCenter);

            boolean altRiesgo = filaDatos++ % 2 == 1;
            CellStyle riesgoStyle = s.estiloRiesgo(resultado.getNivelRiesgo(), altRiesgo ? s.cellCenterAlt : s.cellCenter);
            addStyledRow(sheet, rowIndex++, altRiesgo, s, "Nivel de Riesgo",
                    resultado.getNivelRiesgo() != null ? resultado.getNivelRiesgo() : "", riesgoStyle);

            boolean altRec = filaDatos++ % 2 == 1;
            addStyledRow(sheet, rowIndex++, altRec, s, "Recomendación",
                    resultado.getRecomendacion() != null ? resultado.getRecomendacion() : "", altRec ? s.cellWrapAlt : s.cellWrap);
            boolean altObs = filaDatos++ % 2 == 1;
            addStyledRow(sheet, rowIndex++, altObs, s, "Observaciones",
                    resultado.getObservaciones() != null ? resultado.getObservaciones() : "", altObs ? s.cellWrapAlt : s.cellWrap);

            rowIndex++; // Línea en blanco

            List<String> respuestas = resultado.getRespuestas();
            boolean tieneRespuestas = respuestas != null && respuestas.stream().anyMatch(r -> r != null && !r.isBlank());

            if (tieneRespuestas) {
                Row secRow = sheet.createRow(rowIndex++);
                secRow.setHeightInPoints(22);
                Cell secCell1 = secRow.createCell(0);
                secCell1.setCellValue("Criterio");
                secCell1.setCellStyle(s.tableHeader);
                Cell secCell2 = secRow.createCell(1);
                secCell2.setCellValue("Nivel Evaluado");
                secCell2.setCellStyle(s.tableHeader);

                for (int i = 0; i < respuestas.size() && i < PREGUNTAS.length; i++) {
                    boolean alt = i % 2 == 1;
                    Row r = sheet.createRow(rowIndex++);
                    Cell c0 = r.createCell(0);
                    c0.setCellValue(PREGUNTAS[i]);
                    c0.setCellStyle(alt ? s.cellAlt : s.cell);

                    String val = respuestas.get(i) != null ? respuestas.get(i).trim() : "";
                    Cell c1 = r.createCell(1);
                    c1.setCellValue(val);
                    c1.setCellStyle(s.estiloRiesgo(val, alt ? s.cellCenterAlt : s.cellCenter));
                }
            } else {
                Row sinRespRow = sheet.createRow(rowIndex);
                sinRespRow.setHeightInPoints(22);
                Cell c0 = sinRespRow.createCell(0);
                c0.setCellValue("Sin respuestas individuales registradas (entrevista anterior a la actualización)");
                c0.setCellStyle(s.italicMuted);
                Cell c1 = sinRespRow.createCell(1);
                c1.setCellStyle(s.italicMuted);
                sheet.addMergedRegion(new CellRangeAddress(rowIndex, rowIndex, 0, 1));
            }

            ExcelStyleHelper.ajustarColumnasAuto(sheet, 2, 26, 58);
            ExcelStyleHelper.configurarPaginaYFooter(sheet, false);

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

        try (XSSFWorkbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Styles s = new Styles(workbook);
            String nombreAlumno = ((alumno.getNombre() != null ? alumno.getNombre() : "") + " " +
                    (alumno.getApellido() != null ? alumno.getApellido() : "")).trim();
            String periodoAlumno = (alumno.getSemestre() != null && !alumno.getSemestre().isBlank())
                    ? periodoAcademicoService.normalizar(alumno.getSemestre())
                    : periodoAcademicoService.getPeriodoActivo();
            String fechaGenStr = LocalDateTime.now().format(ExcelStyleHelper.FECHA_FMT);
            String subtitulo = "Alumno: " + nombreAlumno + "   |   Periodo: " + periodoAlumno + "   |   Generado: " + fechaGenStr;

            // ==========================================
            // HOJA 1: RESUMEN DEL ALUMNO (Punto 9)
            // ==========================================
            Sheet sheet1 = workbook.createSheet("Resumen del Alumno");
            int r1 = ExcelStyleHelper.crearEncabezadoInstitucional(
                    sheet1, s, "RESUMEN DEL ALUMNO - SMRE", subtitulo, 2);

            Row hdr1 = sheet1.createRow(r1++);
            hdr1.setHeightInPoints(22);
            Cell h1a = hdr1.createCell(0);
            h1a.setCellValue("Campo");
            h1a.setCellStyle(s.tableHeader);
            Cell h1b = hdr1.createCell(1);
            h1b.setCellValue("Detalle");
            h1b.setCellStyle(s.tableHeader);

            int f1 = 0;
            addStyledRow(sheet1, r1++, f1++ % 2 == 1, s, "Nombre del Alumno", nombreAlumno, s.cell);
            addStyledRow(sheet1, r1++, f1++ % 2 == 1, s, "Código del Alumno", alumno.getCodigo() != null ? alumno.getCodigo() : "", s.cell);
            addStyledRow(sheet1, r1++, f1++ % 2 == 1, s, "Carrera Actual", alumno.getCarrera() != null ? alumno.getCarrera() : "No especificada", s.cell);
            boolean altHist = f1++ % 2 == 1;
            addStyledRow(sheet1, r1++, altHist, s, "Carreras Anteriores (con ciclos)", carrerasAnterioresDetalle, altHist ? s.cellWrapAlt : s.cellWrap);
            addStyledRow(sheet1, r1++, f1++ % 2 == 1, s, "Duración de la Carrera (Ciclos)", String.valueOf(duracionEsperada), s.cellCenter);
            addStyledRow(sheet1, r1++, f1++ % 2 == 1, s, "Entrevistas Realizadas", String.valueOf(totalRealizadas), s.cellCenter);
            addStyledRow(sheet1, r1++, f1++ % 2 == 1, s, "Entrevistas Esperadas", String.valueOf(duracionEsperada), s.cellCenter);
            addStyledRow(sheet1, r1++, f1++ % 2 == 1, s, "Porcentaje de Entrevistas Realizadas", porcentajeStr + " (" + totalRealizadas + " de " + duracionEsperada + ")", s.cellCenter);

            ExcelStyleHelper.ajustarColumnasAuto(sheet1, 2, 28, 56);
            ExcelStyleHelper.configurarPaginaYFooter(sheet1, false);

            // ==========================================
            // HOJA 2: ENTREVISTAS POR CICLO (Punto 9)
            // ==========================================
            Sheet sheet2 = workbook.createSheet("Entrevistas");
            String[] headers = {
                    "Ciclo", "Carrera en ese ciclo", "Tutor y grupo",
                    "Id de la entrevista", "Fecha de la entrevista", "Estado", "Resultado de la entrevista"
            };
            int r2 = ExcelStyleHelper.crearEncabezadoInstitucional(
                    sheet2, s, "DETALLE DE ENTREVISTAS POR CICLO DE LA CARRERA", subtitulo, headers.length);

            int headerRowIdx = r2;
            Row headerRow2 = sheet2.createRow(r2++);
            headerRow2.setHeightInPoints(22);
            for (int col = 0; col < headers.length; col++) {
                Cell c = headerRow2.createCell(col);
                c.setCellValue(headers[col]);
                c.setCellStyle(s.tableHeader);
            }

            int totalCiclosFilas = Math.max(duracionEsperada, Math.max(ordenadas.size(), 1));

            for (int i = 1; i <= totalCiclosFilas; i++) {
                Row row = sheet2.createRow(r2++);
                boolean alt = (i - 1) % 2 == 1;
                CellStyle base = alt ? s.cellAlt : s.cell;
                CellStyle baseCenter = alt ? s.cellCenterAlt : s.cellCenter;
                CellStyle baseWrap = alt ? s.cellWrapAlt : s.cellWrap;
                int col = 0;
                String cicloLabel = "Ciclo " + i;

                if (i <= ordenadas.size()) {
                    Entrevista e = ordenadas.get(i - 1);

                    Cell c0 = row.createCell(col++);
                    c0.setCellValue(cicloLabel);
                    c0.setCellStyle(baseCenter);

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
                    c1.setCellStyle(base);

                    Cell c2 = row.createCell(col++);
                    String tutorGrupo = (e.getTutorNombre() != null ? e.getTutorNombre() : "—")
                            + " (" + (alumno.getGrupo() != null ? alumno.getGrupo() : "—") + ")";
                    c2.setCellValue(tutorGrupo);
                    c2.setCellStyle(base);

                    Cell c3 = row.createCell(col++);
                    c3.setCellValue(e.getId() != null ? String.valueOf(e.getId()) : "");
                    c3.setCellStyle(baseCenter);

                    Cell c4 = row.createCell(col++);
                    c4.setCellValue(e.getFecha() != null ? e.getFecha().format(ExcelStyleHelper.FECHA_FMT) : "-");
                    c4.setCellStyle(baseCenter);

                    Cell c5 = row.createCell(col++);
                    c5.setCellValue("Realizada");
                    c5.setCellStyle(baseCenter);

                    Cell c6 = row.createCell(col++);
                    String nivel = e.getNivelRiesgo() != null ? e.getNivelRiesgo().name() : "";
                    String resStr = nivel
                            + (e.getPuntajeTotal() > 0 ? " (" + e.getPuntajeTotal() + " pts)" : "")
                            + (e.getRecomendacion() != null ? " - " + e.getRecomendacion() : "");
                    c6.setCellValue(resStr.trim());
                    c6.setCellStyle(s.estiloRiesgo(nivel, baseWrap));
                } else {
                    Cell c0 = row.createCell(col++);
                    c0.setCellValue(cicloLabel);
                    c0.setCellStyle(baseCenter);

                    Cell c1 = row.createCell(col++);
                    c1.setCellValue(alumno.getCarrera() != null ? alumno.getCarrera() : "—");
                    c1.setCellStyle(base);

                    Cell c2 = row.createCell(col++);
                    c2.setCellValue("— (" + (alumno.getGrupo() != null ? alumno.getGrupo() : "—") + ")");
                    c2.setCellStyle(base);

                    Cell c3 = row.createCell(col++);
                    c3.setCellValue("");
                    c3.setCellStyle(s.italicMuted);

                    Cell c4 = row.createCell(col++);
                    c4.setCellValue("");
                    c4.setCellStyle(s.italicMuted);

                    Cell c5 = row.createCell(col++);
                    c5.setCellValue("No realizada");
                    c5.setCellStyle(s.italicMuted);

                    Cell c6 = row.createCell(col++);
                    c6.setCellValue("");
                    c6.setCellStyle(s.italicMuted);
                }
            }

            sheet2.createFreezePane(0, headerRowIdx + 1);
            ExcelStyleHelper.ajustarColumnasAuto(sheet2, headers.length, 14, 46);
            ExcelStyleHelper.configurarPaginaYFooter(sheet2, false);

            workbook.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new RuntimeException("Error al generar el archivo Excel de historial de alumno", e);
        }
    }

    private void addStyledRow(Sheet sheet, int rowIndex, boolean alt, Styles s, String label, String value, CellStyle customValStyle) {
        Row row = sheet.createRow(rowIndex);
        Cell labelCell = row.createCell(0);
        labelCell.setCellValue(label);
        labelCell.setCellStyle(alt ? s.boldAlt : s.bold);

        Cell valueCell = row.createCell(1);
        valueCell.setCellValue(value != null ? value : "");
        if (customValStyle == s.cell && alt) {
            valueCell.setCellStyle(s.cellAlt);
        } else if (customValStyle == s.cellCenter && alt) {
            valueCell.setCellStyle(s.cellCenterAlt);
        } else {
            valueCell.setCellStyle(customValStyle);
        }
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
