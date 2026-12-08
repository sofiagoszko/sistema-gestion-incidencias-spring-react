package com.api.sgri.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.util.ReflectionTestUtils;

import com.api.sgri.config.PropiedadesDePrueba;
import com.api.sgri.response.ResponseFactory;
import com.fasterxml.jackson.databind.ObjectMapper;

import jakarta.servlet.FilterChain;

class RateLimitFilterTest {

    private final RateLimitFilter filtro = new RateLimitFilter();
    private final FilterChain cadena = mock(FilterChain.class);

    RateLimitFilterTest() {
        ResponseFactory responseFactory = new ResponseFactory();
        ReflectionTestUtils.setField(responseFactory, "objectMapper", new ObjectMapper());
        ReflectionTestUtils.setField(filtro, "responseFactory", responseFactory);
        ReflectionTestUtils.setField(filtro, "limitesDeAcceso", new LimitesDeAcceso(PropiedadesDePrueba.crear()));
    }

    @Test
    void superadoElLimiteDeLoginPorIpResponde429ConRetryAfter() throws Exception {
        for (int i = 0; i < 3; i++) {
            filtro.doFilter(request("POST", "/api/usuario-empresa/credenciales"), new MockHttpServletResponse(), cadena);
        }
        MockHttpServletResponse response = new MockHttpServletResponse();

        filtro.doFilter(request("POST", "/api/usuario-empresa/credenciales"), response, cadena);

        assertThat(response.getStatus()).isEqualTo(429);
        assertThat(Long.parseLong(response.getHeader("Retry-After"))).isPositive();
        assertThat(response.getContentAsString()).contains("\"statusCode\":429");
        verify(cadena, times(3)).doFilter(any(), any());
    }

    @Test
    void elRegistroTieneUnLimiteIndependienteDelLogin() throws Exception {
        for (int i = 0; i < 3; i++) {
            filtro.doFilter(request("POST", "/api/usuario-empresa/credenciales"), new MockHttpServletResponse(), cadena);
        }
        MockHttpServletResponse response = new MockHttpServletResponse();

        filtro.doFilter(request("POST", "/api/usuario-empresa/registracion"), response, cadena);

        assertThat(response.getStatus()).isEqualTo(200);
        verify(cadena, times(4)).doFilter(any(), any());
    }

    @Test
    void lasDemasRutasNoSeLimitan() throws Exception {
        for (int i = 0; i < 10; i++) {
            filtro.doFilter(request("GET", "/api/requerimiento/requerimientos"), new MockHttpServletResponse(), cadena);
        }

        verify(cadena, times(10)).doFilter(any(), any());
    }

    private static MockHttpServletRequest request(String metodo, String ruta) {
        MockHttpServletRequest request = new MockHttpServletRequest(metodo, ruta);
        request.setServletPath(ruta);
        request.setRemoteAddr("10.0.0.1");
        return request;
    }
}
