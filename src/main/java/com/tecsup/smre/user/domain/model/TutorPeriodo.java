package com.tecsup.smre.user.domain.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TutorPeriodo {
    private Long id;
    private Long tutorId;
    private String periodo;
    private boolean habilitado;
}
