package com.api.sgri.service;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

import com.api.sgri.config.PropiedadesDePrueba;
import com.api.sgri.exception.ListFullException;

class LimiteAdjuntosTest {

    private final LimiteAdjuntos limite = new LimiteAdjuntos(PropiedadesDePrueba.crear());

    @Test
    void cuentaLosArchivosExistentesYLosNuevos() {
        assertThatCode(() -> limite.verificar(3, 2)).doesNotThrowAnyException();
        assertThatThrownBy(() -> limite.verificar(3, 3))
                .isInstanceOf(ListFullException.class)
                .hasMessage("No se pueden adjuntar más de 5 archivos");
    }
}
