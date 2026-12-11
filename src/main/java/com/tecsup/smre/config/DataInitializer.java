package com.tecsup.smre.config;

import com.tecsup.smre.auth.domain.model.EmailMatriculado;
import com.tecsup.smre.auth.domain.model.Role;
import com.tecsup.smre.auth.domain.model.Usuario;
import com.tecsup.smre.auth.domain.port.out.EmailMatriculadoRepositoryPort;
import com.tecsup.smre.auth.domain.port.out.UsuarioRepositoryPort;
import com.tecsup.smre.career.domain.service.CarreraService;
import com.tecsup.smre.student.domain.model.Alumno;
import com.tecsup.smre.student.domain.port.out.StudentRepositoryPort;
import com.tecsup.smre.user.domain.model.Tutor;
import com.tecsup.smre.user.domain.port.out.PasswordEncoderPort;
import com.tecsup.smre.user.domain.port.out.TutorRepositoryPort;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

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

        String passAdmin = passwordEncoderPort.encode("admin123");
        String passTutor = passwordEncoderPort.encode("tutor123");

        // 0. Inicializar matrícula de correos permitidos
        matricularEmailSiNoExiste("admin@tecsup.edu.pe");
        matricularEmailSiNoExiste("tutor@tecsup.edu.pe");
        matricularEmailSiNoExiste("ksalas@tecsup.edu.pe");

        // 0.1 Inicializar Carreras por defecto con su duración en ciclos (4 o 6 ciclos)
        inicializarCarreras();

        // 1. Crear Administrador por defecto si no existe
        if (usuarioRepositoryPort.findByEmail("admin@tecsup.edu.pe").isEmpty()) {
            usuarioRepositoryPort.save(Usuario.builder()
                    .nombre("Administrador Principal")
                    .email("admin@tecsup.edu.pe")
                    .password(passAdmin)
                    .rol(Role.ADMIN)
                    .activo(true)
                    .build());
        }

        // 2. Crear Tutor por defecto si no existe
        if (usuarioRepositoryPort.findByEmail("tutor@tecsup.edu.pe").isEmpty()) {
            usuarioRepositoryPort.save(Usuario.builder()
                    .nombre("Juan Perez")
                    .email("tutor@tecsup.edu.pe")
                    .password(passTutor)
                    .rol(Role.TUTOR)
                    .activo(true)
                    .build());
        }

        if (!tutorRepositoryPort.existsByEmail("tutor@tecsup.edu.pe")) {
            tutorRepositoryPort.save(Tutor.builder()
                    .nombre("Juan")
                    .apellido("Perez")
                    .email("tutor@tecsup.edu.pe")
                    .password(passTutor)
                    .telefono("987654321")
                    .rol(Role.TUTOR)
                    .activo(true)
                    .build());
        }

        // 3. Crear usuario ksalas@tecsup.edu.pe con roles ADMIN y TUTOR
        if (usuarioRepositoryPort.findByEmail("ksalas@tecsup.edu.pe").isEmpty()) {
            usuarioRepositoryPort.save(Usuario.builder()
                    .nombre("Katherine Salas")
                    .email("ksalas@tecsup.edu.pe")
                    .password(passAdmin)
                    .rol(Role.ADMIN_TUTOR)
                    .activo(true)
                    .build());
        }

        if (!tutorRepositoryPort.existsByEmail("ksalas@tecsup.edu.pe")) {
            tutorRepositoryPort.save(Tutor.builder()
                    .nombre("Katherine")
                    .apellido("Salas")
                    .email("ksalas@tecsup.edu.pe")
                    .password(passAdmin)
                    .telefono("999888777")
                    .rol(Role.ADMIN_TUTOR)
                    .activo(true)
                    .build());
        }

        // 4. Crear Alumnos de prueba si la lista está vacía
        if (studentRepositoryPort.findAll().isEmpty()) {
            studentRepositoryPort.save(Alumno.builder()
                    .codigo("ALU001")
                    .nombre("Carlos")
                    .apellido("Mendoza")
                    .email("carlos.mendoza@tecsup.edu.pe")
                    .carrera("Diseño y Desarrollo de Software")
                    .semestre("IV")
                    .grupo("A")
                    .edad(20)
                    .build());

            studentRepositoryPort.save(Alumno.builder()
                    .codigo("ALU002")
                    .nombre("Maria")
                    .apellido("Lopez")
                    .email("maria.lopez@tecsup.edu.pe")
                    .carrera("Administración de Redes y Comunicaciones")
                    .semestre("IV")
                    .grupo("B")
                    .edad(21)
                    .build());
        }

        // 5. Migración idempotente de asignaciones existentes hacia tutor_periodos
        if (tutorService != null) {
            tutorService.migrarDesdeAsignaciones();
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
