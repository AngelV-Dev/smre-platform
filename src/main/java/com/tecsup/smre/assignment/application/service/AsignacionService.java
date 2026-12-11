package com.tecsup.smre.assignment.application.service;

import com.tecsup.smre.assignment.application.dto.request.AssignmentRequest;
import com.tecsup.smre.assignment.application.dto.response.AssignmentResponse;
import com.tecsup.smre.assignment.domain.model.Assignment;
import com.tecsup.smre.assignment.domain.port.in.CrearAsignacionUseCase;
import com.tecsup.smre.assignment.domain.port.in.EliminarAsignacionUseCase;
import com.tecsup.smre.assignment.domain.port.in.ListarAsignacionesUseCase;
import com.tecsup.smre.assignment.domain.port.out.AssignmentRepositoryPort;
import com.tecsup.smre.common.service.PeriodoAcademicoService;
import com.tecsup.smre.exception.ResourceNotFoundException;
import com.tecsup.smre.user.domain.model.Tutor;
import com.tecsup.smre.user.domain.port.out.TutorRepositoryPort;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service // 👈 Le decimos a Spring que esta clase es un bean gestionado
public class AsignacionService implements CrearAsignacionUseCase, ListarAsignacionesUseCase, EliminarAsignacionUseCase {

    private final AssignmentRepositoryPort repositoryPort;
    private final TutorRepositoryPort tutorRepositoryPort;
    private final PeriodoAcademicoService periodoAcademicoService;

    public AsignacionService(AssignmentRepositoryPort repositoryPort, TutorRepositoryPort tutorRepositoryPort) {
        this(repositoryPort, tutorRepositoryPort, null);
    }

    @Autowired
    public AsignacionService(AssignmentRepositoryPort repositoryPort,
                             TutorRepositoryPort tutorRepositoryPort,
                             @Autowired(required = false) PeriodoAcademicoService periodoAcademicoService) {
        this.repositoryPort = repositoryPort;
        this.tutorRepositoryPort = tutorRepositoryPort;
        this.periodoAcademicoService = periodoAcademicoService != null ? periodoAcademicoService : new PeriodoAcademicoService();
    }

    @Override
    public AssignmentResponse crear(AssignmentRequest request) {
        Tutor tutor = tutorRepositoryPort.findById(request.getTutorId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No existe el tutor con id: " + request.getTutorId()));

        String periodoNormalizado = periodoAcademicoService.normalizar(request.getPeriodo());

        Assignment assignment = Assignment.builder()
                .tutorId(request.getTutorId())
                .tutorNombre(tutor.getNombre() + " " + tutor.getApellido()) // 👈 FIX: antes nunca se seteaba
                .periodo(periodoNormalizado)
                .especialidad(request.getEspecialidad())
                .ciclo(request.getCiclo())
                .grupo(request.getGrupo()) // 👈 Incluimos grupo
                .secciones(request.getSecciones())
                .build();

        Assignment saved = repositoryPort.save(assignment);
        return mapToResponse(saved);
    }

    @Override
    public List<AssignmentResponse> listarPorPeriodo(String periodo) {
        return repositoryPort.findAll().stream()
                .filter(a -> periodoAcademicoService.sonEquivalentes(a.getPeriodo(), periodo))
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Override
    public List<AssignmentResponse> listarTodo() {
        return repositoryPort.findAll().stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Override
    public void eliminar(Long id) {
        repositoryPort.deleteById(id);
    }

    // Método utilitario para mapear del Dominio al DTO de respuesta
    private AssignmentResponse mapToResponse(Assignment assignment) {
        return AssignmentResponse.builder()
                .id(assignment.getId())
                .tutorId(assignment.getTutorId())
                .tutorNombre(assignment.getTutorNombre())
                .periodo(assignment.getPeriodo())
                .especialidad(assignment.getEspecialidad())
                .ciclo(assignment.getCiclo())
                .grupo(assignment.getGrupo()) // 👈 Incluimos grupo
                .secciones(assignment.getSecciones())
                .build();
    }
}