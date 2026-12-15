package com.api.sgri.jwt;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Date;
import java.util.Optional;

import javax.crypto.SecretKey;

import org.springframework.stereotype.Component;

import com.api.sgri.config.AppProperties;
import com.api.sgri.model.UsuarioEmpresa;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

@Component
public class JwtService {

    public static final String CLAIM_ID = "id";
    public static final String CLAIM_ROL = "role";
    private static final String CLAIM_USER_NAME = "userName";
    private static final String ROL_USUARIO = "USER";

    private final SecretKey clave;
    private final Duration expiracion;

    public JwtService(AppProperties appProperties) {
        this.clave = Keys.hmacShaKeyFor(appProperties.jwt().secret().getBytes(StandardCharsets.UTF_8));
        this.expiracion = appProperties.jwt().expiracion();
    }

    public String generar(UsuarioEmpresa usuario) {
        Date emision = new Date();
        return Jwts.builder()
                .claim(CLAIM_USER_NAME, usuario.getUserName())
                .claim(CLAIM_ROL, ROL_USUARIO)
                .claim(CLAIM_ID, usuario.getId())
                .subject(usuario.getUserName())
                .issuedAt(emision)
                .expiration(new Date(emision.getTime() + expiracion.toMillis()))
                .signWith(clave, Jwts.SIG.HS256)
                .compact();
    }

    public Optional<Claims> validar(String token) {
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(clave)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
            if (claims.getExpiration() == null) {
                return Optional.empty();
            }
            return Optional.of(claims);
        } catch (JwtException | IllegalArgumentException e) {
            return Optional.empty();
        }
    }
}
