package com.tecsup.smre.student.domain.port.in;

import com.tecsup.smre.auth.domain.model.Usuario;
import com.tecsup.smre.student.application.dto.request.CorregirAlumnoRequest;
import com.tecsup.smre.student.application.dto.request.CrearAlumnoEspecialRequest;
import com.tecsup.smre.student.application.dto.request.StudentRequest;
import com.tecsup.smre.student.application.dto.response.AlumnoAuditLogDto;
import com.tecsup.smre.student.application.dto.response.AlumnoCarreraHistorialDto;
import com.tecsup.smre.student.application.dto.response.StudentResponse;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Optional;

public interface ManageStudentUseCase {
    List<StudentResponse> findAll();
    List<StudentResponse> findByEstado(com.tecsup.smre.student.domain.model.EstadoAlumno estado);
    Optional<StudentResponse> findById(Long id);
    Optional<StudentResponse> findByCodigo(String codigo);
    StudentResponse create(StudentRequest request);
    List<StudentResponse> uploadCsv(MultipartFile file);
    StudentResponse corregir(Long id, CorregirAlumnoRequest request, Usuario solicitante);
    List<AlumnoCarreraHistorialDto> getHistorialCarreras(Long alumnoId);
    List<AlumnoAuditLogDto> getAuditLogs(Long alumnoId);
    StudentResponse asignarAlumnoEspecial(Long id, com.tecsup.smre.student.application.dto.request.AsignarAlumnoEspecialRequest request, Usuario solicitante);
    StudentResponse crearAlumnoEspecial(CrearAlumnoEspecialRequest request, Usuario solicitante);
}

