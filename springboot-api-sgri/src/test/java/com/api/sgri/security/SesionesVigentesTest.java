package com.api.sgri.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import com.api.sgri.model.UsuarioEmpresa;
import com.api.sgri.repository.UsuarioEmpresaRepository;

class SesionesVigentesTest {

    private static final Instant CAMBIO = Instant.parse("2026-12-15T12:00:00Z");

    private final UsuarioEmpresaRepository repositorio = mock(UsuarioEmpresaRepository.class);
    private final SesionesVigentes sesionesVigentes = new SesionesVigentes(repositorio);

    private void existeUsuarioConTokensDesde(Instant desde) {
        UsuarioEmpresa usuario = new UsuarioEmpresa();
        usuario.setTokensValidosDesde(desde);
        when(repositorio.findById(7L)).thenReturn(Optional.of(usuario));
    }

    @Test
    void sinCambiosDePasswordElTokenEsVigente() {
        existeUsuarioConTokensDesde(null);

        assertThat(sesionesVigentes.estaVigente(7L, CAMBIO)).isTrue();
    }

    @Test
    void unTokenAnteriorAlCambioDePasswordNoEsVigente() {
        existeUsuarioConTokensDesde(CAMBIO);

        assertThat(sesionesVigentes.estaVigente(7L, CAMBIO.minusSeconds(1))).isFalse();
        assertThat(sesionesVigentes.estaVigente(7L, CAMBIO)).isTrue();
    }

    @Test
    void elTokenDeUnaCuentaBorradaNoEsVigente() {
        when(repositorio.findById(7L)).thenReturn(Optional.empty());

        assertThat(sesionesVigentes.estaVigente(7L, CAMBIO)).isFalse();
    }
}
