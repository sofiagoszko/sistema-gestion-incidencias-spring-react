package com.api.sgri.model;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Data;

@Entity
@Data
@Table(name = "ArchivosPendientes")
public class ArchivoPendiente {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Convert(converter = CarpetaArchivosConverter.class)
    @Column(name = "carpeta", nullable = false, length = 20)
    private CarpetaArchivos carpeta;

    @Column(name = "ruta", nullable = false)
    private String ruta;

    @Column(name = "registrado", nullable = false)
    private Instant registrado;

    public ArchivoPendiente() {
    }

    public ArchivoPendiente(CarpetaArchivos carpeta, String ruta) {
        this.carpeta = carpeta;
        this.ruta = ruta;
        this.registrado = Instant.now();
    }
}
