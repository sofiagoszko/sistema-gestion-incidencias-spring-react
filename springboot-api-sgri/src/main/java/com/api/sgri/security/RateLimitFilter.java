package com.api.sgri.security;

import java.io.IOException;
import java.time.Duration;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import com.api.sgri.response.ResponseFactory;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
public class RateLimitFilter extends OncePerRequestFilter {

    private static final RequestMatcher LOGIN =
            PathPatternRequestMatcher.withDefaults().matcher(HttpMethod.POST, "/api/usuario-empresa/credenciales");
    private static final RequestMatcher REGISTRO =
            PathPatternRequestMatcher.withDefaults().matcher(HttpMethod.POST, "/api/usuario-empresa/registracion");

    @Autowired
    private LimitesDeAcceso limitesDeAcceso;

    @Autowired
    private ResponseFactory responseFactory;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {

        Optional<Duration> bloqueo = Optional.empty();
        if (LOGIN.matches(request)) {
            bloqueo = limitesDeAcceso.loginPorIp().consumir(request.getRemoteAddr());
        } else if (REGISTRO.matches(request)) {
            bloqueo = limitesDeAcceso.registroPorIp().consumir(request.getRemoteAddr());
        }

        if (bloqueo.isPresent()) {
            responseFactory.escribir(response, responseFactory.tooManyRequests(bloqueo.get()));
            return;
        }
        filterChain.doFilter(request, response);
    }
}
