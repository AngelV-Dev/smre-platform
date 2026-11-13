package com.tecsup.smre.student.infrastructure.adapter.out.persistence;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "alumno_audit_logs")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AlumnoAuditLogEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "alumno_id", nullable = false)
    private Long alumnoId;

    @Column(name = "modificado_por_email", nullable = false, length = 255)
    private String modificadoPorEmail;

    @Column(name = "modificado_por_nombre", length = 255)
    private String modificadoPorNombre;

    @Column(name = "fecha_modificacion", nullable = false)
    private LocalDateTime fechaModificacion;

    @Column(name = "detalle_cambios", nullable = false, length = 1000)
    private String detalleCambios;
}
