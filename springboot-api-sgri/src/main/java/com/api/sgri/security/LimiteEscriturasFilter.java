package com.api.sgri.security;

import java.io.IOException;
import java.time.Duration;
import java.util.Optional;
import java.util.Set;

import org.springframework.http.HttpMethod;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import com.api.sgri.response.ResponseFactory;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
public class LimiteEscriturasFilter extends OncePerRequestFilter {

    private static final Set<String> METODOS_DE_ESCRITURA =
            Set.of(HttpMethod.POST.name(), HttpMethod.PUT.name(), HttpMethod.DELETE.name());

    private final LimitesDeAcceso limitesDeAcceso;
    private final ResponseFactory responseFactory;

    public LimiteEscriturasFilter(LimitesDeAcceso limitesDeAcceso, ResponseFactory responseFactory) {
        this.limitesDeAcceso = limitesDeAcceso;
        this.responseFactory = responseFactory;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !METODOS_DE_ESCRITURA.contains(request.getMethod());
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        Authentication autenticacion = SecurityContextHolder.getContext().getAuthentication();
        if (autenticacion != null && autenticacion.getPrincipal() instanceof UsuarioAutenticado usuario) {
            Optional<Duration> bloqueo = limitesDeAcceso.escriturasPorUsuario()
                    .consumir(LimitesDeAcceso.claveDeUsuario(usuario.id()));
            if (bloqueo.isPresent()) {
                responseFactory.escribir(response, responseFactory.tooManyRequests(bloqueo.get()));
                return;
            }
        }
        filterChain.doFilter(request, response);
    }
}
