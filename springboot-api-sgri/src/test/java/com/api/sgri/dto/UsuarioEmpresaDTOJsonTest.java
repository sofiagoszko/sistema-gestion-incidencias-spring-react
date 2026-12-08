package com.api.sgri.dto;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import com.api.sgri.mapper.UsuarioEmpresaMapper;
import com.api.sgri.model.UsuarioEmpresa;
import com.fasterxml.jackson.databind.ObjectMapper;

class UsuarioEmpresaDTOJsonTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void elPasswordNoSeSerializaEnLaRespuesta() throws Exception {
        UsuarioEmpresaDTO dto = new UsuarioEmpresaDTO();
        dto.setId(1L);
        dto.setEmail("usuario@empresa.com");
        dto.setPassword("$2a$10$hashDePrueba");

        String json = objectMapper.writeValueAsString(dto);

        assertThat(json).doesNotContain("password").doesNotContain("hashDePrueba");
        assertThat(json).contains("usuario@empresa.com");
    }

    @Test
    void elPasswordSeAceptaEnElRequest() throws Exception {
        String json = "{\"email\":\"usuario@empresa.com\",\"password\":\"secreta\"}";

        UsuarioEmpresaDTO dto = objectMapper.readValue(json, UsuarioEmpresaDTO.class);

        assertThat(dto.getPassword()).isEqualTo("secreta");
    }

    @Test
    void elMapperNoCopiaElHashAlDTO() {
        UsuarioEmpresa usuario = new UsuarioEmpresa();
        usuario.setId(1L);
        usuario.setPassword("$2a$10$hashDePrueba");

        UsuarioEmpresaDTO dto = new UsuarioEmpresaMapper().toDTO(usuario);

        assertThat(dto.getPassword()).isNull();
    }
}
