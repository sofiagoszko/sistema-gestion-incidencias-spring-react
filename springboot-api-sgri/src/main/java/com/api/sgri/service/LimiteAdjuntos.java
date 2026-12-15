package com.api.sgri.service;

import org.springframework.stereotype.Component;

import com.api.sgri.config.AppProperties;
import com.api.sgri.exception.ListFullException;

@Component
public class LimiteAdjuntos {

    private final int maximo;

    public LimiteAdjuntos(AppProperties appProperties) {
        this.maximo = appProperties.adjuntos().maxPorEntidad();
    }

    public void verificar(int existentes, int nuevos) throws ListFullException {
        if (existentes + nuevos > maximo) {
            throw new ListFullException("No se pueden adjuntar más de " + maximo + " archivos");
        }
    }
}
