package com.tecsup.smre.csv.domain.service;

import com.opencsv.CSVReader;
import com.opencsv.exceptions.CsvValidationException;
import com.tecsup.smre.csv.application.dto.response.CsvErrorDto;
import com.tecsup.smre.csv.application.dto.response.CsvNoCoincidenteDto;
import com.tecsup.smre.csv.application.dto.response.CsvPreviewResponseDto;
import com.tecsup.smre.csv.application.dto.response.CsvUploadResponseDto;
import com.tecsup.smre.csv.domain.port.in.CargaCsvUseCase;
import com.tecsup.smre.csv.domain.port.in.DescargarPlantillaCsvUseCase;
import com.tecsup.smre.csv.domain.port.in.PreviewCsvUseCase;
import com.tecsup.smre.exception.BadRequestException;
import com.tecsup.smre.student.domain.model.Alumno;
import com.tecsup.smre.student.domain.model.EstadoAlumno;
import com.tecsup.smre.student.domain.port.out.StudentRepositoryPort;
import com.tecsup.smre.student.infrastructure.adapter.out.persistence.AlumnoCarreraHistorialEntity;
import com.tecsup.smre.student.infrastructure.adapter.out.persistence.JpaAlumnoCarreraHistorialRepository;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public class CsvService implements CargaCsvUseCase, DescargarPlantillaCsvUseCase, PreviewCsvUseCase {

    private static final String[] CABECERA = {
            "codigo", "nombre", "apellido", "email", "carrera", "semestre", "grupo"
    };

    private final StudentRepositoryPort studentRepositoryPort;
    private final JpaAlumnoCarreraHistorialRepository carreraHistorialRepository;

    public CsvService(StudentRepositoryPort studentRepositoryPort) {
        this(studentRepositoryPort, null);
    }

    public CsvService(StudentRepositoryPort studentRepositoryPort,
                      JpaAlumnoCarreraHistorialRepository carreraHistorialRepository) {
        this.studentRepositoryPort = studentRepositoryPort;
        this.carreraHistorialRepository = carreraHistorialRepository;
    }

    @Override
    public CsvUploadResponseDto cargar(MultipartFile file) {
        return cargar(file, true);
    }

    @Override
    public CsvUploadResponseDto cargar(MultipartFile file, boolean permitirNuevos) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("El archivo CSV está vacío");
        }

        List<Alumno> alumnosValidos = new ArrayList<>();
        List<CsvErrorDto> errores = new ArrayList<>();
        List<AlumnoCarreraHistorialEntity> historialesParaGuardar = new ArrayList<>();
        Set<String> codigosEnArchivo = new HashSet<>();
        Set<String> emailsEnArchivo = new HashSet<>();
        Set<String> semestresEnCsv = new HashSet<>();
        int totalFilas = 0;
        int nuevosCount = 0;
        int actualizadosCount = 0;

        try (CSVReader reader = new CSVReader(
                new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8))) {

            String[] cabecera = reader.readNext();
            if (cabecera == null) {
                throw new BadRequestException("El archivo CSV no tiene encabezado ni datos");
            }

            String[] fila;
            int numeroFila = 1;

            while ((fila = reader.readNext()) != null) {
                numeroFila++;
                totalFilas++;
                String datosRaw = String.join(",", fila);

                if (fila.length < CABECERA.length) {
                    errores.add(CsvErrorDto.builder()
                            .fila(numeroFila)
                            .motivo("Columnas insuficientes (se esperaban " + CABECERA.length + ")")
                            .datos(datosRaw)
                            .build());
                    continue;
                }

                String codigo   = fila[0].trim();
                String nombre   = fila[1].trim();
                String apellido = fila[2].trim();
                String email    = fila[3].trim();
                String carrera  = fila[4].trim();
                String semestre = fila[5].trim();
                String grupo    = fila[6].trim();

                // Validar campos vacíos
                if (codigo.isEmpty() || nombre.isEmpty() || apellido.isEmpty()
                        || email.isEmpty() || carrera.isEmpty()
                        || semestre.isEmpty() || grupo.isEmpty()) {
                    errores.add(CsvErrorDto.builder()
                            .fila(numeroFila)
                            .motivo("Campos obligatorios vacíos")
                            .datos(datosRaw)
                            .build());
                    continue;
                }

                // Validar formato de email
                if (!email.toLowerCase().endsWith("@tecsup.edu.pe")) {
                    errores.add(CsvErrorDto.builder()
                            .fila(numeroFila)
                            .motivo("Email inválido (debe ser @tecsup.edu.pe)")
                            .datos(datosRaw)
                            .build());
                    continue;
                }

                // Validar duplicado dentro del mismo CSV
                if (codigosEnArchivo.contains(codigo)) {
                    errores.add(CsvErrorDto.builder()
                            .fila(numeroFila)
                            .motivo("Código duplicado en el archivo: " + codigo)
                            .datos(datosRaw)
                            .build());
                    continue;
                }

                // Si ya existe en base de datos (por código o por correo), actualizar sus datos conservando el ID y su historial
                Optional<Alumno> alumnoExistente = studentRepositoryPort.findByCodigo(codigo);
                if (alumnoExistente.isEmpty() && !email.isEmpty()) {
                    alumnoExistente = studentRepositoryPort.findByEmail(email);
                }

                Alumno alumno;
                if (alumnoExistente.isPresent()) {
                    alumno = alumnoExistente.get();

                    // Registrar cambio de carrera si difiere (Punto 12)
                    if (alumno.getCarrera() != null && !alumno.getCarrera().equalsIgnoreCase(carrera)) {
                        historialesParaGuardar.add(AlumnoCarreraHistorialEntity.builder()
                                .alumnoId(alumno.getId())
                                .carrera(carrera)
                                .carreraAnterior(alumno.getCarrera())
                                .ciclo(semestre)
                                .fechaRegistro(LocalDateTime.now())
                                .motivo("Carga Masiva CSV")
                                .build());
                    }

                    alumno.setCodigo(codigo);
                    alumno.setNombre(nombre);
                    alumno.setApellido(apellido);
                    alumno.setEmail(email);

                    boolean mismoCiclo = alumno.getSemestre() != null && coincideCiclo(alumno.getSemestre(), semestre);
                    boolean eraEspecial = alumno.getCarreraTutoria() != null || "Especial".equalsIgnoreCase(alumno.getGrupo());

                    if (eraEspecial && mismoCiclo) {
                        // Dentro del mismo ciclo: NO borrar ni sobrescribir carrera_real ni carrera_tutoria
                        // Mantiene su asignación especial
                        if (alumno.getCarreraTutoria() != null) {
                            alumno.setCarrera(alumno.getCarreraTutoria());
                        }
                    } else {
                        // Ciclo nuevo o alumno normal: actualiza carrera desde CSV y limpia condición especial
                        alumno.setCarrera(carrera);
                        alumno.setSemestre(semestre);
                        alumno.setGrupo(grupo);
                        alumno.setCarreraReal(null);
                        alumno.setCarreraTutoria(null);
                        alumno.setCicloTutoria(null);
                        alumno.setSeccionTutoria(null);
                        alumno.setTutorId(null);
                    }

                    // Reactivación automática si estaba suspendido
                    alumno.setEstado(EstadoAlumno.ACTIVO);
                    actualizadosCount++;
                } else {
                    if (!permitirNuevos) {
                        // El admin decidió no crear alumnos nuevos no coincidentes (solo corregir existentes)
                        continue;
                    }

                    // Validar duplicado en base de datos (email) solo si es un alumno nuevo
                    if (studentRepositoryPort.existsByEmail(email)) {
                        errores.add(CsvErrorDto.builder()
                                .fila(numeroFila)
                                .motivo("Ya existe un alumno con email " + email + " en el sistema")
                                .datos(datosRaw)
                                .build());
                        continue;
                    }

                    alumno = Alumno.builder()
                            .codigo(codigo)
                            .nombre(nombre)
                            .apellido(apellido)
                            .email(email)
                            .carrera(carrera)
                            .semestre(semestre)
                            .grupo(grupo)
                            .estado(EstadoAlumno.ACTIVO)
                            .build();
                    nuevosCount++;
                }

                codigosEnArchivo.add(codigo);
                emailsEnArchivo.add(email.toLowerCase());
                semestresEnCsv.add(semestre);
                alumnosValidos.add(alumno);
            }

        } catch (BadRequestException e) {
            throw e;
        } catch (CsvValidationException | java.io.IOException e) {
            throw new BadRequestException("Error al leer el archivo CSV: " + e.getMessage());
        }

        int guardados = 0;
        int suspendidos = 0;
        if (!alumnosValidos.isEmpty()) {
            List<Alumno> persistidos = studentRepositoryPort.saveAll(alumnosValidos);
            guardados = persistidos.size();

            // Guardar registros de historial de carreras si aplica
            if (carreraHistorialRepository != null) {
                for (AlumnoCarreraHistorialEntity h : historialesParaGuardar) {
                    carreraHistorialRepository.save(h);
                }
                // Para los nuevos que no tenían id previo
                for (Alumno p : persistidos) {
                    if (p.getId() != null) {
                        boolean yaTiene = !carreraHistorialRepository.findByAlumnoIdOrderByFechaRegistroAsc(p.getId()).isEmpty();
                        if (!yaTiene) {
                            carreraHistorialRepository.save(AlumnoCarreraHistorialEntity.builder()
                                    .alumnoId(p.getId())
                                    .carrera(p.getCarrera())
                                    .carreraAnterior(null)
                                    .ciclo(p.getSemestre())
                                    .fechaRegistro(LocalDateTime.now())
                                    .motivo("Registro inicial CSV")
                                    .build());
                        }
                    }
                }
            }

            // SUSPENSIÓN TEMPORAL de los alumnos que no aparecen en el archivo
            List<Alumno> todos = studentRepositoryPort.findAll();
            List<Alumno> aSuspender = new ArrayList<>();

            for (Alumno al : todos) {
                String cod = al.getCodigo();
                String em = al.getEmail() != null ? al.getEmail().trim().toLowerCase() : "";

                // Si está en el archivo que se acaba de cargar, ya fue procesado y está activo
                if ((cod != null && codigosEnArchivo.contains(cod)) || emailsEnArchivo.contains(em)) {
                    continue;
                }

                // Excepción: no se suspende a un alumno que tenga una asignación como Alumno Especial vigente en el ciclo actual
                boolean esEspecial = esAlumnoEspecial(al);
                boolean vigente = esEspecial && tieneAsignacionVigente(al, semestresEnCsv);

                if (vigente) {
                    continue;
                }

                // Si no vino en el archivo y no tiene asignación vigente como alumno especial, pasa a suspensión temporal
                if (al.getEstado() != EstadoAlumno.SUSPENDIDO) {
                    al.setEstado(EstadoAlumno.SUSPENDIDO);
                    aSuspender.add(al);
                }
            }

            if (!aSuspender.isEmpty()) {
                studentRepositoryPort.saveAll(aSuspender);
                suspendidos = aSuspender.size();
            }
        }

        return CsvUploadResponseDto.builder()
                .totalProcesados(totalFilas)
                .guardados(guardados)
                .suspendidos(suspendidos)
                .nuevos(nuevosCount)
                .actualizados(actualizadosCount)
                .errores(errores.size())
                .detalleErrores(errores)
                .exitoso(guardados > 0 && errores.isEmpty())
                .build();
    }

    private boolean esAlumnoEspecial(Alumno alumno) {
        if (alumno == null) return false;
        boolean grupoEspecial = alumno.getGrupo() != null && alumno.getGrupo().equalsIgnoreCase("Especial");
        boolean tieneTutor = alumno.getTutorId() != null;
        boolean tieneCarreraTutoria = alumno.getCarreraTutoria() != null && !alumno.getCarreraTutoria().trim().isEmpty();
        return grupoEspecial || tieneTutor || tieneCarreraTutoria;
    }

    private boolean tieneAsignacionVigente(Alumno alumno, Set<String> semestresEnCsv) {
        if (alumno == null || semestresEnCsv == null || semestresEnCsv.isEmpty()) {
            return false;
        }
        if (alumno.getTutorId() == null && alumno.getCarreraTutoria() == null) {
            return false;
        }
        String cicloRef = (alumno.getCicloTutoria() != null && !alumno.getCicloTutoria().trim().isEmpty())
                ? alumno.getCicloTutoria().trim()
                : (alumno.getSemestre() != null ? alumno.getSemestre().trim() : null);
        if (cicloRef == null || cicloRef.isEmpty()) {
            return false;
        }
        for (String semCsv : semestresEnCsv) {
            if (coincideCiclo(cicloRef, semCsv)) {
                return true;
            }
        }
        return false;
    }

    private boolean coincideCiclo(String ciclo1, String ciclo2) {
        if (ciclo1 == null || ciclo2 == null) return false;
        String c1 = ciclo1.trim();
        String c2 = ciclo2.trim();
        if (c1.equalsIgnoreCase(c2)) return true;

        String norm1 = normalizarCiclo(c1);
        String norm2 = normalizarCiclo(c2);
        return norm1 != null && norm1.equals(norm2);
    }

    private String normalizarCiclo(String ciclo) {
        if (ciclo == null) return null;
        String c = ciclo.trim().toUpperCase().replace("CICLO", "").trim();
        return switch (c) {
            case "1", "I" -> "1";
            case "2", "II" -> "2";
            case "3", "III" -> "3";
            case "4", "IV" -> "4";
            case "5", "V" -> "5";
            case "6", "VI" -> "6";
            default -> c;
        };
    }

    @Override
    public CsvPreviewResponseDto preview(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("El archivo CSV está vacío");
        }

        List<CsvErrorDto> errores = new ArrayList<>();
        List<CsvNoCoincidenteDto> noCoincidentes = new ArrayList<>();
        Set<String> codigosEnArchivo = new HashSet<>();
        Set<String> emailsEnArchivo = new HashSet<>();
        Set<String> semestresEnCsv = new HashSet<>();
        int totalFilas = 0;
        int nuevosCount = 0;
        int actualizadosCount = 0;

        try (CSVReader reader = new CSVReader(
                new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8))) {

            String[] cabecera = reader.readNext();
            if (cabecera == null) {
                throw new BadRequestException("El archivo CSV no tiene encabezado ni datos");
            }

            String[] fila;
            int numeroFila = 1;

            while ((fila = reader.readNext()) != null) {
                numeroFila++;
                totalFilas++;
                String datosRaw = String.join(",", fila);

                if (fila.length < CABECERA.length) {
                    errores.add(CsvErrorDto.builder()
                            .fila(numeroFila)
                            .motivo("Columnas insuficientes (se esperaban " + CABECERA.length + ")")
                            .datos(datosRaw)
                            .build());
                    continue;
                }

                String codigo   = fila[0].trim();
                String nombre   = fila[1].trim();
                String apellido = fila[2].trim();
                String email    = fila[3].trim();
                String carrera  = fila[4].trim();
                String semestre = fila[5].trim();
                String grupo    = fila[6].trim();

                // Validar campos vacíos
                if (codigo.isEmpty() || nombre.isEmpty() || apellido.isEmpty()
                        || email.isEmpty() || carrera.isEmpty()
                        || semestre.isEmpty() || grupo.isEmpty()) {
                    errores.add(CsvErrorDto.builder()
                            .fila(numeroFila)
                            .motivo("Campos obligatorios vacíos")
                            .datos(datosRaw)
                            .build());
                    continue;
                }

                // Validar formato de email
                if (!email.toLowerCase().endsWith("@tecsup.edu.pe")) {
                    errores.add(CsvErrorDto.builder()
                            .fila(numeroFila)
                            .motivo("Email inválido (debe ser @tecsup.edu.pe)")
                            .datos(datosRaw)
                            .build());
                    continue;
                }

                // Validar duplicado dentro del mismo CSV
                if (codigosEnArchivo.contains(codigo)) {
                    errores.add(CsvErrorDto.builder()
                            .fila(numeroFila)
                            .motivo("Código duplicado en el archivo: " + codigo)
                            .datos(datosRaw)
                            .build());
                    continue;
                }

                // Simular si es nuevo o existente
                Optional<Alumno> alumnoExistente = studentRepositoryPort.findByCodigo(codigo);
                if (alumnoExistente.isEmpty() && !email.isEmpty()) {
                    alumnoExistente = studentRepositoryPort.findByEmail(email);
                }

                if (alumnoExistente.isPresent()) {
                    actualizadosCount++;
                } else {
                    if (studentRepositoryPort.existsByEmail(email)) {
                        errores.add(CsvErrorDto.builder()
                                .fila(numeroFila)
                                .motivo("Ya existe un alumno con email " + email + " en el sistema")
                                .datos(datosRaw)
                                .build());
                        continue;
                    }
                    nuevosCount++;
                    noCoincidentes.add(CsvNoCoincidenteDto.builder()
                            .fila(numeroFila)
                            .codigo(codigo)
                            .nombre(nombre)
                            .apellido(apellido)
                            .email(email)
                            .carrera(carrera)
                            .semestre(semestre)
                            .grupo(grupo)
                            .build());
                }

                codigosEnArchivo.add(codigo);
                emailsEnArchivo.add(email.toLowerCase());
                semestresEnCsv.add(semestre);
            }

        } catch (BadRequestException e) {
            throw e;
        } catch (CsvValidationException | java.io.IOException e) {
            throw new BadRequestException("Error al leer el archivo CSV: " + e.getMessage());
        }

        // Calcular cuántos pasarían a suspensión temporal (sin persistir nada)
        int suspendidosCount = 0;
        if (!codigosEnArchivo.isEmpty()) {
            List<Alumno> todos = studentRepositoryPort.findAll();
            for (Alumno al : todos) {
                String cod = al.getCodigo();
                String em = al.getEmail() != null ? al.getEmail().trim().toLowerCase() : "";

                if ((cod != null && codigosEnArchivo.contains(cod)) || emailsEnArchivo.contains(em)) {
                    continue;
                }

                boolean esEspecial = esAlumnoEspecial(al);
                boolean vigente = esEspecial && tieneAsignacionVigente(al, semestresEnCsv);

                if (vigente) {
                    continue;
                }

                if (al.getEstado() != EstadoAlumno.SUSPENDIDO) {
                    suspendidosCount++;
                }
            }
        }

        return CsvPreviewResponseDto.builder()
                .totalFilas(totalFilas)
                .nuevos(nuevosCount)
                .actualizados(actualizadosCount)
                .suspendidos(suspendidosCount)
                .errores(errores.size())
                .detalleErrores(errores)
                .noCoincidentes(noCoincidentes)
                .build();
    }

    @Override
    public byte[] generarPlantilla() {
        String contenido = String.join(",", CABECERA) + "\n"
                + "2024001,Juana,Perez Lopez,jperez@tecsup.edu.pe,Software,2024-1,A\n";
        return contenido.getBytes(StandardCharsets.UTF_8);
    }
}
