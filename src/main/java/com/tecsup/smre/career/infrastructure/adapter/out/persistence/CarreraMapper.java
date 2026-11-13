package com.tecsup.smre.career.infrastructure.adapter.out.persistence;

import com.tecsup.smre.career.domain.model.Carrera;
import org.springframework.stereotype.Component;

@Component
public class CarreraMapper {

    public Carrera toDomain(CarreraEntity entity) {
        if (entity == null) return null;
        return Carrera.builder()
                .id(entity.getId())
                .nombre(entity.getNombre())
                .duracionCiclos(entity.getDuracionCiclos())
                .build();
    }

    public CarreraEntity toEntity(Carrera domain) {
        if (domain == null) return null;
        return CarreraEntity.builder()
                .id(domain.getId())
                .nombre(domain.getNombre())
                .duracionCiclos(domain.getDuracionCiclos())
                .build();
    }
}
