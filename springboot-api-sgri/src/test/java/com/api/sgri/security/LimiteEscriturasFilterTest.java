package com.api.sgri.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;

import com.api.sgri.config.PropiedadesDePrueba;
import com.api.sgri.response.ResponseFactory;
import com.fasterxml.jackson.databind.ObjectMapper;

import jakarta.servlet.FilterChain;

class LimiteEscriturasFilterTest {

    private final FilterChain cadena = mock(FilterChain.class);
    private final LimiteEscriturasFilter filtro;

    LimiteEscriturasFilterTest() {
        ResponseFactory responseFactory = new ResponseFactory();
        ReflectionTestUtils.setField(responseFactory, "objectMapper", new ObjectMapper());
        filtro = new LimiteEscriturasFilter(new LimitesDeAcceso(PropiedadesDePrueba.crear()), responseFactory);
    }

    @AfterEach
    void limpiarContexto() {
        SecurityContextHolder.clearContext();
    }

    private MockHttpServletResponse enviar(Long usuarioId, String metodo) throws Exception {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(new UsuarioAutenticado(usuarioId, "usuario"), null, List.of()));
        MockHttpServletResponse response = new MockHttpServletResponse();
        filtro.doFilter(new MockHttpServletRequest(metodo, "/api/requerimiento/nuevo"), response, cadena);
        return response;
    }

    @Test
    void superadoElLimiteElUsuarioRecibe429YLosDemasSiguen() throws Exception {
        enviar(1L, "POST");
        enviar(1L, "PUT");
        enviar(1L, "DELETE");

        MockHttpServletResponse bloqueada = enviar(1L, "POST");

        assertThat(bloqueada.getStatus()).isEqualTo(429);
        assertThat(bloqueada.getHeader("Retry-After")).isNotNull();
        assertThat(enviar(2L, "POST").getStatus()).isEqualTo(200);
    }

    @Test
    void lasLecturasNoSeLimitan() throws Exception {
        for (int i = 0; i < 10; i++) {
            enviar(1L, "GET");
        }

        verify(cadena, times(10)).doFilter(any(), any());
    }
}
