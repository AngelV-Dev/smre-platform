package com.tecsup.smre.career.domain.service;

import com.tecsup.smre.assignment.domain.port.out.AssignmentRepositoryPort;
import com.tecsup.smre.career.application.dto.request.ActualizarDuracionCarreraRequest;
import com.tecsup.smre.career.application.dto.request.CrearCarreraRequest;
import com.tecsup.smre.career.application.dto.response.CarreraResponseDto;
import com.tecsup.smre.career.domain.model.Carrera;
import com.tecsup.smre.career.domain.port.in.ManageCarreraUseCase;
import com.tecsup.smre.career.domain.port.out.CarreraRepositoryPort;
import com.tecsup.smre.exception.BadRequestException;
import com.tecsup.smre.exception.ResourceNotFoundException;
import com.tecsup.smre.student.domain.port.out.StudentRepositoryPort;
import com.tecsup.smre.student.infrastructure.adapter.out.persistence.JpaAlumnoCarreraHistorialRepository;
import com.tecsup.smre.user.domain.port.out.TutorRepositoryPort;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.text.Normalizer;
import java.util.List;
import java.util.regex.Pattern;

@Service
public class CarreraService implements ManageCarreraUseCase {

    public static final int DURACION_DEFAULT = 6;
    public static final int SECCIONES_DEFAULT = 4;

    private final CarreraRepositoryPort carreraRepositoryPort;
    private final StudentRepositoryPort studentRepositoryPort;
    private final AssignmentRepositoryPort assignmentRepositoryPort;
    private final TutorRepositoryPort tutorRepositoryPort;
    private final JpaAlumnoCarreraHistorialRepository carreraHistorialRepository;

    public CarreraService(CarreraRepositoryPort carreraRepositoryPort,
                          @Autowired(required = false) StudentRepositoryPort studentRepositoryPort,
                          @Autowired(required = false) AssignmentRepositoryPort assignmentRepositoryPort,
                          @Autowired(required = false) TutorRepositoryPort tutorRepositoryPort,
                          @Autowired(required = false) JpaAlumnoCarreraHistorialRepository carreraHistorialRepository) {
        this.carreraRepositoryPort = carreraRepositoryPort;
        this.studentRepositoryPort = studentRepositoryPort;
        this.assignmentRepositoryPort = assignmentRepositoryPort;
        this.tutorRepositoryPort = tutorRepositoryPort;
        this.carreraHistorialRepository = carreraHistorialRepository;
    }

    public static String normalizar(String texto) {
        if (texto == null) return "";
        String clean = texto.trim().toLowerCase();
        String nfdNormalized = Normalizer.normalize(clean, Normalizer.Form.NFD);
        Pattern pattern = Pattern.compile("\\p{InCombiningDiacriticalMarks}+");
        return pattern.matcher(nfdNormalized).replaceAll("");
    }

    @Override
    public List<CarreraResponseDto> listarCarreras() {
        return carreraRepositoryPort.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    public CarreraResponseDto obtenerPorNombre(String nombre) {
        Carrera carrera = carreraRepositoryPort.findByNombre(nombre)
                .orElseThrow(() -> new ResourceNotFoundException("No se encontro la carrera: " + nombre));
        return toResponse(carrera);
    }

    @Override
    public CarreraResponseDto crearCarrera(CrearCarreraRequest request) {
        if (request == null || request.getNombre() == null || request.getNombre().isBlank()) {
            throw new BadRequestException("El nombre de la carrera no puede estar vacio");
        }
        String nombreTrim = request.getNombre().trim();
        String nombreNorm = normalizar(nombreTrim);

        boolean yaExiste = carreraRepositoryPort.findAll().stream()
                .anyMatch(c -> normalizar(c.getNombre()).equals(nombreNorm));
        if (yaExiste) {
            throw new BadRequestException("Ya existe una carrera con el nombre '" + nombreTrim + "'");
        }

        int duracion = request.getDuracionCiclos() != null && request.getDuracionCiclos() > 0
                ? request.getDuracionCiclos()
                : DURACION_DEFAULT;

        int secciones = request.getCantidadSecciones() != null
                ? request.getCantidadSecciones()
                : SECCIONES_DEFAULT;
        if (secciones < 1 || secciones > 10) {
            throw new BadRequestException("La cantidad de secciones debe estar entre 1 y 10");
        }

        Carrera nueva = carreraRepositoryPort.save(Carrera.builder()
                .nombre(nombreTrim)
                .duracionCiclos(duracion)
                .cantidadSecciones(secciones)
                .build());

        return toResponse(nueva);
    }

    @Override
    public void eliminarCarrera(Long id) {
        Carrera carrera = carreraRepositoryPort.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("No se encontro la carrera con id: " + id));

        String nombreNorm = normalizar(carrera.getNombre());

        // 1. Contar alumnos que la usan
        long conteoAlumnos = 0;
        if (studentRepositoryPort != null) {
            conteoAlumnos = studentRepositoryPort.findAll().stream()
                    .filter(a -> normalizar(a.getCarrera()).equals(nombreNorm)
                            || normalizar(a.getCarreraReal()).equals(nombreNorm)
                            || normalizar(a.getCarreraTutoria()).equals(nombreNorm))
                    .count();
        }

        // 2. Contar asignaciones que la usan
        long conteoAsignaciones = 0;
        if (assignmentRepositoryPort != null) {
            conteoAsignaciones = assignmentRepositoryPort.findAll().stream()
                    .filter(asg -> normalizar(asg.getEspecialidad()).equals(nombreNorm))
                    .count();
        }

        // 3. Contar tutores que la tienen en carreras
        long conteoTutores = 0;
        if (tutorRepositoryPort != null) {
            conteoTutores = tutorRepositoryPort.findAll().stream()
                    .filter(t -> t.getCarreras() != null && t.getCarreras().stream()
                            .anyMatch(c -> normalizar(c).equals(nombreNorm)))
                    .count();
        }

        // 4. Contar historial de carreras
        long conteoHistorial = 0;
        if (carreraHistorialRepository != null) {
            conteoHistorial = carreraHistorialRepository.findAll().stream()
                    .filter(h -> normalizar(h.getCarrera()).equals(nombreNorm)
                            || normalizar(h.getCarreraAnterior()).equals(nombreNorm))
                    .count();
        }

        long totalUso = conteoAlumnos + conteoAsignaciones + conteoTutores + conteoHistorial;
        if (totalUso > 0) {
            String detalleHistorial = conteoHistorial > 0 ? ", " + conteoHistorial + " en historial de carreras" : "";
            throw new BadRequestException("No se puede eliminar la carrera '" + carrera.getNombre() +
                    "' porque esta en uso por " + conteoAlumnos + " alumnos, " +
                    conteoAsignaciones + " asignaciones y " +
                    conteoTutores + " tutores" + detalleHistorial + ".");
        }

        carreraRepositoryPort.deleteById(id);
    }

