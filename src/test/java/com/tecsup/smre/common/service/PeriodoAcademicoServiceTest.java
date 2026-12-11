package com.tecsup.smre.common.service;

import com.tecsup.smre.common.infrastructure.persistence.ConfiguracionSistemaEntity;
import com.tecsup.smre.common.infrastructure.persistence.JpaConfiguracionSistemaRepository;
import com.tecsup.smre.exception.BadRequestException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class PeriodoAcademicoServiceTest {

    private PeriodoAcademicoService service;

    @BeforeEach
    void setUp() {
        service = new PeriodoAcademicoService();
    }

    @Test
    void normalizadorFormatosEquivalentes() {
        String esperado1 = "2026-I";
        assertEquals(esperado1, service.normalizar("2026-1"));
        assertEquals(esperado1, service.normalizar("2026-I"));
        assertEquals(esperado1, service.normalizar("2026 - 1"));
        assertEquals(esperado1, service.normalizar("2026-i"));
        assertEquals(esperado1, service.normalizar("2026-01"));
        assertEquals(esperado1, service.normalizar(" 2026 / 1 "));

        String esperado2 = "2026-II";
        assertEquals(esperado2, service.normalizar("2026-2"));
        assertEquals(esperado2, service.normalizar("2026-II"));
        assertEquals(esperado2, service.normalizar("2026 - 2"));
        assertEquals(esperado2, service.normalizar("2026-ii"));
        assertEquals(esperado2, service.normalizar("2026-02"));
    }

    @Test
    void siguientePeriodoSecuencia() {
        assertEquals("2026-II", service.getSiguientePeriodo("2026-I"));
        assertEquals("2026-II", service.getSiguientePeriodo("2026-1"));
        assertEquals("2027-I", service.getSiguientePeriodo("2026-II"));
        assertEquals("2027-I", service.getSiguientePeriodo("2026-2"));
        assertEquals("2027-II", service.getSiguientePeriodo("2027-I"));
    }

    @Test
    void sonEquivalentesComparacion() {
        assertTrue(service.sonEquivalentes("2026-1", "2026-I"));
        assertTrue(service.sonEquivalentes("2026 - 1", "2026-i"));
        assertTrue(service.sonEquivalentes("2026-02", "2026-II"));
        assertFalse(service.sonEquivalentes("2026-I", "2026-II"));
    }

    @Test
    @DisplayName("Periodo activo inicial debe ser 2026-II cuando la BD está vacía")
    void periodoActivoInicialEs2026II() {
        JpaConfiguracionSistemaRepository repo = mock(JpaConfiguracionSistemaRepository.class);
        when(repo.findById("PERIODO_ACTIVO")).thenReturn(Optional.empty());

        PeriodoAcademicoService persistentService = new PeriodoAcademicoService(repo);
        String activo = persistentService.getPeriodoActivo();

        assertEquals("2026-II", activo);
        assertEquals("2026-II", persistentService.getPeriodoActual());
        verify(repo).save(any(ConfiguracionSistemaEntity.class));
    }

    @Test
    @DisplayName("Actualizar periodo activo debe normalizar y persistir")
    void actualizarPeriodoActivoPersisteNormalizado() {
        JpaConfiguracionSistemaRepository repo = mock(JpaConfiguracionSistemaRepository.class);
        PeriodoAcademicoService persistentService = new PeriodoAcademicoService(repo);

        String guardado = persistentService.setPeriodoActivo("2027-1", "admin@tecsup.edu.pe");

        assertEquals("2027-I", guardado);
        verify(repo).save(argThat(entity ->
                "PERIODO_ACTIVO".equals(entity.getClave()) &&
                "2027-I".equals(entity.getValor()) &&
                "admin@tecsup.edu.pe".equals(entity.getActualizadoPor())
        ));
    }

    @Test
    @DisplayName("Periodo con formato inválido debe lanzar BadRequestException")
    void periodoInvalidoLanzaExcepcion() {
        assertThrows(BadRequestException.class, () -> service.setPeriodoActivo("periodo_invalido", "admin"));
        assertThrows(BadRequestException.class, () -> service.setPeriodoActivo("", "admin"));
        assertThrows(BadRequestException.class, () -> service.setPeriodoActivo(null, "admin"));
    }
}
