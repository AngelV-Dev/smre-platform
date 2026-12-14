package com.tecsup.smre.report.application.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReporteGeneralData {
    private String periodo;
    private LocalDateTime fechaGeneracion;
    private String generadoPor;
    private boolean sinDatos;

    // Resumen general
    private int totalAlumnos;
    private int alumnosEntrevistados;
    private double porcentajeCobertura;
    private int riesgoAlto;
    private int riesgoMedio;
    private int riesgoBajo;
    private int sinEvaluar;
    private int totalEntrevistas;
    private int totalTutoresHabilitados;
    private int totalAlumnosEspeciales;
    private int alumnosEspecialesSinTutor;

    // Alertas de calidad de datos para vista previa
    private int alumnosSinTutor;
    private int tutoresNoHabilitadosConEntrevistas;
    private int alumnosPeriodoInvalido;
    @Builder.Default
    private List<String> advertencias = List.of();

    @Builder.Default
    private List<ResumenTutorRow> porTutor = List.of();
    @Builder.Default
    private List<ResumenCarreraRow> porCarrera = List.of();
    @Builder.Default
    private List<ResumenClaseRow> porClase = List.of();
    @Builder.Default
    private List<SinEntrevistarRow> sinEntrevistar = List.of();
    @Builder.Default
    private List<AlumnoEspecialRow> alumnosEspeciales = List.of();
    @Builder.Default
    private List<DetalleEntrevistaRow> detalleEntrevistas = List.of();

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ResumenTutorRow {
        private Long tutorId;
        private String tutorNombre;
        private String estadoPeriodo; // "Habilitado", "No habilitado", "No aplica"
        private String clasesAsignadas;
        private int alumnosAsignados;
        private int entrevistados;
        private int entrevistasRealizadas;
        private double porcentajeCobertura;
        private int riesgoAlto;
        private int riesgoMedio;
        private int riesgoBajo;
        private int sinEvaluar;
        private LocalDateTime ultimaEntrevista;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ResumenCarreraRow {
        private String carrera;
        private int clasesConTutor;
        private int alumnos;
        private int entrevistados;
        private double porcentajeCobertura;
        private int riesgoAlto;
        private int riesgoMedio;
        private int riesgoBajo;
        private int sinEvaluar;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ResumenClaseRow {
        private String carrera;
        private String ciclo;
        private String seccion;
        private String tutorNombre;
        private int alumnos;
        private int entrevistados;
        private double porcentajeCobertura;
        private int riesgoAlto;
        private int riesgoMedio;
        private int riesgoBajo;
        private int sinEvaluar;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SinEntrevistarRow {
        private String codigo;
        private String nombreCompleto;
        private String carrera;
        private String cicloOSemestre;
        private String seccion;
        private String tutorNombre;
        private String tipoAlumno; // "Regular" | "Especial"
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class AlumnoEspecialRow {
        private String codigo;
        private String nombreCompleto;
        private String estado;
        private String carreraOrigen;
        private String carreraTutoria;
        private String claseTutoria;
        private String tutorNombre;
        private String nivelRiesgo;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class DetalleEntrevistaRow {
        private LocalDateTime fecha;
        private String codigoAlumno;
        private String alumnoNombre;
        private String carrera;
        private String tutorNombre;
        private int puntajeTotal;
        private String nivelRiesgo;
        private String recomendacion;
        private String observaciones;
    }
}
