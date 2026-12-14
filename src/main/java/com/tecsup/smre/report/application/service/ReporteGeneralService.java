package com.tecsup.smre.report.application.service;

import com.tecsup.smre.assignment.domain.model.Assignment;
import com.tecsup.smre.assignment.domain.port.out.AssignmentRepositoryPort;
import com.tecsup.smre.auth.domain.model.Role;
import com.tecsup.smre.auth.domain.model.Usuario;
import com.tecsup.smre.auth.infrastructure.adapter.out.persistence.JpaUsuarioRepository;
import com.tecsup.smre.auth.infrastructure.adapter.out.persistence.UsuarioEntity;
import com.tecsup.smre.career.application.dto.response.CarreraResponseDto;
import com.tecsup.smre.career.domain.service.CarreraService;
import com.tecsup.smre.common.service.PeriodoAcademicoService;
import com.tecsup.smre.exception.BadRequestException;
import com.tecsup.smre.interview.infrastructure.adapter.out.EntrevistaEntity;
import com.tecsup.smre.interview.infrastructure.adapter.out.EntrevistaJpaRepository;
import com.tecsup.smre.report.application.dto.response.ReporteGeneralData;
import com.tecsup.smre.report.application.dto.response.ReporteGeneralData.*;
import com.tecsup.smre.report.domain.model.ReporteDescargaLog;
import com.tecsup.smre.report.domain.port.in.GenerarReporteGeneralUseCase;
import com.tecsup.smre.report.domain.port.out.ReporteDescargaLogRepositoryPort;
import com.tecsup.smre.report.infrastructure.adapter.out.excel.ReporteGeneralExcelExporter;
import com.tecsup.smre.student.domain.model.Alumno;
import com.tecsup.smre.student.domain.model.EstadoAlumno;
import com.tecsup.smre.student.domain.port.out.StudentRepositoryPort;
import com.tecsup.smre.user.domain.model.Tutor;
import com.tecsup.smre.user.domain.model.TutorPeriodo;
import com.tecsup.smre.user.domain.port.out.TutorPeriodoRepositoryPort;
import com.tecsup.smre.user.domain.port.out.TutorRepositoryPort;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class ReporteGeneralService implements GenerarReporteGeneralUseCase {

    private static final String SIN_TUTOR_KEY = "SIN_TUTOR";
    private static final String SIN_TUTOR_LABEL = "Sin tutor asignado";

    private final StudentRepositoryPort studentRepositoryPort;
    private final EntrevistaJpaRepository entrevistaJpaRepository;
    private final AssignmentRepositoryPort assignmentRepositoryPort;
    private final TutorRepositoryPort tutorRepositoryPort;
    private final JpaUsuarioRepository jpaUsuarioRepository;
    private final TutorPeriodoRepositoryPort tutorPeriodoRepositoryPort;
    private final CarreraService carreraService;
    private final PeriodoAcademicoService periodoAcademicoService;
    private final ReporteDescargaLogRepositoryPort reporteDescargaLogRepositoryPort;
    private final ReporteGeneralExcelExporter excelExporter;

    @Autowired
    public ReporteGeneralService(StudentRepositoryPort studentRepositoryPort,
                                 EntrevistaJpaRepository entrevistaJpaRepository,
                                 AssignmentRepositoryPort assignmentRepositoryPort,
                                 TutorRepositoryPort tutorRepositoryPort,
                                 @Autowired(required = false) JpaUsuarioRepository jpaUsuarioRepository,
                                 @Autowired(required = false) TutorPeriodoRepositoryPort tutorPeriodoRepositoryPort,
                                 @Autowired(required = false) CarreraService carreraService,
                                 @Autowired(required = false) PeriodoAcademicoService periodoAcademicoService,
                                 @Autowired(required = false) ReporteDescargaLogRepositoryPort reporteDescargaLogRepositoryPort,
                                 @Autowired(required = false) ReporteGeneralExcelExporter excelExporter) {
        this.studentRepositoryPort = studentRepositoryPort;
        this.entrevistaJpaRepository = entrevistaJpaRepository;
        this.assignmentRepositoryPort = assignmentRepositoryPort;
        this.tutorRepositoryPort = tutorRepositoryPort;
        this.jpaUsuarioRepository = jpaUsuarioRepository;
        this.tutorPeriodoRepositoryPort = tutorPeriodoRepositoryPort;
        this.carreraService = carreraService;
        this.periodoAcademicoService = periodoAcademicoService != null ? periodoAcademicoService : new PeriodoAcademicoService();
        this.reporteDescargaLogRepositoryPort = reporteDescargaLogRepositoryPort;
        this.excelExporter = excelExporter != null ? excelExporter : new ReporteGeneralExcelExporter();
    }

    @Override
    public List<String> listarPeriodosDisponibles() {
        Set<String> periodos = new HashSet<>();
        periodos.add(periodoAcademicoService.normalizar(periodoAcademicoService.getPeriodoActivo()));

        for (Assignment a : assignmentRepositoryPort.findAll()) {
            String norm = periodoAcademicoService.normalizar(a.getPeriodo());
            if (norm.matches("^\\d{4}-I{1,2}$")) {
                periodos.add(norm);
            }
        }
        if (tutorPeriodoRepositoryPort != null) {
            for (TutorPeriodo tp : tutorPeriodoRepositoryPort.findAll()) {
                String norm = periodoAcademicoService.normalizar(tp.getPeriodo());
                if (norm.matches("^\\d{4}-I{1,2}$")) {
                    periodos.add(norm);
                }
            }
        }
        for (Alumno al : studentRepositoryPort.findAll()) {
            String norm = periodoAcademicoService.normalizar(al.getSemestre());
            if (norm.matches("^\\d{4}-I{1,2}$")) {
                periodos.add(norm);
            }
        }
        for (EntrevistaEntity e : entrevistaJpaRepository.findAll()) {
            if (e.getFecha() != null) {
                periodos.add(periodoAcademicoService.calcularPeriodo(e.getFecha().toLocalDate()));
            }
        }

        return periodos.stream()
                .filter(p -> p != null && !p.isBlank())
                .sorted(Comparator.reverseOrder())
                .toList();
    }

    @Override
    public ReporteGeneralData obtenerVistaPrevia(String periodoParam, Usuario solicitante) {
        String periodo = (periodoParam != null && !periodoParam.isBlank())
                ? periodoAcademicoService.normalizar(periodoParam)
                : periodoAcademicoService.normalizar(periodoAcademicoService.getPeriodoActivo());

        String generadoPor = (solicitante != null && solicitante.getEmail() != null)
                ? solicitante.getEmail()
                : "admin@tecsup.edu.pe";

        return construirDatosReporte(periodo, generadoPor);
    }

    @Override
    public byte[] generarExcel(String periodoParam, boolean incluirDetalle, Usuario solicitante) {
        ReporteGeneralData data = obtenerVistaPrevia(periodoParam, solicitante);
        if (data.isSinDatos()) {
            throw new BadRequestException("No hay datos para este periodo (" + data.getPeriodo() + ").");
        }

        byte[] bytes = excelExporter.exportar(data, incluirDetalle);

        if (reporteDescargaLogRepositoryPort != null) {
            String email = (solicitante != null && solicitante.getEmail() != null) ? solicitante.getEmail() : "admin@tecsup.edu.pe";
            String nombre = (solicitante != null && solicitante.getNombre() != null) ? solicitante.getNombre() : "Administrador";
            reporteDescargaLogRepositoryPort.save(ReporteDescargaLog.builder()
                    .usuarioEmail(email)
                    .usuarioNombre(nombre)
                    .periodo(data.getPeriodo())
                    .incluirDetalle(incluirDetalle)
                    .fecha(LocalDateTime.now())
                    .build());
        }

        return bytes;
    }

    private ReporteGeneralData construirDatosReporte(String periodo, String generadoPor) {
        // Carga única por tabla para evitar consultas N+1
        List<Alumno> todosAlumnos = studentRepositoryPort.findAll();
        List<EntrevistaEntity> todasEntrevistas = entrevistaJpaRepository.findAll();
        List<Assignment> todasAsignaciones = assignmentRepositoryPort.findAll();
        List<Tutor> todosTutores = tutorRepositoryPort.findAll();
        List<UsuarioEntity> todosUsuarios = jpaUsuarioRepository != null ? jpaUsuarioRepository.findAll() : List.of();
        List<TutorPeriodo> todosTutorPeriodos = tutorPeriodoRepositoryPort != null ? tutorPeriodoRepositoryPort.findAll() : List.of();
        List<CarreraResponseDto> catalogoCarreras = carreraService != null ? carreraService.listarCarreras() : List.of();

        // Mapas de resolución Tutor / Usuario
        Map<Long, Tutor> tutorPorId = new HashMap<>();
        Map<String, Tutor> tutorPorEmail = new HashMap<>();
        for (Tutor t : todosTutores) {
            if (t.getId() != null) tutorPorId.put(t.getId(), t);
            if (t.getEmail() != null) tutorPorEmail.put(t.getEmail().trim().toLowerCase(), t);
        }

        Map<Long, UsuarioEntity> usuarioPorId = new HashMap<>();
        Map<Long, Long> usuarioIdATutorId = new HashMap<>();
        for (UsuarioEntity u : todosUsuarios) {
            if (u.getId() != null) {
                usuarioPorId.put(u.getId(), u);
                if (u.getEmail() != null) {
                    Tutor t = tutorPorEmail.get(u.getEmail().trim().toLowerCase());
                    if (t != null && t.getId() != null) {
                        usuarioIdATutorId.put(u.getId(), t.getId());
                    }
                }
            }
        }

        // Habilitación de tutores en el periodo seleccionado
        Set<Long> tutoresHabilitadosIds = new HashSet<>();
        for (TutorPeriodo tp : todosTutorPeriodos) {
            if (tp.isHabilitado() && periodoAcademicoService.sonEquivalentes(tp.getPeriodo(), periodo)) {
                tutoresHabilitadosIds.add(tp.getTutorId());
            }
        }

        // Asignaciones del periodo
        List<Assignment> asignacionesPeriodo = todasAsignaciones.stream()
                .filter(a -> periodoAcademicoService.sonEquivalentes(a.getPeriodo(), periodo))
                .toList();

        // Entrevistas del periodo
        List<EntrevistaEntity> entrevistasPeriodo = todasEntrevistas.stream()
                .filter(e -> periodoAcademicoService.fechaPerteneceAPeriodo(e.getFecha(), periodo))
                .sorted(Comparator.comparing(EntrevistaEntity::getFecha, Comparator.nullsLast(Comparator.naturalOrder())))
                .toList();

        Map<String, List<EntrevistaEntity>> entrevistasPorAlumnoId = new HashMap<>();
        for (EntrevistaEntity e : entrevistasPeriodo) {
            if (e.getAlumnoId() != null) {
                entrevistasPorAlumnoId.computeIfAbsent(e.getAlumnoId(), k -> new ArrayList<>()).add(e);
            }
        }

        // Alumnos activos: separar quienes tienen periodo inválido (ej. ciclo corto sin asignación de periodo o texto inválido)
        int alumnosPeriodoInvalido = 0;
        List<Alumno> alumnosValidosActivos = new ArrayList<>();
        for (Alumno al : todosAlumnos) {
            if (al.getEstado() != null && al.getEstado() != EstadoAlumno.ACTIVO) {
                continue;
            }
            if (tienePeriodoInvalido(al, todasAsignaciones)) {
                alumnosPeriodoInvalido++;
                continue;
            }
            alumnosValidosActivos.add(al);
        }

        // Alumnos activos del periodo seleccionado
        List<Alumno> alumnosPeriodo = alumnosValidosActivos.stream()
                .filter(al -> periodoAcademicoService.alumnoPerteneceAPeriodoParaAdmin(al, periodo, todasAsignaciones))
                .toList();

        Map<Long, Alumno> alumnoPorId = new HashMap<>();
        for (Alumno al : todosAlumnos) {
            if (al.getId() != null) alumnoPorId.put(al.getId(), al);
        }

        if (alumnosPeriodo.isEmpty() && entrevistasPeriodo.isEmpty()) {
            List<String> advVacio = new ArrayList<>();
            if (alumnosPeriodoInvalido > 0) {
                advVacio.add(alumnosPeriodoInvalido + " alumno(s) tienen un periodo inválido y no se incluyeron en el reporte.");
            }
            return ReporteGeneralData.builder()
                    .periodo(periodo)
                    .fechaGeneracion(LocalDateTime.now())
                    .generadoPor(generadoPor)
                    .sinDatos(true)
                    .totalTutoresHabilitados(tutoresHabilitadosIds.size())
                    .alumnosPeriodoInvalido(alumnosPeriodoInvalido)
                    .advertencias(advVacio)
                    .build();
        }

        // Acumuladores por TutorKey, Carrera y ClaseKey
        Map<String, TutorAccumulator> tutorMap = new LinkedHashMap<>();
        Map<String, CarreraAccumulator> carreraMap = new LinkedHashMap<>();
        Map<String, ClaseAccumulator> claseMap = new LinkedHashMap<>();

        // Precargar tutores habilitados en el periodo (sin ADMIN puros)
        for (Tutor t : todosTutores) {
            if (t.getRol() != Role.ADMIN && t.getId() != null && tutoresHabilitadosIds.contains(t.getId())) {
                String key = "T_" + t.getId();
                tutorMap.put(key, new TutorAccumulator(t.getId(), nombreTutor(t), "Habilitado"));
            }
        }

        // Precargar carreras del catálogo
        for (CarreraResponseDto c : catalogoCarreras) {
            if (c.getNombre() != null && !c.getNombre().isBlank()) {
                carreraMap.put(c.getNombre().trim().toLowerCase(), new CarreraAccumulator(c.getNombre().trim()));
            }
        }

        // Registrar clases asignadas en el periodo
        for (Assignment asg : asignacionesPeriodo) {
            String tutorKey = resolverTutorKey(asg.getTutorId(), asg.getTutorNombre(),
                    tutorPorId, usuarioPorId, usuarioIdATutorId, tutoresHabilitadosIds, tutorMap);
            TutorAccumulator tAcc = tutorMap.get(tutorKey);
            String esp = safeTrim(asg.getEspecialidad(), "Sin carrera");
            String ciclo = safeTrim(asg.getCiclo(), "-");
            String grupo = safeTrim(asg.getGrupo(), "-").toUpperCase();
            String claseLabel = esp + " - Ciclo " + ciclo + " - Sec. " + grupo;
            if (tAcc != null) {
                tAcc.clases.add(claseLabel);
            }

            CarreraAccumulator cAcc = carreraMap.computeIfAbsent(esp.toLowerCase(), k -> new CarreraAccumulator(esp));
            String claseKey = esp.toLowerCase() + "||" + ciclo.toUpperCase() + "||" + grupo;
            cAcc.clasesConTutorKeys.add(claseKey);

            claseMap.computeIfAbsent(claseKey, k -> new ClaseAccumulator(
                    esp, ciclo, grupo, tAcc != null ? tAcc.tutorNombre : safeTrim(asg.getTutorNombre(), SIN_TUTOR_LABEL)));
        }

        // Contabilizar entrevistas realizadas por cada tutor en el periodo
        Set<String> tutoresNoHabilitadosConEntrevistasKeys = new HashSet<>();
        for (EntrevistaEntity e : entrevistasPeriodo) {
            Long rawTId = parseLongSafe(e.getTutorId());
            String tutorKey = resolverTutorKey(rawTId, e.getTutorNombre(),
                    tutorPorId, usuarioPorId, usuarioIdATutorId, tutoresHabilitadosIds, tutorMap);
            TutorAccumulator tAcc = tutorMap.get(tutorKey);
            if (tAcc != null) {
                tAcc.entrevistasRealizadas++;
                if (e.getFecha() != null && (tAcc.ultimaEntrevista == null || e.getFecha().isAfter(tAcc.ultimaEntrevista))) {
                    tAcc.ultimaEntrevista = e.getFecha();
                }
                if ("No habilitado".equals(tAcc.estadoPeriodo)) {
                    tutoresNoHabilitadosConEntrevistasKeys.add(tutorKey);
                }
            }
        }

        // Clasificar alumnos activos del periodo (partición disjunta para garantizar coincidencia exacta de totales)
        int totalAlumnos = 0;
        int alumnosEntrevistados = 0;
        int riesgoAlto = 0;
        int riesgoMedio = 0;
        int riesgoBajo = 0;
        int sinEvaluar = 0;
        int alumnosSinTutor = 0;
        int totalEspeciales = 0;
        int especialesSinTutor = 0;

        List<SinEntrevistarRow> sinEntrevistarRows = new ArrayList<>();
        List<AlumnoEspecialRow> especialesRows = new ArrayList<>();

        for (Alumno al : alumnosPeriodo) {
            totalAlumnos++;
            boolean esEspecial = (al.getCarreraTutoria() != null && !al.getCarreraTutoria().isBlank())
                    || al.getTutorId() != null;

            String carreraEfectiva = (al.getCarreraTutoria() != null && !al.getCarreraTutoria().isBlank())
                    ? al.getCarreraTutoria().trim()
                    : safeTrim(al.getCarrera(), "Sin carrera");

            // Buscar asignación o tutor efectivo
            Assignment asgMatch = null;
            Long rawTutorId = null;
            if (esEspecial) {
                rawTutorId = al.getTutorId();
            } else {
                for (Assignment asg : asignacionesPeriodo) {
                    if (periodoAcademicoService.coincideAlumnoConAsignacion(al, asg, periodo)) {
                        asgMatch = asg;
                        rawTutorId = asg.getTutorId();
                        break;
                    }
                }
            }

            String tutorKey;
            String tutorNombreMostrar;
            if (rawTutorId != null) {
                tutorKey = resolverTutorKey(rawTutorId, asgMatch != null ? asgMatch.getTutorNombre() : null,
                        tutorPorId, usuarioPorId, usuarioIdATutorId, tutoresHabilitadosIds, tutorMap);
                tutorNombreMostrar = tutorMap.get(tutorKey).tutorNombre;
            } else {
                tutorKey = SIN_TUTOR_KEY;
                tutorNombreMostrar = SIN_TUTOR_LABEL;
                tutorMap.computeIfAbsent(SIN_TUTOR_KEY, k -> new TutorAccumulator(null, SIN_TUTOR_LABEL, "-"));
                alumnosSinTutor++;
            }

            // Determinar riesgo del alumno en el periodo (última entrevista del periodo)
            List<EntrevistaEntity> entsAlumno = al.getId() != null
                    ? entrevistasPorAlumnoId.getOrDefault(al.getId().toString(), List.of())
                    : List.of();
            String riesgo = "SIN_EVALUAR";
            if (!entsAlumno.isEmpty()) {
                alumnosEntrevistados++;
                EntrevistaEntity ultima = entsAlumno.get(entsAlumno.size() - 1);
                riesgo = ultima.getNivelRiesgo() != null ? ultima.getNivelRiesgo().name() : "BAJO";
                switch (riesgo) {
                    case "ALTO" -> riesgoAlto++;
                    case "MEDIO" -> riesgoMedio++;
                    default -> riesgoBajo++;
                }
            } else {
                sinEvaluar++;
            }

            // Sumar a TutorAccumulator
            TutorAccumulator tAcc = tutorMap.get(tutorKey);
            tAcc.alumnos++;
            tAcc.registrarRiesgo(riesgo);

            // Sumar a CarreraAccumulator
            CarreraAccumulator cAcc = carreraMap.computeIfAbsent(
                    carreraEfectiva.toLowerCase(), k -> new CarreraAccumulator(carreraEfectiva));
            cAcc.alumnos++;
            cAcc.registrarRiesgo(riesgo);

            // Sumar a ClaseAccumulator
            String cicloClase;
            String seccionClase;
            if (esEspecial && al.getCarreraTutoria() != null && !al.getCarreraTutoria().isBlank()) {
                cicloClase = safeTrim(al.getCicloTutoria(), "-");
                seccionClase = safeTrim(al.getSeccionTutoria(), "-").toUpperCase();
            } else if (asgMatch != null) {
                cicloClase = safeTrim(asgMatch.getCiclo(), "-");
                seccionClase = safeTrim(asgMatch.getGrupo(), "-").toUpperCase();
            } else {
                cicloClase = safeTrim(al.getSemestre(), "-");
                seccionClase = safeTrim(al.getGrupo(), "-").toUpperCase();
            }
            String claseKey = carreraEfectiva.toLowerCase() + "||" + cicloClase.toUpperCase() + "||" + seccionClase;
            ClaseAccumulator clAcc = claseMap.computeIfAbsent(claseKey, k -> new ClaseAccumulator(
                    carreraEfectiva, cicloClase, seccionClase, tutorNombreMostrar));
            clAcc.alumnos++;
            clAcc.registrarRiesgo(riesgo);

            if ("SIN_EVALUAR".equals(riesgo)) {
                sinEntrevistarRows.add(SinEntrevistarRow.builder()
                        .codigo(safeTrim(al.getCodigo(), "-"))
                        .nombreCompleto(nombreAlumno(al))
                        .carrera(carreraEfectiva)
                        .cicloOSemestre(cicloClase)
                        .seccion(seccionClase)
                        .tutorNombre(tutorNombreMostrar)
                        .tipoAlumno(esEspecial ? "Especial" : "Regular")
                        .build());
            }

            if (esEspecial) {
                totalEspeciales++;
                if (rawTutorId == null) {
                    especialesSinTutor++;
                }
                especialesRows.add(AlumnoEspecialRow.builder()
                        .codigo(safeTrim(al.getCodigo(), "-"))
                        .nombreCompleto(nombreAlumno(al))
                        .estado(al.getEstado() != null ? al.getEstado().name() : "ACTIVO")
                        .carreraOrigen(safeTrim(al.getCarreraReal(), safeTrim(al.getCarrera(), "-")))
                        .carreraTutoria(safeTrim(al.getCarreraTutoria(), "-"))
                        .claseTutoria("Ciclo " + cicloClase + " - Sec. " + seccionClase)
                        .tutorNombre(rawTutorId != null ? tutorNombreMostrar : "Sin tutor")
                        .nivelRiesgo("SIN_EVALUAR".equals(riesgo) ? "Sin evaluar" : riesgo)
                        .build());
            }
        }

        // También incluir alumnos especiales suspendidos (si existen) en la hoja de Alumnos Especiales sin alterar conteo ACTIVO
        for (Alumno al : todosAlumnos) {
            if (al.getEstado() == EstadoAlumno.SUSPENDIDO
                    && ((al.getCarreraTutoria() != null && !al.getCarreraTutoria().isBlank()) || al.getTutorId() != null)
                    && periodoAcademicoService.sonEquivalentes(al.getSemestre(), periodo)) {
                totalEspeciales++;
                if (al.getTutorId() == null) especialesSinTutor++;
                String tutorNom = "Sin tutor";
                if (al.getTutorId() != null) {
                    Long tid = usuarioIdATutorId.getOrDefault(al.getTutorId(), al.getTutorId());
                    Tutor t = tutorPorId.get(tid);
                    if (t != null) tutorNom = nombreTutor(t);
                }
                especialesRows.add(AlumnoEspecialRow.builder()
                        .codigo(safeTrim(al.getCodigo(), "-"))
                        .nombreCompleto(nombreAlumno(al))
                        .estado("SUSPENDIDO")
                        .carreraOrigen(safeTrim(al.getCarreraReal(), safeTrim(al.getCarrera(), "-")))
                        .carreraTutoria(safeTrim(al.getCarreraTutoria(), "-"))
                        .claseTutoria("Ciclo " + safeTrim(al.getCicloTutoria(), "-") + " - Sec. " + safeTrim(al.getSeccionTutoria(), "-"))
                        .tutorNombre(tutorNom)
                        .nivelRiesgo("Sin evaluar")
                        .build());
            }
        }

        // Detalle de entrevistas (solo se exporta si incluirDetalle = true)
        List<DetalleEntrevistaRow> detalleRows = new ArrayList<>();
        for (EntrevistaEntity e : entrevistasPeriodo) {
            Long alId = parseLongSafe(e.getAlumnoId());
            Alumno al = alId != null ? alumnoPorId.get(alId) : null;
            String cod = al != null ? safeTrim(al.getCodigo(), "-") : "-";
            String car = al != null
                    ? ((al.getCarreraTutoria() != null && !al.getCarreraTutoria().isBlank()) ? al.getCarreraTutoria() : safeTrim(al.getCarrera(), "-"))
                    : "-";
            detalleRows.add(DetalleEntrevistaRow.builder()
                    .fecha(e.getFecha())
                    .codigoAlumno(cod)
                    .alumnoNombre((safeTrim(e.getAlumnoNombre(), "") + " " + safeTrim(e.getAlumnoApellido(), "")).trim())
                    .carrera(car)
                    .tutorNombre(safeTrim(e.getTutorNombre(), "-"))
                    .puntajeTotal(e.getPuntajeTotal())
                    .nivelRiesgo(e.getNivelRiesgo() != null ? e.getNivelRiesgo().name() : "BAJO")
                    .recomendacion(safeTrim(e.getRecomendacion(), ""))
                    .observaciones(safeTrim(e.getObservaciones(), ""))
                    .build());
        }

        List<ResumenTutorRow> porTutorRows = tutorMap.values().stream()
                .map(t -> ResumenTutorRow.builder()
                        .tutorId(t.tutorId)
                        .tutorNombre(t.tutorNombre)
                        .estadoPeriodo(t.estadoPeriodo)
                        .clasesAsignadas(t.clases.isEmpty() ? "-" : String.join("; ", t.clases))
                        .alumnosAsignados(t.alumnos)
                        .entrevistados(t.entrevistados)
                        .entrevistasRealizadas(t.entrevistasRealizadas)
                        .porcentajeCobertura(calcPorcentaje(t.entrevistados, t.alumnos))
                        .riesgoAlto(t.alto)
                        .riesgoMedio(t.medio)
                        .riesgoBajo(t.bajo)
                        .sinEvaluar(t.sinEvaluar)
                        .ultimaEntrevista(t.ultimaEntrevista)
                        .build())
                .sorted(Comparator.comparing((ResumenTutorRow r) -> SIN_TUTOR_LABEL.equals(r.getTutorNombre()))
                        .thenComparing(ResumenTutorRow::getTutorNombre, String.CASE_INSENSITIVE_ORDER))
                .toList();

        List<ResumenCarreraRow> porCarreraRows = carreraMap.values().stream()
                .map(c -> ResumenCarreraRow.builder()
                        .carrera(c.carrera)
                        .clasesConTutor(c.clasesConTutorKeys.size())
                        .alumnos(c.alumnos)
                        .entrevistados(c.entrevistados)
                        .porcentajeCobertura(calcPorcentaje(c.entrevistados, c.alumnos))
                        .riesgoAlto(c.alto)
                        .riesgoMedio(c.medio)
                        .riesgoBajo(c.bajo)
                        .sinEvaluar(c.sinEvaluar)
                        .build())
                .sorted(Comparator.comparing(ResumenCarreraRow::getCarrera, String.CASE_INSENSITIVE_ORDER))
                .toList();

        List<ResumenClaseRow> porClaseRows = claseMap.values().stream()
                .map(cl -> ResumenClaseRow.builder()
                        .carrera(cl.carrera)
                        .ciclo(cl.ciclo)
                        .seccion(cl.seccion)
                        .tutorNombre(cl.tutorNombre)
                        .alumnos(cl.alumnos)
                        .entrevistados(cl.entrevistados)
                        .porcentajeCobertura(calcPorcentaje(cl.entrevistados, cl.alumnos))
                        .riesgoAlto(cl.alto)
                        .riesgoMedio(cl.medio)
                        .riesgoBajo(cl.bajo)
                        .sinEvaluar(cl.sinEvaluar)
                        .build())
                .sorted(Comparator.comparing(ResumenClaseRow::getCarrera, String.CASE_INSENSITIVE_ORDER)
                        .thenComparing(ResumenClaseRow::getCiclo)
                        .thenComparing(ResumenClaseRow::getSeccion))
                .toList();

        List<String> advertencias = new ArrayList<>();
        if (alumnosPeriodoInvalido > 0) {
            advertencias.add(alumnosPeriodoInvalido + " alumno(s) tienen un periodo inválido y no se incluyeron en el reporte.");
        }
        if (alumnosSinTutor > 0) {
            advertencias.add("Hay " + alumnosSinTutor + " alumno(s) activo(s) sin tutor asignado en este periodo" +
                    (especialesSinTutor > 0 ? " (incluyendo " + especialesSinTutor + " alumno(s) especial(es) sin tutor)." : "."));
        }
        if (!tutoresNoHabilitadosConEntrevistasKeys.isEmpty()) {
            advertencias.add("Hay " + tutoresNoHabilitadosConEntrevistasKeys.size() +
                    " tutor(es) no habilitado(s) en el periodo " + periodo + " que registran entrevistas.");
        }

        int totalTutoresHabilitadosReales = (int) todosTutores.stream()
                .filter(t -> t.getRol() != Role.ADMIN && t.getId() != null && tutoresHabilitadosIds.contains(t.getId()))
                .count();

        return ReporteGeneralData.builder()
                .periodo(periodo)
                .fechaGeneracion(LocalDateTime.now())
                .generadoPor(generadoPor)
                .sinDatos(false)
                .totalAlumnos(totalAlumnos)
                .alumnosEntrevistados(alumnosEntrevistados)
                .porcentajeCobertura(calcPorcentaje(alumnosEntrevistados, totalAlumnos))
                .riesgoAlto(riesgoAlto)
                .riesgoMedio(riesgoMedio)
                .riesgoBajo(riesgoBajo)
                .sinEvaluar(sinEvaluar)
                .totalEntrevistas(entrevistasPeriodo.size())
                .totalTutoresHabilitados(totalTutoresHabilitadosReales)
                .totalAlumnosEspeciales(totalEspeciales)
                .alumnosEspecialesSinTutor(especialesSinTutor)
                .alumnosSinTutor(alumnosSinTutor)
                .tutoresNoHabilitadosConEntrevistas(tutoresNoHabilitadosConEntrevistasKeys.size())
                .alumnosPeriodoInvalido(alumnosPeriodoInvalido)
                .advertencias(advertencias)
                .porTutor(porTutorRows)
                .porCarrera(porCarreraRows)
                .porClase(porClaseRows)
                .sinEntrevistar(sinEntrevistarRows)
                .alumnosEspeciales(especialesRows)
                .detalleEntrevistas(detalleRows)
                .build();
    }

    private boolean tienePeriodoInvalido(Alumno al, List<Assignment> todasAsignaciones) {
        if (al == null || al.getSemestre() == null || al.getSemestre().isBlank()) {
            return true;
        }
        String norm = periodoAcademicoService.normalizar(al.getSemestre());
        if (norm.matches("^\\d{4}-I{1,2}$")) {
            return false;
        }
        // Si es un ciclo corto (ej. "1", "IV"), solo es válido si coincide con alguna asignación registrada
        if (todasAsignaciones == null || todasAsignaciones.isEmpty()) {
            return true;
        }
        return todasAsignaciones.stream().noneMatch(asg ->
                asg.getEspecialidad() != null && al.getCarrera() != null
                        && asg.getEspecialidad().trim().equalsIgnoreCase(al.getCarrera().trim())
                        && asg.getGrupo() != null && al.getGrupo() != null
                        && asg.getGrupo().trim().equalsIgnoreCase(al.getGrupo().trim())
                        && periodoAcademicoService.coincideCiclo(asg.getCiclo(), al.getSemestre(), asg.getPeriodo()));
    }

    private String resolverTutorKey(Long rawTutorId,
                                    String fallbackNombre,
                                    Map<Long, Tutor> tutorPorId,
                                    Map<Long, UsuarioEntity> usuarioPorId,
                                    Map<Long, Long> usuarioIdATutorId,
                                    Set<Long> tutoresHabilitadosIds,
                                    Map<String, TutorAccumulator> tutorMap) {
        if (rawTutorId == null) {
            tutorMap.computeIfAbsent(SIN_TUTOR_KEY, k -> new TutorAccumulator(null, SIN_TUTOR_LABEL, "-"));
            return SIN_TUTOR_KEY;
        }
        Long canonicalTutorId = usuarioIdATutorId.getOrDefault(rawTutorId, rawTutorId);
        Tutor tutor = tutorPorId.get(canonicalTutorId);
        if (tutor != null) {
            if (tutor.getRol() == Role.ADMIN) {
                // Solo aparece si tiene entrevistas en el periodo (cuando llama desde entrevistas)
                String key = "U_ADMIN_" + tutor.getId();
                tutorMap.computeIfAbsent(key, k -> new TutorAccumulator(tutor.getId(), nombreTutor(tutor), "No aplica (ADMIN)"));
                return key;
            }
            String key = "T_" + tutor.getId();
            String estado = tutoresHabilitadosIds.contains(tutor.getId()) ? "Habilitado" : "No habilitado";
            tutorMap.computeIfAbsent(key, k -> new TutorAccumulator(tutor.getId(), nombreTutor(tutor), estado));
            return key;
        }
        UsuarioEntity u = usuarioPorId.get(rawTutorId);
        if (u != null) {
            String key = "U_" + u.getId();
            String estado = u.getRol() == Role.ADMIN ? "No aplica (ADMIN)" : "No habilitado";
            tutorMap.computeIfAbsent(key, k -> new TutorAccumulator(u.getId(), safeTrim(u.getNombre(), fallbackNombre), estado));
            return key;
        }
        String key = "RAW_" + rawTutorId;
        tutorMap.computeIfAbsent(key, k -> new TutorAccumulator(rawTutorId, safeTrim(fallbackNombre, "Tutor #" + rawTutorId), "No habilitado"));
        return key;
    }

    private static double calcPorcentaje(int parte, int total) {
        if (total <= 0) return 0.0;
        return Math.round(((double) parte / total) * 1000.0) / 1000.0; // proporción 0..1 para formato 0.0% en Excel y *100 en UI
    }

    private static Long parseLongSafe(String val) {
        if (val == null || val.isBlank()) return null;
        try {
            return Long.parseLong(val.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static String nombreTutor(Tutor t) {
        return (safeTrim(t.getNombre(), "") + " " + safeTrim(t.getApellido(), "")).trim();
    }

    private static String nombreAlumno(Alumno al) {
        return (safeTrim(al.getNombre(), "") + " " + safeTrim(al.getApellido(), "")).trim();
    }

    private static String safeTrim(String val, String def) {
        return (val != null && !val.trim().isEmpty()) ? val.trim() : def;
    }

    private static abstract class BaseStats {
        int alumnos;
        int entrevistados;
        int alto;
        int medio;
        int bajo;
        int sinEvaluar;

        void registrarRiesgo(String riesgo) {
            if ("SIN_EVALUAR".equals(riesgo)) {
                sinEvaluar++;
                return;
            }
            entrevistados++;
            switch (riesgo) {
                case "ALTO" -> alto++;
                case "MEDIO" -> medio++;
                default -> bajo++;
            }
        }
    }

    private static class TutorAccumulator extends BaseStats {
        final Long tutorId;
        final String tutorNombre;
        final String estadoPeriodo;
        final Set<String> clases = new LinkedHashSet<>();
        int entrevistasRealizadas;
        LocalDateTime ultimaEntrevista;

        TutorAccumulator(Long tutorId, String tutorNombre, String estadoPeriodo) {
            this.tutorId = tutorId;
            this.tutorNombre = tutorNombre;
            this.estadoPeriodo = estadoPeriodo;
        }
    }

    private static class CarreraAccumulator extends BaseStats {
        final String carrera;
        final Set<String> clasesConTutorKeys = new HashSet<>();

        CarreraAccumulator(String carrera) {
            this.carrera = carrera;
        }
    }

    private static class ClaseAccumulator extends BaseStats {
        final String carrera;
        final String ciclo;
        final String seccion;
        final String tutorNombre;

        ClaseAccumulator(String carrera, String ciclo, String seccion, String tutorNombre) {
            this.carrera = carrera;
            this.ciclo = ciclo;
            this.seccion = seccion;
            this.tutorNombre = tutorNombre;
        }
    }
}
