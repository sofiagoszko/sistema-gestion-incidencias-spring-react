package com.api.sgri.security;

import java.text.Normalizer;
import java.util.Locale;

import org.springframework.stereotype.Component;

import com.api.sgri.config.AppProperties;

@Component
public class LimitesDeAcceso {

    private final LimitadorIntentos loginPorIp;
    private final LimitadorIntentos loginPorUsuario;
    private final LimitadorIntentos registroPorIp;
    private final LimitadorIntentos escriturasPorUsuario;

    public LimitesDeAcceso(AppProperties appProperties) {
        AppProperties.RateLimit config = appProperties.rateLimit();
        this.loginPorIp = new LimitadorIntentos(config.loginPorIp(), config.maxClaves());
        this.loginPorUsuario = new LimitadorIntentos(config.loginPorUsuario(), config.maxClaves());
        this.registroPorIp = new LimitadorIntentos(config.registroPorIp(), config.maxClaves());
        this.escriturasPorUsuario = new LimitadorIntentos(config.escriturasPorUsuario(), config.maxClaves());
    }

    public static String claveDeUsuario(Long id) {
        return "id:" + id;
    }

    public static String claveDeNombre(String userName) {
        return "nombre:" + Normalizer.normalize(userName, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT);
    }

    public LimitadorIntentos loginPorIp() {
        return loginPorIp;
    }

    public LimitadorIntentos loginPorUsuario() {
        return loginPorUsuario;
    }

    public LimitadorIntentos registroPorIp() {
        return registroPorIp;
    }

    public LimitadorIntentos escriturasPorUsuario() {
        return escriturasPorUsuario;
    }
}
