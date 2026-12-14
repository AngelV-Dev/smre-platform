package com.tecsup.smre.user.infrastructure.adapter.out.persistence;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "tutor_periodo_log")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TutorPeriodoLogEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "tutor_id", nullable = false)
    private Long tutorId;

    @Column(name = "tutor_email", nullable = false, length = 150)
    private String tutorEmail;

    @Column(name = "tutor_nombre", length = 200)
    private String tutorNombre;

    @Column(name = "periodo", nullable = false, length = 20)
    private String periodo;

    @Column(name = "accion", nullable = false, length = 30)
    private String accion;

    @Column(name = "realizado_por", nullable = false, length = 150)
    private String realizadoPor;

    @Column(name = "fecha", nullable = false)
    private LocalDateTime fecha;

    @Column(name = "detalle", length = 500)
    private String detalle;
}
