package com.api.sgri.security;

import org.springframework.stereotype.Component;

import com.api.sgri.config.AppProperties;

@Component
public class LimitesDeAcceso {

    private final LimitadorIntentos loginPorIp;
    private final LimitadorIntentos loginPorUsuario;
    private final LimitadorIntentos registroPorIp;

    public LimitesDeAcceso(AppProperties appProperties) {
        AppProperties.RateLimit config = appProperties.rateLimit();
        this.loginPorIp = new LimitadorIntentos(config.loginPorIp(), config.maxClaves());
        this.loginPorUsuario = new LimitadorIntentos(config.loginPorUsuario(), config.maxClaves());
        this.registroPorIp = new LimitadorIntentos(config.registroPorIp(), config.maxClaves());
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
}
