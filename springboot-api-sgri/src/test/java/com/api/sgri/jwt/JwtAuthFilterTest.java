package com.api.sgri.jwt;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;

import com.api.sgri.response.ResponseFactory;
import com.api.sgri.security.SesionesVigentes;
import com.api.sgri.security.UsuarioAutenticado;
import com.fasterxml.jackson.databind.ObjectMapper;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import jakarta.servlet.FilterChain;

class JwtAuthFilterTest {

    private static final Instant EMISION = Instant.parse("2026-12-15T12:00:00Z");

    private final JwtService jwtService = mock(JwtService.class);
    private final SesionesVigentes sesionesVigentes = mock(SesionesVigentes.class);
    private final FilterChain cadena = mock(FilterChain.class);
    private final JwtAuthFilter filtro = new JwtAuthFilter();
    private final MockHttpServletResponse response = new MockHttpServletResponse();

    JwtAuthFilterTest() {
        ResponseFactory responseFactory = new ResponseFactory();
        ReflectionTestUtils.setField(responseFactory, "objectMapper", new ObjectMapper());
        ReflectionTestUtils.setField(filtro, "jwtService", jwtService);
        ReflectionTestUtils.setField(filtro, "responseFactory", responseFactory);
        ReflectionTestUtils.setField(filtro, "sesionesVigentes", sesionesVigentes);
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
        when(jwtService.validar("valido")).thenReturn(Optional.of(claimsDelUsuario()));
        when(sesionesVigentes.estaVigente(7L, EMISION)).thenReturn(true);
        MockHttpServletRequest request = requestConToken("valido");

        filtro.doFilter(request, response, cadena);

        Authentication autenticacion = SecurityContextHolder.getContext().getAuthentication();
        assertThat(autenticacion.getName()).isEqualTo("aperez");
        assertThat(autenticacion.getPrincipal()).isEqualTo(new UsuarioAutenticado(7L, "aperez"));
        assertThat(autenticacion.getAuthorities()).extracting(Object::toString).containsExactly("ROLE_USER");
        verify(cadena).doFilter(request, response);
    }

    @Test
    void unTokenRevocadoSeRechaza() throws Exception {
        when(jwtService.validar("revocado")).thenReturn(Optional.of(claimsDelUsuario()));
        when(sesionesVigentes.estaVigente(7L, EMISION)).thenReturn(false);

        filtro.doFilter(requestConToken("revocado"), response, cadena);

        assertThat(response.getStatus()).isEqualTo(401);
        verify(cadena, never()).doFilter(any(), any());
    }

    @Test
    void unTokenSinIdDeUsuarioSeRechaza() throws Exception {
        Claims claims = Jwts.claims().subject("aperez").add(JwtService.CLAIM_ROL, "USER").build();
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

    private static Claims claimsDelUsuario() {
        return Jwts.claims().subject("aperez")
                .issuedAt(Date.from(EMISION))
                .add(JwtService.CLAIM_ROL, "USER")
                .add(JwtService.CLAIM_ID, 7)
                .build();
    }

    private static MockHttpServletRequest requestConToken(String token) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer " + token);
        return request;
    }
}
