package com.api.sgri.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import com.api.sgri.model.Requerimiento;

public interface RequerimientoRepository extends JpaRepository<Requerimiento, Long>, JpaSpecificationExecutor<Requerimiento> {
    Optional<Requerimiento> findById(Long requerimientoId);

    boolean existsByCodigo(String codigo);
}
