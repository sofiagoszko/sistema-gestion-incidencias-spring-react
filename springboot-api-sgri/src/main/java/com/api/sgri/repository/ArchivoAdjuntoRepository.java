package com.api.sgri.repository;

import com.api.sgri.model.ArchivoAdjunto;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ArchivoAdjuntoRepository extends JpaRepository<ArchivoAdjunto, Long> {
    List<ArchivoAdjunto> findByRequerimiento_Id(Long requerimientoID);

    List<ArchivoAdjunto> nombre(String nombre);

    Optional<ArchivoAdjunto> findByIdAndRequerimiento_Id(Long id, Long requerimientoId);
}