    @Override
    public CarreraResponseDto actualizarDuracion(Long id, ActualizarDuracionCarreraRequest request) {
        Carrera carrera = carreraRepositoryPort.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("No se encontro la carrera con id: " + id));

        carrera.setDuracionCiclos(request.getDuracionCiclos());

        if (request.getCantidadSecciones() != null) {
            int nuevasSecciones = request.getCantidadSecciones();
            if (nuevasSecciones < 1 || nuevasSecciones > 10) {
                throw new BadRequestException("La cantidad de secciones debe estar entre 1 y 10");
            }
            char maxLetra = (char) ('A' + nuevasSecciones - 1);
            String nombreNorm = normalizar(carrera.getNombre());

            if (assignmentRepositoryPort != null) {
                List<String> conflictos = assignmentRepositoryPort.findAll().stream()
                        .filter(asg -> normalizar(asg.getEspecialidad()).equals(nombreNorm))
                        .filter(asg -> {
                            String g = asg.getGrupo() != null ? asg.getGrupo().trim().toUpperCase() : "";
                            return g.length() == 1 && g.charAt(0) >= 'A' && g.charAt(0) <= 'Z' && g.charAt(0) > maxLetra;
                        })
                        .map(asg -> String.format("Periodo %s - Ciclo %s - Sección %s (Tutor: %s)",
                                asg.getPeriodo() != null ? asg.getPeriodo() : "—",
                                asg.getCiclo() != null ? asg.getCiclo() : "—",
                                asg.getGrupo(),
                                asg.getTutorNombre() != null ? asg.getTutorNombre() : "ID " + asg.getTutorId()))
                        .toList();

                if (!conflictos.isEmpty()) {
                    throw new BadRequestException("No se puede reducir a " + nuevasSecciones +
                            " secciones (A-" + maxLetra + ") porque existen asignaciones en secciones que dejarían de existir: " +
                            String.join("; ", conflictos));
                }
            }
            carrera.setCantidadSecciones(nuevasSecciones);
        } else if (carrera.getCantidadSecciones() == null || carrera.getCantidadSecciones() < 1) {
            carrera.setCantidadSecciones(SECCIONES_DEFAULT);
        }

        Carrera updated = carreraRepositoryPort.save(carrera);
        return toResponse(updated);
    }

    @Override
    public int obtenerDuracionPorCarrera(String nombre) {
        if (nombre == null || nombre.isBlank()) {
            return DURACION_DEFAULT;
        }
        String nombreNorm = normalizar(nombre);
        return carreraRepositoryPort.findAll().stream()
                .filter(c -> normalizar(c.getNombre()).equals(nombreNorm))
                .findFirst()
                .map(Carrera::getDuracionCiclos)
                .filter(d -> d != null && d > 0)
                .orElse(DURACION_DEFAULT);
    }

    public Carrera asegurarCarrera(String nombre, int duracionCiclosDefault) {
        if (nombre == null || nombre.isBlank()) {
            return null;
        }
        String cleanNombre = nombre.trim();
        String norm = normalizar(cleanNombre);
        return carreraRepositoryPort.findAll().stream()
                .filter(c -> normalizar(c.getNombre()).equals(norm))
                .findFirst()
                .orElseGet(() -> carreraRepositoryPort.save(Carrera.builder()
                        .nombre(cleanNombre)
                        .duracionCiclos(duracionCiclosDefault > 0 ? duracionCiclosDefault : DURACION_DEFAULT)
                        .cantidadSecciones(SECCIONES_DEFAULT)
                        .build()));
    }

    private CarreraResponseDto toResponse(Carrera carrera) {
        int secciones = carrera.getCantidadSecciones() != null && carrera.getCantidadSecciones() >= 1
                ? carrera.getCantidadSecciones()
                : SECCIONES_DEFAULT;
        return CarreraResponseDto.builder()
                .id(carrera.getId())
                .nombre(carrera.getNombre())
                .duracionCiclos(carrera.getDuracionCiclos())
                .cantidadSecciones(secciones)
                .build();
    }
}