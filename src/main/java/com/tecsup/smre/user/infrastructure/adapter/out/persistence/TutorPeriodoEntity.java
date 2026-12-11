package com.tecsup.smre.user.infrastructure.adapter.out.persistence;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(
        name = "tutor_periodos",
        uniqueConstraints = @UniqueConstraint(name = "uk_tutor_periodo", columnNames = {"tutor_id", "periodo"})
)
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TutorPeriodoEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "tutor_id", nullable = false)
    private Long tutorId;

    @Column(name = "periodo", nullable = false, length = 20)
    private String periodo;

    @Column(name = "habilitado", nullable = false)
    private boolean habilitado;
}
