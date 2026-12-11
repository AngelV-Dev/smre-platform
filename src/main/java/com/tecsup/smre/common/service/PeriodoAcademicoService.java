package com.tecsup.smre.common.service;

import com.tecsup.smre.assignment.domain.model.Assignment;
import com.tecsup.smre.common.infrastructure.persistence.ConfiguracionSistemaEntity;
import com.tecsup.smre.common.infrastructure.persistence.JpaConfiguracionSistemaRepository;
import com.tecsup.smre.exception.BadRequestException;
import com.tecsup.smre.student.domain.model.Alumno;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class PeriodoAcademicoService {

    public static final String CLAVE_PERIODO_ACTIVO = "PERIODO_ACTIVO";
    public static final String PERIODO_INICIAL_DEFAULT = "2026-II";

    private static final Pattern PERIODO_PATTERN =
            Pattern.compile("^\\s*(\\d{4})\\s*[-/]?\\s*(0?1|0?2|i{1,2}|I{1,2})\\s*$");

    private final JpaConfiguracionSistemaRepository configuracionSistemaRepository;
    private volatile String cachedPeriodo = null;

    public PeriodoAcademicoService() {
        this(null);
    }

    @Autowired
    public PeriodoAcademicoService(@Autowired(required = false) JpaConfiguracionSistemaRepository configuracionSistemaRepository) {
        this.configuracionSistemaRepository = configuracionSistemaRepository;
    }

    /**
     * Devuelve el periodo activo persistente en base de datos.
     * Valor inicial por defecto: "2026-II".
     */
    public String getPeriodoActivo() {
        if (cachedPeriodo != null) {
            return cachedPeriodo;
        }
        if (configuracionSistemaRepository != null) {
            String valor = configuracionSistemaRepository.findById(CLAVE_PERIODO_ACTIVO)
                    .map(ConfiguracionSistemaEntity::getValor)
                    .orElseGet(() -> {
                        ConfiguracionSistemaEntity inicial = ConfiguracionSistemaEntity.builder()
                                .clave(CLAVE_PERIODO_ACTIVO)
                                .valor(PERIODO_INICIAL_DEFAULT)
                                .actualizadoEn(LocalDateTime.now())
                                .actualizadoPor("SISTEMA")
                                .build();
                        configuracionSistemaRepository.save(inicial);
                        return PERIODO_INICIAL_DEFAULT;
                    });
            cachedPeriodo = valor;
            return valor;
        }
        return PERIODO_INICIAL_DEFAULT;
    }

    /**
     * Alias de compatibilidad que ahora siempre devuelve el periodo activo persistente.
     */
    public String getPeriodoActual() {
        return getPeriodoActivo();
    }

    /**
     * Actualiza el periodo activo en la base de datos previa normalización.
     */
    @Transactional
    public String setPeriodoActivo(String nuevoPeriodo, String actualizadoPor) {
        if (nuevoPeriodo == null || nuevoPeriodo.isBlank()) {
            throw new BadRequestException("El periodo académico no puede estar vacío");
        }
        String normalizado = normalizar(nuevoPeriodo);
        if (!normalizado.matches("^\\d{4}-I{1,2}$")) {
            throw new BadRequestException("Formato de periodo inválido: " + nuevoPeriodo + ". Ejemplos válidos: 2026-II, 2027-I, 2026-1.");
        }

        cachedPeriodo = normalizado;

        if (configuracionSistemaRepository != null) {
            ConfiguracionSistemaEntity entity = ConfiguracionSistemaEntity.builder()
                    .clave(CLAVE_PERIODO_ACTIVO)
                    .valor(normalizado)
                    .actualizadoEn(LocalDateTime.now())
                    .actualizadoPor(actualizadoPor != null ? actualizadoPor : "ADMIN")
                    .build();
            configuracionSistemaRepository.save(entity);
        }
        return normalizado;
    }

    /**
     * Normaliza cualquier representación de periodo a formato canónico "YYYY-I" o "YYYY-II".
     * Acepta: "2026-1", "2026-I", "2026-01", "2026 - 1", "2026-i", "2026-2", "2026-II", etc.
     * Si no cumple el formato, devuelve el texto limpio sin alterar.
     */
    public String normalizar(String periodo) {
        if (periodo == null || periodo.isBlank()) {
            return "";
        }
        Matcher matcher = PERIODO_PATTERN.matcher(periodo.trim());
        if (matcher.matches()) {
            String anio = matcher.group(1);
            String sufijo = matcher.group(2).toUpperCase();
            if (sufijo.equals("1") || sufijo.equals("01") || sufijo.equals("I")) {
                return anio + "-I";
            } else if (sufijo.equals("2") || sufijo.equals("02") || sufijo.equals("II")) {
                return anio + "-II";
            }
        }
        return periodo.trim().toUpperCase();
    }

    /**
     * Devuelve el siguiente periodo académico:
     * YYYY-I -> YYYY-II
     * YYYY-II -> (YYYY+1)-I
     */
    public String getSiguientePeriodo(String periodo) {
        String norm = normalizar(periodo);
        if (norm.endsWith("-I")) {
            return norm.substring(0, 4) + "-II";
        } else if (norm.endsWith("-II")) {
            int anio = Integer.parseInt(norm.substring(0, 4));
            return (anio + 1) + "-I";
        }
        return norm;
    }

    /**
     * Calcula el periodo académico al que pertenece una fecha de calendario:
     * - Enero a Junio (meses 1 a 6) -> YYYY-I
     * - Julio a Diciembre (meses 7 a 12) -> YYYY-II
     */
    public String calcularPeriodo(LocalDate fecha) {
        if (fecha == null) fecha = LocalDate.now();
        int anio = fecha.getYear();
        int mes = fecha.getMonthValue();
        return (mes <= 6) ? anio + "-I" : anio + "-II";
    }

    /**
     * Verifica si una fecha de entrevista u operación corresponde al periodo especificado.
     */
    public boolean fechaPerteneceAPeriodo(LocalDateTime fecha, String periodoDeseado) {
        if (fecha == null || periodoDeseado == null || periodoDeseado.isBlank()) {
            return false;
        }
        String periodoFecha = calcularPeriodo(fecha.toLocalDate());
        return sonEquivalentes(periodoFecha, periodoDeseado);
    }

    /**
     * Regla unificada para determinar si un alumno pertenece al periodo académico deseado:
     * 1. Si alumno.semestre coincide directamente con periodoDeseado (ej: "2026-II", "2026-1").
     * 2. Si alumno.semestre tiene formato anual (ej: "2024-1", "2025-1") y no coincide, NO pertenece.
     * 3. Fallback: Si alumno.semestre es un ciclo corto (ej. "3", "IV") o nulo, verifica asignaciones del alumno en ese periodo.
     */
    public boolean alumnoPerteneceAPeriodo(Alumno alumno, String periodoDeseado, List<Assignment> asignaciones) {
        if (alumno == null || periodoDeseado == null || periodoDeseado.isBlank()) {
            return false;
        }
        String sem = alumno.getSemestre();
        if (sem != null && sonEquivalentes(sem, periodoDeseado)) {
            return true;
        }

        String normSem = normalizar(sem);
        if (normSem.matches("^\\d{4}-I{1,2}$")) {
            return false;
        }

        if (asignaciones != null && !asignaciones.isEmpty()) {
            return asignaciones.stream().anyMatch(asg ->
                    sonEquivalentes(asg.getPeriodo(), periodoDeseado) &&
                    (alumno.getCarrera() != null && alumno.getCarrera().equalsIgnoreCase(asg.getEspecialidad())) &&
                    (alumno.getGrupo() != null && alumno.getGrupo().equalsIgnoreCase(asg.getGrupo())) &&
                    (sem == null || sem.equalsIgnoreCase(asg.getCiclo()))
            );
        }
        return false;
    }

    /**
     * Compara si dos periodos son equivalentes considerando normalización.
     */
    public boolean sonEquivalentes(String p1, String p2) {
        if (p1 == null || p2 == null) return false;
        String n1 = normalizar(p1);
        String n2 = normalizar(p2);
        return !n1.isEmpty() && n1.equalsIgnoreCase(n2);
    }
}
