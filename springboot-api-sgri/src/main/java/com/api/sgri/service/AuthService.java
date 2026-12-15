package com.api.sgri.service;

import java.time.Duration;
import java.util.Optional;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.api.sgri.exception.TooManyRequestsException;
import com.api.sgri.exception.UnauthorizedException;
import com.api.sgri.jwt.JwtService;
import com.api.sgri.model.UsuarioEmpresa;
import com.api.sgri.security.LimitesDeAcceso;

import jakarta.annotation.PostConstruct;

@Service
public class AuthService {

    @Autowired
    private UsuarioEmpresaService usuarioEmpresaService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private LimitesDeAcceso limitesDeAcceso;

    private String hashFicticio;

    @PostConstruct
    void inicializarHashFicticio() {
        hashFicticio = passwordEncoder.encode(UUID.randomUUID().toString());
    }

    public String loginByCredentials(String userName, String password)
            throws UnauthorizedException, TooManyRequestsException {
        UsuarioEmpresa usuarioEmpresa = usuarioEmpresaService.getUsuarioEmpresaByUserName(userName);
        String clave = usuarioEmpresa != null
                ? LimitesDeAcceso.claveDeUsuario(usuarioEmpresa.getId())
                : LimitesDeAcceso.claveDeNombre(userName);
        Optional<Duration> bloqueo = limitesDeAcceso.loginPorUsuario().bloqueo(clave);
        if (bloqueo.isPresent()) {
            throw new TooManyRequestsException(bloqueo.get());
        }

        String hash = usuarioEmpresa != null ? usuarioEmpresa.getPassword() : hashFicticio;
        boolean passwordValida = passwordEncoder.matches(password, hash);

        if (usuarioEmpresa == null || !passwordValida) {
            limitesDeAcceso.loginPorUsuario().consumir(clave);
            throw new UnauthorizedException("Credenciales inválidas");
        }

        return jwtService.generar(usuarioEmpresa);
    }
}
