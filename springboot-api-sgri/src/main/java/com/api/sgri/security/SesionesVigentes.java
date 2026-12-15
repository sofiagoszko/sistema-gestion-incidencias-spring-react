package com.api.sgri.security;

import java.time.Instant;

import org.springframework.stereotype.Component;

import com.api.sgri.repository.UsuarioEmpresaRepository;

@Component
public class SesionesVigentes {

    private final UsuarioEmpresaRepository usuarioEmpresaRepository;

    public SesionesVigentes(UsuarioEmpresaRepository usuarioEmpresaRepository) {
        this.usuarioEmpresaRepository = usuarioEmpresaRepository;
    }

    public boolean estaVigente(Long usuarioId, Instant emision) {
        return usuarioEmpresaRepository.findById(usuarioId)
                .map(usuario -> usuario.getTokensValidosDesde() == null
                        || !emision.isBefore(usuario.getTokensValidosDesde()))
                .orElse(false);
    }
}
