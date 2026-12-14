package com.tecsup.smre.student.application.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AsignarAlumnoEspecialRequest {

    @NotBlank(message = "La carrera a la que pertenece es obligatoria")
    private String carreraReal;

    @NotBlank(message = "La carrera con la que hará las tutorías es obligatoria")
    private String carreraTutoria;

    @NotBlank(message = "El ciclo de tutoría es obligatorio")
    private String ciclo;

    @NotBlank(message = "La sección de tutoría es obligatoria")
    private String seccion;
}
