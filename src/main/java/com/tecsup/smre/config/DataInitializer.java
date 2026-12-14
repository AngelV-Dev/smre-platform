package com.tecsup.smre.config;

import com.tecsup.smre.auth.domain.model.EmailMatriculado;
import com.tecsup.smre.auth.domain.model.Role;
import com.tecsup.smre.auth.domain.model.Usuario;
import com.tecsup.smre.auth.domain.port.out.EmailMatriculadoRepositoryPort;
import com.tecsup.smre.auth.domain.port.out.UsuarioRepositoryPort;
import com.tecsup.smre.career.domain.service.CarreraService;
import com.tecsup.smre.student.domain.port.out.StudentRepositoryPort;
import com.tecsup.smre.user.domain.model.Tutor;
import com.tecsup.smre.user.domain.port.out.PasswordEncoderPort;
import com.tecsup.smre.user.domain.port.out.TutorRepositoryPort;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Component
public class DataInitializer implements CommandLineRunner {

    private final UsuarioRepositoryPort usuarioRepositoryPort;
    private final TutorRepositoryPort tutorRepositoryPort;
    private final StudentRepositoryPort studentRepositoryPort;
    private final PasswordEncoderPort passwordEncoderPort;
    private final EmailMatriculadoRepositoryPort emailMatriculadoRepositoryPort;
    private final CarreraService carreraService;
    private final com.tecsup.smre.common.service.PeriodoAcademicoService periodoAcademicoService;
    private final com.tecsup.smre.user.domain.service.TutorService tutorService;

    public DataInitializer(UsuarioRepositoryPort usuarioRepositoryPort,
                           TutorRepositoryPort tutorRepositoryPort,
                           StudentRepositoryPort studentRepositoryPort,
                           PasswordEncoderPort passwordEncoderPort,
                           EmailMatriculadoRepositoryPort emailMatriculadoRepositoryPort,
                           CarreraService carreraService,
                           @org.springframework.beans.factory.annotation.Autowired(required = false) com.tecsup.smre.common.service.PeriodoAcademicoService periodoAcademicoService,
                           @org.springframework.beans.factory.annotation.Autowired(required = false) com.tecsup.smre.user.domain.service.TutorService tutorService) {
        this.usuarioRepositoryPort = usuarioRepositoryPort;
        this.tutorRepositoryPort = tutorRepositoryPort;
        this.studentRepositoryPort = studentRepositoryPort;
        this.passwordEncoderPort = passwordEncoderPort;
        this.emailMatriculadoRepositoryPort = emailMatriculadoRepositoryPort;
        this.carreraService = carreraService;
        this.periodoAcademicoService = periodoAcademicoService;
        this.tutorService = tutorService;
    }

    @Override
    public void run(String... args) throws Exception {
        if (periodoAcademicoService != null) {
            periodoAcademicoService.getPeriodoActivo(); // Inicializa 2026-II si no existe
        }

        // 0. Inicializar matrícula de correo permitido (solo Karina Salas)
        matricularEmailSiNoExiste("ksalas@tecsup.edu.pe");

        // 0.1 Inicializar Carreras por defecto con su duración en ciclos (4 o 6 ciclos)
        inicializarCarreras();

        // 1. Crear cuenta de Karina Salas (ADMIN_TUTOR) si no existe (login vía Google OAuth2)
        String randomPass = passwordEncoderPort.encode(UUID.randomUUID().toString());
        if (usuarioRepositoryPort.findByEmail("ksalas@tecsup.edu.pe").isEmpty()) {
            usuarioRepositoryPort.save(Usuario.builder()
                    .nombre("Karina Salas")
                    .email("ksalas@tecsup.edu.pe")
                    .password(randomPass)
                    .rol(Role.ADMIN_TUTOR)
                    .activo(true)
                    .build());
        }

        if (!tutorRepositoryPort.existsByEmail("ksalas@tecsup.edu.pe")) {
            tutorRepositoryPort.save(Tutor.builder()
                    .nombre("Karina")
                    .apellido("Salas")
                    .email("ksalas@tecsup.edu.pe")
                    .password(randomPass)
                    .telefono("999888777")
                    .rol(Role.ADMIN_TUTOR)
                    .activo(true)
                    .build());
        }

        // 2. Migración idempotente de asignaciones existentes y habilitación de Karina en periodo activo
        if (tutorService != null) {
            tutorService.migrarDesdeAsignaciones();
            tutorService.asegurarHabilitacionEnPeriodoActivo("ksalas@tecsup.edu.pe");
        }
    }

    private void matricularEmailSiNoExiste(String email) {
        if (!emailMatriculadoRepositoryPort.existsByEmail(email)) {
            emailMatriculadoRepositoryPort.save(EmailMatriculado.builder()
                    .email(email.toLowerCase())
                    .fechaRegistro(LocalDateTime.now())
                    .build());
        }
    }

    private void inicializarCarreras() {
        if (!carreraService.listarCarreras().isEmpty()) {
            return;
        }

        List<String> carreras6Ciclos = List.of(
                "Diseño y Desarrollo de Software",
                "Administración de Redes y Comunicaciones",
                "Electricidad Industrial con mención en Sistemas Eléctricos de Potencia",
                "Electrónica y Automatización Industrial",
                "Gestión y Mantenimiento de Maquinaria Pesada",
                "Mantenimiento y Gestión de Plantas Industriales",
                "Mecatrónica y Gestión Automotriz",
                "Operación de Plantas de Procesamiento de Minerales",
                "Operaciones Mineras",
                "Mecatrónica Industrial"
        );

        List<String> carreras4Ciclos = List.of(
                "Topografía y Geomática",
                "Marketing Digital Analítico",
                "Gestión de Seguridad y Salud en el Trabajo"
        );

        for (String c : carreras6Ciclos) {
            carreraService.asegurarCarrera(c, 6);
        }
        for (String c : carreras4Ciclos) {
            carreraService.asegurarCarrera(c, 4);
        }
    }
}
