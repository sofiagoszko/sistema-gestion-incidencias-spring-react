package com.api.sgri.security;

import java.time.Duration;
import java.util.Optional;

import org.springframework.util.ConcurrentLruCache;

import com.api.sgri.config.AppProperties;

import io.github.bucket4j.Bucket;
import io.github.bucket4j.ConsumptionProbe;
import io.github.bucket4j.EstimationProbe;

public class LimitadorIntentos {

    private final ConcurrentLruCache<String, Bucket> buckets;

    public LimitadorIntentos(AppProperties.Limite limite, int maxClaves) {
        this.buckets = new ConcurrentLruCache<>(maxClaves, clave -> Bucket.builder()
                .addLimit(l -> l.capacity(limite.intentos()).refillGreedy(limite.intentos(), limite.ventana()))
                .build());
    }

    public Optional<Duration> consumir(String clave) {
        ConsumptionProbe resultado = buckets.get(clave).tryConsumeAndReturnRemaining(1);
        return resultado.isConsumed()
                ? Optional.empty()
                : Optional.of(Duration.ofNanos(resultado.getNanosToWaitForRefill()));
    }

    public Optional<Duration> bloqueo(String clave) {
        EstimationProbe estimacion = buckets.get(clave).estimateAbilityToConsume(1);
        return estimacion.canBeConsumed()
                ? Optional.empty()
                : Optional.of(Duration.ofNanos(estimacion.getNanosToWaitForRefill()));
    }
}
