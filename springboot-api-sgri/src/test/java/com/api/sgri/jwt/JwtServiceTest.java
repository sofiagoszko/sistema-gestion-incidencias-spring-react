package com.api.sgri.jwt;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import com.api.sgri.config.PropiedadesDePrueba;
import com.api.sgri.model.UsuarioEmpresa;

import io.jsonwebtoken.Claims;

class JwtServiceTest {

    private static final String SECRETO = "secreto-de-prueba-con-mas-de-32-caracteres";
    private static final String OTRO_SECRETO = "otro-secreto-de-prueba-con-mas-de-32-caracteres";

    private JwtService servicio(String secreto, Duration expiracion) {
        return new JwtService(PropiedadesDePrueba.crear(secreto, expiracion));
    }

    private UsuarioEmpresa usuario() {
        UsuarioEmpresa usuario = new UsuarioEmpresa();
        usuario.setId(7L);
        usuario.setUserName("aperez");
        return usuario;
    }

    @Test
    void generaUnTokenQueSeValidaConLaMismaClave() {
        JwtService jwtService = servicio(SECRETO, Duration.ofHours(1));

        Optional<Claims> claims = jwtService.validar(jwtService.generar(usuario()));

        assertThat(claims).isPresent();
        assertThat(claims.get().getSubject()).isEqualTo("aperez");
        assertThat(claims.get().get(JwtService.CLAIM_ID, Long.class)).isEqualTo(7L);
        assertThat(claims.get().get(JwtService.CLAIM_ROL, String.class)).isEqualTo("USER");
    }

    @Test
    void rechazaUnTokenFirmadoConOtraClave() {
        String token = servicio(OTRO_SECRETO, Duration.ofHours(1)).generar(usuario());

        assertThat(servicio(SECRETO, Duration.ofHours(1)).validar(token)).isEmpty();
    }

    @Test
    void rechazaUnTokenVencido() {
        JwtService jwtService = servicio(SECRETO, Duration.ofMinutes(-1));

        assertThat(jwtService.validar(jwtService.generar(usuario()))).isEmpty();
    }

    @Test
    void rechazaUnTokenMalformado() {
        assertThat(servicio(SECRETO, Duration.ofHours(1)).validar("no-es-un-jwt")).isEmpty();
    }
}
