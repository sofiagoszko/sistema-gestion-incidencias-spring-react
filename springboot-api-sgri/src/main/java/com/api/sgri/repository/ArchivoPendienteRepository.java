package com.api.sgri.repository;

import java.time.Instant;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import com.api.sgri.model.ArchivoPendiente;

public interface ArchivoPendienteRepository extends JpaRepository<ArchivoPendiente, Long> {

    List<ArchivoPendiente> findTop100ByRegistradoBeforeAndIdGreaterThanOrderByIdAsc(Instant limite, Long ultimoId);

    @Transactional
    @Modifying
    @Query("delete from ArchivoPendiente p where p.id = :id")
    int eliminarPorId(@Param("id") Long id);
}
