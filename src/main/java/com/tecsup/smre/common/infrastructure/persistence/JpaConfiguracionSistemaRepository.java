package com.tecsup.smre.common.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface JpaConfiguracionSistemaRepository extends JpaRepository<ConfiguracionSistemaEntity, String> {
}
