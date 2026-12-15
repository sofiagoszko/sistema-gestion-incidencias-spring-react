package com.api.sgri.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import com.api.sgri.config.PropiedadesDePrueba;
import com.api.sgri.exception.TooManyRequestsException;
import com.api.sgri.exception.UnauthorizedException;
import com.api.sgri.jwt.JwtService;
import com.api.sgri.model.UsuarioEmpresa;
import com.api.sgri.security.LimitesDeAcceso;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UsuarioEmpresaService usuarioEmpresaService;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @InjectMocks
    private AuthService authService;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(authService, "limitesDeAcceso", new LimitesDeAcceso(PropiedadesDePrueba.crear()));
    }

    @Test
    void conCredencialesValidasDevuelveElToken() throws Exception {
        UsuarioEmpresa usuario = usuario();
        when(usuarioEmpresaService.getUsuarioEmpresaByUserName("aperez")).thenReturn(usuario);
        when(passwordEncoder.matches("Segura#2026", "hash-real")).thenReturn(true);
        when(jwtService.generar(usuario)).thenReturn("token");

        assertThat(authService.loginByCredentials("aperez", "Segura#2026")).isEqualTo("token");
    }

    @Test
    void usuarioInexistenteYPasswordIncorrectaFallanIgual() {
        when(usuarioEmpresaService.getUsuarioEmpresaByUserName("aperez")).thenReturn(usuario());
        when(usuarioEmpresaService.getUsuarioEmpresaByUserName("noexiste")).thenReturn(null);

        Throwable passwordIncorrecta = intentarLogin("aperez", "incorrecta");
        Throwable usuarioInexistente = intentarLogin("noexiste", "incorrecta");

        assertThat(passwordIncorrecta).isInstanceOf(UnauthorizedException.class);
        assertThat(usuarioInexistente)
                .isInstanceOf(UnauthorizedException.class)
                .hasMessage(passwordIncorrecta.getMessage());
        verify(jwtService, never()).generar(any());
    }

    @Test
    void conUsuarioInexistenteIgualComparaUnHashParaNoRevelarloPorTiempo() {
        when(usuarioEmpresaService.getUsuarioEmpresaByUserName("noexiste")).thenReturn(null);

        intentarLogin("noexiste", "incorrecta");

        verify(passwordEncoder).matches(eq("incorrecta"), any());
    }

    @Test
    void superadosLosIntentosFallidosBloqueaAlUsuarioSinVerificarLaPassword() {
        when(usuarioEmpresaService.getUsuarioEmpresaByUserName(anyString())).thenReturn(usuario());
        for (int i = 0; i < 3; i++) {
            intentarLogin("aperez", "incorrecta");
        }

        assertThatThrownBy(() -> authService.loginByCredentials("APerez", "Segura#2026"))
                .isInstanceOf(TooManyRequestsException.class);
        verify(passwordEncoder, never()).matches("Segura#2026", "hash-real");
    }

    @Test
    void lasVariantesDelNombreQueLleganALaMismaCuentaCompartenElLimite() {
        when(usuarioEmpresaService.getUsuarioEmpresaByUserName(anyString())).thenReturn(usuario());
        intentarLogin("aperez", "incorrecta");
        intentarLogin("apérez", "incorrecta");
        intentarLogin("àperez", "incorrecta");

        assertThat(intentarLogin("APÉREZ", "incorrecta")).isInstanceOf(TooManyRequestsException.class);
    }

    @Test
    void unUsuarioInexistenteSeBloqueaIgualQueUnoExistente() {
        when(usuarioEmpresaService.getUsuarioEmpresaByUserName(anyString())).thenReturn(null);
        intentarLogin("noexiste", "incorrecta");
        intentarLogin("noéxiste", "incorrecta");
        intentarLogin("NOEXISTE", "incorrecta");

        assertThat(intentarLogin("noexiste", "incorrecta")).isInstanceOf(TooManyRequestsException.class);
    }

    private Throwable intentarLogin(String userName, String password) {
        return catchThrowable(() -> authService.loginByCredentials(userName, password));
    }

    private static UsuarioEmpresa usuario() {
        UsuarioEmpresa usuario = new UsuarioEmpresa();
        usuario.setId(7L);
        usuario.setUserName("aperez");
        usuario.setPassword("hash-real");
        return usuario;
    }
}
