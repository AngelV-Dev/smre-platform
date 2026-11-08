package com.tecsup.smre.result.domain.port.in;

import com.tecsup.smre.auth.domain.model.Usuario;

public interface ExportarHistorialAlumnoUseCase {
    byte[] exportarHistorialAlumno(Long alumnoId, Usuario solicitante);
}
