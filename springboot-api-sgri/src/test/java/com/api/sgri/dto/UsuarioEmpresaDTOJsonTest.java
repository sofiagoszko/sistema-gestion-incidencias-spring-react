package com.api.sgri.dto;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import com.api.sgri.mapper.UsuarioEmpresaMapper;
import com.api.sgri.model.UsuarioEmpresa;
import com.fasterxml.jackson.databind.ObjectMapper;

class UsuarioEmpresaDTOJsonTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void laRespuestaNoIncluyeLaPassword() throws Exception {
        UsuarioEmpresa usuario = new UsuarioEmpresa();
        usuario.setId(1L);
        usuario.setEmail("usuario@empresa.com");
        usuario.setPassword("$2a$10$hashDePrueba");

        String json = objectMapper.writeValueAsString(new UsuarioEmpresaMapper().toDTO(usuario));

        assertThat(json).contains("usuario@empresa.com").doesNotContain("password").doesNotContain("hashDePrueba");
    }
}
