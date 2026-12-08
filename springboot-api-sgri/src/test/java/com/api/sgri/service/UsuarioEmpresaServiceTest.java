package com.api.sgri.service;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.api.sgri.dto.UsuarioEmpresaDTO;
import com.api.sgri.exception.BadRequestException;
import com.api.sgri.exception.DuplicateUserException;
import com.api.sgri.mapper.UsuarioEmpresaMapper;
import com.api.sgri.model.UsuarioEmpresa;
import com.api.sgri.repository.UsuarioEmpresaRepository;

@ExtendWith(MockitoExtension.class)
class UsuarioEmpresaServiceTest {

    private static final String PASSWORD_VALIDA = "Segura#2026";

    @Mock
    private UsuarioEmpresaRepository usuarioEmpresaRepository;

    @Mock
    private UsuarioEmpresaMapper usuarioEmpresaMapper;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UsuarioEmpresaService usuarioEmpresaService;

    private UsuarioEmpresaDTO registroValido() {
        UsuarioEmpresaDTO dto = new UsuarioEmpresaDTO();
        dto.setNombre("Ana");
        dto.setApellido("Pérez");
        dto.setEmail("ana@empresa.com");
        dto.setUserName("aperez");
        dto.setLegajo(1234);
        dto.setCargo("Gerente");
        dto.setDepartamento("Compras");
        dto.setPassword(PASSWORD_VALIDA);
        return dto;
    }

    @Test
    void registraUnUsuarioConDatosValidos() throws Exception {
        when(passwordEncoder.encode(PASSWORD_VALIDA)).thenReturn("hash");

        usuarioEmpresaService.crearUsuarioEmpresa(registroValido());

        verify(usuarioEmpresaRepository).save(any(UsuarioEmpresa.class));
    }

    @ParameterizedTest
    @ValueSource(strings = { "Corta#1", "sinmayuscula#1", "SINMINUSCULA#1", "SinNumero#", "SinEspecial1" })
    void rechazaPasswordsQueNoCumplenLaPolitica(String password) {
        UsuarioEmpresaDTO dto = registroValido();
        dto.setPassword(password);

        assertThatThrownBy(() -> usuarioEmpresaService.crearUsuarioEmpresa(dto))
                .isInstanceOf(BadRequestException.class)
                .hasMessage(UsuarioEmpresaService.MENSAJE_PASSWORD_INSEGURA);
        verify(usuarioEmpresaRepository, never()).save(any());
    }

    @Test
    void rechazaPasswordsDeMasDe72Bytes() {
        UsuarioEmpresaDTO dto = registroValido();
        dto.setPassword("Aa1#" + "x".repeat(69));

        assertThatThrownBy(() -> usuarioEmpresaService.crearUsuarioEmpresa(dto))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("La contraseña no puede superar los 72 caracteres");
    }

    @Test
    void rechazaCamposObligatoriosVacios() {
        UsuarioEmpresaDTO dto = registroValido();
        dto.setNombre("   ");

        assertThatThrownBy(() -> usuarioEmpresaService.crearUsuarioEmpresa(dto))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Todos los campos son obligatorios");
    }

    @Test
    void rechazaEmailConFormatoInvalido() {
        UsuarioEmpresaDTO dto = registroValido();
        dto.setEmail("ana-empresa.com");

        assertThatThrownBy(() -> usuarioEmpresaService.crearUsuarioEmpresa(dto))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("El email no tiene un formato válido");
    }

    @Test
    void rechazaLegajoNoPositivo() {
        UsuarioEmpresaDTO dto = registroValido();
        dto.setLegajo(0);

        assertThatThrownBy(() -> usuarioEmpresaService.crearUsuarioEmpresa(dto))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("El legajo debe ser un número positivo");
    }

    @Test
    void rechazaUnUsuarioDuplicado() {
        when(usuarioEmpresaRepository.existsByEmail("ana@empresa.com")).thenReturn(true);

        assertThatThrownBy(() -> usuarioEmpresaService.crearUsuarioEmpresa(registroValido()))
                .isInstanceOf(DuplicateUserException.class);
        verify(usuarioEmpresaRepository, never()).save(any());
    }

    @Test
    void alActualizarRechazaUnaPasswordInsegura() {
        UsuarioEmpresaDTO dto = registroValido();
        dto.setPassword("debil");

        assertThatThrownBy(() -> usuarioEmpresaService.updateUsuarioEmpresa(usuarioExistente(), dto))
                .isInstanceOf(BadRequestException.class)
                .hasMessage(UsuarioEmpresaService.MENSAJE_PASSWORD_INSEGURA);
        verify(usuarioEmpresaRepository, never()).save(any());
    }

    @Test
    void alActualizarSinPasswordNoLaValidaNiLaCambia() throws Exception {
        UsuarioEmpresa existente = usuarioExistente();
        UsuarioEmpresaDTO dto = registroValido();
        dto.setPassword("");

        usuarioEmpresaService.updateUsuarioEmpresa(existente, dto);

        verify(passwordEncoder, never()).encode(any());
        verify(usuarioEmpresaRepository).save(existente);
    }

    private UsuarioEmpresa usuarioExistente() {
        UsuarioEmpresa usuario = new UsuarioEmpresa();
        usuario.setEmail("ana@empresa.com");
        usuario.setUserName("aperez");
        usuario.setLegajo(1234);
        usuario.setPassword("hash-actual");
        return usuario;
    }
}
