package com.api.sgri.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import com.api.sgri.model.Requerimiento;

public interface RequerimientoRepository extends JpaRepository<Requerimiento, Long>, JpaSpecificationExecutor<Requerimiento> {

    boolean existsByCodigo(String codigo);
}
