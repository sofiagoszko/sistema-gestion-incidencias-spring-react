package com.api.sgri.jwt;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.nio.charset.StandardCharsets;
import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;

import com.api.sgri.response.ResponseFactory;
import com.api.sgri.security.UsuarioAutenticado;
import com.fasterxml.jackson.databind.ObjectMapper;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import jakarta.servlet.FilterChain;

class JwtAuthFilterTest {

    private final JwtService jwtService = mock(JwtService.class);
    private final FilterChain cadena = mock(FilterChain.class);
    private final JwtAuthFilter filtro = new JwtAuthFilter();
    private final MockHttpServletResponse response = new MockHttpServletResponse();

    JwtAuthFilterTest() {
        ResponseFactory responseFactory = new ResponseFactory();
        ReflectionTestUtils.setField(responseFactory, "objectMapper", new ObjectMapper());
        ReflectionTestUtils.setField(filtro, "jwtService", jwtService);
        ReflectionTestUtils.setField(filtro, "responseFactory", responseFactory);
    }

    @AfterEach
    void limpiarContexto() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void conUnTokenInvalidoRespondeUn401EnJsonYNoSigueLaCadena() throws Exception {
        when(jwtService.validar("vencido")).thenReturn(Optional.empty());

        filtro.doFilter(requestConToken("vencido"), response, cadena);

        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(response.getContentType()).startsWith("application/json");
        assertThat(response.getContentAsString(StandardCharsets.UTF_8))
                .contains("\"statusCode\":401")
                .contains("\"userFriendlyMessage\":\"Tu sesión no es válida");
        verify(cadena, never()).doFilter(any(), any());
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
    }

    @Test
    void conUnTokenValidoAutenticaAlUsuarioYSigueLaCadena() throws Exception {
        Claims claims = Jwts.claims().setSubject("aperez");
        claims.put(JwtService.CLAIM_ROL, "USER");
        claims.put(JwtService.CLAIM_ID, 7);
        when(jwtService.validar("valido")).thenReturn(Optional.of(claims));
        MockHttpServletRequest request = requestConToken("valido");

        filtro.doFilter(request, response, cadena);

        Authentication autenticacion = SecurityContextHolder.getContext().getAuthentication();
        assertThat(autenticacion.getName()).isEqualTo("aperez");
        assertThat(autenticacion.getPrincipal()).isEqualTo(new UsuarioAutenticado(7L, "aperez"));
        assertThat(autenticacion.getAuthorities()).extracting(Object::toString).containsExactly("ROLE_USER");
        verify(cadena).doFilter(request, response);
    }

    @Test
    void unTokenSinIdDeUsuarioSeRechaza() throws Exception {
        Claims claims = Jwts.claims().setSubject("aperez");
        claims.put(JwtService.CLAIM_ROL, "USER");
        when(jwtService.validar("sin-id")).thenReturn(Optional.of(claims));

        filtro.doFilter(requestConToken("sin-id"), response, cadena);

        assertThat(response.getStatus()).isEqualTo(401);
        verify(cadena, never()).doFilter(any(), any());
    }

    @Test
    void sinHeaderSigueLaCadenaSinAutenticar() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();

        filtro.doFilter(request, response, cadena);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        verify(cadena).doFilter(request, response);
    }

    private static MockHttpServletRequest requestConToken(String token) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer " + token);
        return request;
    }
}
