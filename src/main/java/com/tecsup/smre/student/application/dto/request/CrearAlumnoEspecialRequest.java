package com.tecsup.smre.student.application.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CrearAlumnoEspecialRequest {

    @NotBlank(message = "El código del alumno es obligatorio")
    private String codigo;

    @NotBlank(message = "El nombre es obligatorio")
    private String nombre;

    @NotBlank(message = "El apellido es obligatorio")
    private String apellido;

    @NotBlank(message = "El correo institucional es obligatorio")
    @Email(message = "Formato de correo inválido")
    private String email;

    @NotBlank(message = "La carrera de origen es obligatoria")
    private String carreraReal;

    @NotBlank(message = "La carrera donde hará la tutoría es obligatoria")
    private String carreraTutoria;

    @NotBlank(message = "El ciclo de tutoría es obligatorio")
    private String ciclo;

    @NotBlank(message = "La sección de tutoría es obligatoria")
    private String seccion;

    private Integer edad;
}
