package com.api.sgri.jwt;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import com.api.sgri.response.ResponseFactory;
import com.api.sgri.security.UsuarioAutenticado;

import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
public class JwtAuthFilter extends OncePerRequestFilter {

    private static final String HEADER = "Authorization";
    private static final String PREFIX = "Bearer ";
    private static final String PREFIJO_ROL = "ROLE_";

    @Autowired
    private JwtService jwtService;

    @Autowired
    private ResponseFactory responseFactory;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {

        String header = request.getHeader(HEADER);
        if (header != null && header.startsWith(PREFIX)) {
            Optional<Claims> claims = jwtService.validar(header.substring(PREFIX.length()));
            Long id = claims.map(c -> c.get(JwtService.CLAIM_ID, Long.class)).orElse(null);
            if (claims.isEmpty() || id == null) {
                logger.debug("Token inválido o expirado");
                responseFactory.escribir(response, responseFactory.sesionInvalida());
                return;
            }

            UsuarioAutenticado usuario = new UsuarioAutenticado(id, claims.get().getSubject());
            String rol = claims.get().get(JwtService.CLAIM_ROL, String.class);
            SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                    usuario, null, List.of(new SimpleGrantedAuthority(PREFIJO_ROL + rol))));
        }

        filterChain.doFilter(request, response);
    }
}
