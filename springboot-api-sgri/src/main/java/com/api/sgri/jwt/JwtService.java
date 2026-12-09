package com.api.sgri.jwt;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Date;
import java.util.Optional;

import org.springframework.stereotype.Component;

import com.api.sgri.config.AppProperties;
import com.api.sgri.model.UsuarioEmpresa;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;

@Component
public class JwtService {

    public static final String CLAIM_ID = "id";
    public static final String CLAIM_ROL = "role";
    private static final String CLAIM_USER_NAME = "userName";
    private static final String ROL_USUARIO = "USER";

    private final byte[] clave;
    private final Duration expiracion;

    public JwtService(AppProperties appProperties) {
        this.clave = appProperties.jwt().secret().getBytes(StandardCharsets.UTF_8);
        this.expiracion = appProperties.jwt().expiracion();
    }

    public String generar(UsuarioEmpresa usuario) {
        Date emision = new Date();
        return Jwts.builder()
                .claim(CLAIM_USER_NAME, usuario.getUserName())
                .claim(CLAIM_ROL, ROL_USUARIO)
                .claim(CLAIM_ID, usuario.getId())
                .setSubject(usuario.getUserName())
                .setIssuedAt(emision)
                .setExpiration(new Date(emision.getTime() + expiracion.toMillis()))
                .signWith(SignatureAlgorithm.HS256, clave)
                .compact();
    }

    public Optional<Claims> validar(String token) {
        try {
            Claims claims = Jwts.parser()
                    .setSigningKey(clave)
                    .parseClaimsJws(token)
                    .getBody();
            if (claims.getExpiration() == null) {
                return Optional.empty();
            }
            return Optional.of(claims);
        } catch (JwtException | IllegalArgumentException e) {
            return Optional.empty();
        }
    }
}
