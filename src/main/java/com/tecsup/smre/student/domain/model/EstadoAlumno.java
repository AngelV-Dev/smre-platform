package com.tecsup.smre.student.domain.model;

public enum EstadoAlumno {
    ACTIVO,
    SUSPENDIDO;

    public boolean isActivo() {
        return this == ACTIVO;
    }

    public boolean isSuspendido() {
        return this == SUSPENDIDO;
    }
}
