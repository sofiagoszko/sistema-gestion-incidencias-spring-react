package com.api.sgri.security;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import com.api.sgri.config.PropiedadesDePrueba;

class LimitadorIntentosTest {

    @Test
    void permiteHastaElLimiteYDespuesInformaCuantoEsperar() {
        LimitadorIntentos limitador = new LimitadorIntentos(PropiedadesDePrueba.limite(3), 100);

        assertThat(limitador.consumir("10.0.0.1")).isEmpty();
        assertThat(limitador.consumir("10.0.0.1")).isEmpty();
        assertThat(limitador.consumir("10.0.0.1")).isEmpty();
        Optional<Duration> espera = limitador.consumir("10.0.0.1");

        assertThat(espera).isPresent();
        assertThat(espera.get()).isPositive().isLessThanOrEqualTo(Duration.ofMinutes(15));
    }

    @Test
    void cadaClaveTieneSuPropioLimite() {
        LimitadorIntentos limitador = new LimitadorIntentos(PropiedadesDePrueba.limite(1), 100);

        assertThat(limitador.consumir("aperez")).isEmpty();
        assertThat(limitador.consumir("aperez")).isPresent();
        assertThat(limitador.consumir("bgomez")).isEmpty();
    }

    @Test
    void consultarElBloqueoNoConsumeIntentos() {
        LimitadorIntentos limitador = new LimitadorIntentos(PropiedadesDePrueba.limite(1), 100);

        assertThat(limitador.bloqueo("aperez")).isEmpty();
        assertThat(limitador.bloqueo("aperez")).isEmpty();
        assertThat(limitador.consumir("aperez")).isEmpty();
        assertThat(limitador.bloqueo("aperez")).isPresent();
    }

    @Test
    void laMemoriaQuedaAcotadaAlMaximoDeClaves() {
        LimitadorIntentos limitador = new LimitadorIntentos(PropiedadesDePrueba.limite(1), 1);

        limitador.consumir("aperez");
        limitador.consumir("bgomez");

        assertThat(limitador.consumir("aperez")).isEmpty();
    }
}
