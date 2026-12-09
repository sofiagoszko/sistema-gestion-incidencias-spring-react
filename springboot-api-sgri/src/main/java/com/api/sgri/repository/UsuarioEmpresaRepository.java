package com.api.sgri.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.api.sgri.model.UsuarioEmpresa;

@Repository
public interface UsuarioEmpresaRepository extends JpaRepository<UsuarioEmpresa, Long> {

    Optional<UsuarioEmpresa> findByUserName(String userName);
    boolean existsByUserName(String userName);

    boolean existsByLegajo(int legajo);

    boolean existsByEmail(String email);
}
