package com.api.sgri.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;

import com.api.sgri.dto.ArchivoDescarga;
import com.api.sgri.exception.BadRequestException;
import com.api.sgri.exception.NotFoundException;
import com.api.sgri.service.AlmacenamientoArchivosService.ArchivoGuardado;

class AlmacenamientoArchivosServiceTest {

    private static final byte[] PDF = "%PDF-1.7 contenido".getBytes(StandardCharsets.US_ASCII);
    private static final byte[] ZIP = { 0x50, 0x4B, 0x03, 0x04, 0x14, 0x00, 0x06, 0x00 };
    private static final byte[] OLE = { (byte) 0xD0, (byte) 0xCF, 0x11, (byte) 0xE0, (byte) 0xA1, (byte) 0xB1, 0x1A, (byte) 0xE1 };
    private static final byte[] PNG = { (byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0x00 };
    private static final byte[] HTML = "<html><script>alert(1)</script></html>".getBytes(StandardCharsets.US_ASCII);
    private static final String UUID = "[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}";

    @TempDir
    private Path raiz;

    private Path base;
    private String directorio;
    private final AlmacenamientoArchivosService almacenamiento = new AlmacenamientoArchivosService();

    @BeforeEach
    void prepararDirectorio() {
        base = raiz.resolve("adjuntos");
        directorio = base.toString();
    }

    private static MockMultipartFile archivo(String nombre, String tipoDeclarado, byte[] contenido) {
        return new MockMultipartFile("archivos", nombre, tipoDeclarado, contenido);
    }

    private ArchivoGuardado guardar(MockMultipartFile archivo, Set<FormatoArchivo> permitidos) throws Exception {
        ArchivoGuardado guardado = almacenamiento.validar(archivo, permitidos);
        almacenamiento.escribir(archivo, directorio, guardado.ruta());
        return guardado;
    }

    private long archivosEn(Path carpeta) throws Exception {
        if (!Files.exists(carpeta)) {
            return 0;
        }
        try (Stream<Path> contenido = Files.list(carpeta)) {
            return contenido.count();
        }
    }

    @Test
    void validarNoEscribeNada() throws Exception {
        ArchivoGuardado guardado = almacenamiento.validar(archivo("a.pdf", "application/pdf", PDF), FormatoArchivo.ADJUNTOS);

        assertThat(guardado.ruta()).matches(UUID + "\\.pdf");
        assertThat(archivosEn(base)).isZero();
    }

    @Test
    void guardaConNombreAleatorioDentroDelDirectorioYConservaElNombreVisible() throws Exception {
        ArchivoGuardado guardado = guardar(archivo("Informe final.pdf", "application/pdf", PDF), FormatoArchivo.ADJUNTOS);

        assertThat(guardado.nombre()).isEqualTo("Informe final.pdf");
        assertThat(guardado.ruta()).matches(UUID + "\\.pdf");
        assertThat(Files.readAllBytes(base.resolve(guardado.ruta()))).isEqualTo(PDF);
    }

    @ParameterizedTest
    @ValueSource(strings = { "../../x.pdf", "..\\..\\x.pdf", "C:\\Windows\\x.pdf", "/etc/x.pdf" })
    void unNombreConRutasNoSaleDelDirectorio(String nombreMalicioso) throws Exception {
        ArchivoGuardado guardado = guardar(archivo(nombreMalicioso, "application/pdf", PDF), FormatoArchivo.ADJUNTOS);

        assertThat(guardado.nombre()).isEqualTo("x.pdf");
        assertThat(base.resolve(guardado.ruta()).getParent()).isEqualTo(base);
        assertThat(Files.exists(raiz.resolve("x.pdf"))).isFalse();
    }

    @Test
    void escribirNoAceptaUnaRutaFueraDelDirectorio() {
        assertThatThrownBy(() -> almacenamiento.escribir(archivo("a.pdf", null, PDF), directorio, "../a.pdf"))
                .isInstanceOf(IllegalStateException.class);
        assertThat(Files.exists(raiz.resolve("a.pdf"))).isFalse();
    }

    @Test
    void rechazaUnaExtensionNoPermitidaAunqueDeclareSerPdf() throws Exception {
        assertThatThrownBy(() -> guardar(archivo("pagina.html", "application/pdf", HTML), FormatoArchivo.ADJUNTOS))
                .isInstanceOf(BadRequestException.class)
                .hasMessageStartingWith("Formato de archivo no permitido");
        assertThat(archivosEn(base)).isZero();
    }

    @Test
    void rechazaUnPdfCuyoContenidoNoEsPdf() throws Exception {
        assertThatThrownBy(() -> guardar(archivo("informe.pdf", "application/pdf", HTML), FormatoArchivo.ADJUNTOS))
                .isInstanceOf(BadRequestException.class)
                .hasMessage(AlmacenamientoArchivosService.CONTENIDO_INVALIDO);
        assertThat(archivosEn(base)).isZero();
    }

    @Test
    void rechazaUnArchivoVacio() {
        assertThatThrownBy(() -> guardar(archivo("informe.pdf", "application/pdf", new byte[0]), FormatoArchivo.ADJUNTOS))
                .isInstanceOf(BadRequestException.class)
                .hasMessage(AlmacenamientoArchivosService.ARCHIVO_VACIO);
    }

    @Test
    void aceptaFormatosDeOfficeConSuFirma() throws Exception {
        assertThat(guardar(archivo("planilla.XLSX", null, ZIP), FormatoArchivo.ADJUNTOS).ruta()).endsWith(".xlsx");
        assertThat(guardar(archivo("nota.doc", null, OLE), FormatoArchivo.ADJUNTOS).ruta()).endsWith(".doc");
    }

    @Test
    void lasFotosSoloAceptanImagenes() throws Exception {
        assertThat(guardar(archivo("yo.png", "image/png", PNG), FormatoArchivo.IMAGENES).ruta()).endsWith(".png");
        assertThatThrownBy(() -> guardar(archivo("yo.pdf", "image/png", PDF), FormatoArchivo.IMAGENES))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void leeUnArchivoGuardadoConElTipoDeLaWhitelist() throws Exception {
        ArchivoGuardado guardado = guardar(archivo("Informe.pdf", "text/html", PDF), FormatoArchivo.ADJUNTOS);

        ArchivoDescarga descarga = almacenamiento.leer(directorio, guardado.ruta(), guardado.nombre());

        assertThat(descarga.tipo()).isEqualTo(MediaType.APPLICATION_PDF);
        assertThat(descarga.nombre()).isEqualTo("Informe.pdf");
        assertThat(descarga.contenido().getContentAsByteArray()).isEqualTo(PDF);
    }

    @Test
    void unArchivoViejoSinExtensionConocidaSeSirveComoBinario() throws Exception {
        Files.createDirectories(base);
        Files.write(base.resolve("viejo_pagina.html"), HTML);

        assertThat(almacenamiento.leer(directorio, "viejo_pagina.html", "pagina.html").tipo())
                .isEqualTo(MediaType.APPLICATION_OCTET_STREAM);
    }

    @ParameterizedTest
    @ValueSource(strings = { "../secreto.txt", "..\\secreto.txt", "", "." })
    void noLeeRutasFueraDelDirectorio(String ruta) throws Exception {
        Files.createDirectories(base);
        Files.writeString(raiz.resolve("secreto.txt"), "secreto");

        assertThatThrownBy(() -> almacenamiento.leer(directorio, ruta, "x"))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void noLeeUnaRutaAbsoluta() throws Exception {
        Path secreto = Files.writeString(raiz.resolve("secreto.txt"), "secreto");

        assertThatThrownBy(() -> almacenamiento.leer(directorio, secreto.toAbsolutePath().toString(), "x"))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void unArchivoInexistenteDa404() {
        assertThatThrownBy(() -> almacenamiento.leer(directorio, "no-existe.pdf", "x"))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void eliminaElArchivoPeroNuncaFueraDelDirectorio() throws Exception {
        ArchivoGuardado guardado = guardar(archivo("a.pdf", "application/pdf", PDF), FormatoArchivo.ADJUNTOS);
        Path secreto = Files.writeString(raiz.resolve("secreto.txt"), "secreto");

        assertThat(almacenamiento.eliminar(directorio, guardado.ruta())).isTrue();
        almacenamiento.eliminar(directorio, "../secreto.txt");

        assertThat(Files.exists(base.resolve(guardado.ruta()))).isFalse();
        assertThat(Files.exists(secreto)).isTrue();
    }

    @Test
    void eliminarUnArchivoQueYaNoExisteCuentaComoHecho() {
        assertThat(almacenamiento.eliminar(directorio, "no-existe.pdf")).isTrue();
    }

    @Test
    void eliminarDevuelveFalsoSiNoPuedeBorrar() throws Exception {
        Path carpetaNoVacia = Files.createDirectories(base.resolve("no-vacia"));
        Files.writeString(carpetaNoVacia.resolve("dentro.txt"), "x");

        assertThat(almacenamiento.eliminar(directorio, "no-vacia")).isFalse();
        assertThat(Files.exists(carpetaNoVacia)).isTrue();
    }

    @Test
    void reconoceLosNombresGenerados() {
        assertThat(AlmacenamientoArchivosService.esNombreGenerado("3f2b8c1e-7a4d-4e9b-9c1a-0b2d3e4f5a6b.png")).isTrue();
        assertThat(AlmacenamientoArchivosService.esNombreGenerado("3f2b8c1e-7a4d-4e9b-9c1a-0b2d3e4f5a6b-yo.png")).isFalse();
        assertThat(AlmacenamientoArchivosService.esNombreGenerado(null)).isFalse();
    }
}
