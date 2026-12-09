package com.api.sgri.service;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.api.sgri.dto.ArchivoDescarga;
import com.api.sgri.exception.BadRequestException;
import com.api.sgri.exception.NotFoundException;

@Service
public class AlmacenamientoArchivosService {

    static final String ARCHIVO_VACIO = "El archivo está vacío";
    static final String CONTENIDO_INVALIDO = "El contenido del archivo no corresponde a su extensión";
    static final String ARCHIVO_NO_ENCONTRADO = "Archivo no encontrado";
    private static final String NOMBRE_POR_DEFECTO = "archivo";
    private static final int LONGITUD_MAXIMA_NOMBRE = 255;
    private static final Pattern NOMBRE_GENERADO =
            Pattern.compile("^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}\\.[a-z]+$");

    private static final Logger log = LoggerFactory.getLogger(AlmacenamientoArchivosService.class);

    public record ArchivoGuardado(String nombre, String ruta) {
    }

    public ArchivoGuardado validar(MultipartFile archivo, Set<FormatoArchivo> permitidos)
            throws IOException, BadRequestException {
        if (archivo == null || archivo.isEmpty()) {
            throw new BadRequestException(ARCHIVO_VACIO);
        }

        String nombre = nombreVisible(archivo.getOriginalFilename());
        FormatoArchivo formato = FormatoArchivo.desdeNombre(nombre)
                .filter(permitidos::contains)
                .orElseThrow(() -> new BadRequestException(mensajeFormatoNoPermitido(permitidos)));

        try (InputStream entrada = archivo.getInputStream()) {
            if (!formato.coincideFirma(entrada.readNBytes(FormatoArchivo.BYTES_FIRMA))) {
                throw new BadRequestException(CONTENIDO_INVALIDO);
            }
        }
        return new ArchivoGuardado(nombre, UUID.randomUUID() + "." + formato.extension());
    }

    public void escribir(MultipartFile archivo, String directorio, String ruta) throws IOException {
        Path base = Paths.get(directorio);
        Files.createDirectories(base);
        Path destino = resolverDentro(base, ruta)
                .orElseThrow(() -> new IllegalStateException("Ruta de destino fuera del directorio de archivos"));

        try (InputStream entrada = archivo.getInputStream()) {
            Files.copy(entrada, destino);
        }
    }

    static boolean esNombreGenerado(String ruta) {
        return ruta != null && NOMBRE_GENERADO.matcher(ruta).matches();
    }

    public ArchivoDescarga leer(String directorio, String ruta, String nombre) throws NotFoundException {
        Path archivo = resolverDentro(Paths.get(directorio), ruta)
                .filter(Files::isRegularFile)
                .filter(Files::isReadable)
                .orElseThrow(() -> new NotFoundException(ARCHIVO_NO_ENCONTRADO));

        MediaType tipo = FormatoArchivo.desdeNombre(ruta)
                .map(FormatoArchivo::tipo)
                .orElse(MediaType.APPLICATION_OCTET_STREAM);
        String nombreDescarga = nombre == null || nombre.isBlank() ? archivo.getFileName().toString() : nombre;
        return new ArchivoDescarga(new FileSystemResource(archivo), nombreDescarga, tipo);
    }

    public boolean eliminar(String directorio, String ruta) {
        Optional<Path> archivo = resolverDentro(Paths.get(directorio), ruta);
        if (archivo.isEmpty()) {
            log.warn("Se omitió borrar un archivo con ruta fuera del directorio: {}", ruta);
            return true;
        }
        try {
            Files.deleteIfExists(archivo.get());
            return true;
        } catch (IOException e) {
            log.warn("No se pudo borrar el archivo {}", ruta, e);
            return false;
        }
    }

    static String nombreVisible(String original) {
        String nombre = original == null ? "" : original;
        int separador = Math.max(nombre.lastIndexOf('/'), nombre.lastIndexOf('\\'));
        nombre = nombre.substring(separador + 1).replaceAll("\\p{Cntrl}", "").strip();
        if (nombre.isEmpty()) {
            return NOMBRE_POR_DEFECTO;
        }
        return nombre.length() > LONGITUD_MAXIMA_NOMBRE
                ? nombre.substring(nombre.length() - LONGITUD_MAXIMA_NOMBRE)
                : nombre;
    }

    static Optional<Path> resolverDentro(Path base, String ruta) {
        if (ruta == null || ruta.isBlank()) {
            return Optional.empty();
        }
        Path baseAbsoluta = base.toAbsolutePath().normalize();
        try {
            Path destino = baseAbsoluta.resolve(ruta).normalize();
            return destino.startsWith(baseAbsoluta) && !destino.equals(baseAbsoluta)
                    ? Optional.of(destino)
                    : Optional.empty();
        } catch (InvalidPathException e) {
            return Optional.empty();
        }
    }

    private static String mensajeFormatoNoPermitido(Set<FormatoArchivo> permitidos) {
        String extensiones = permitidos.stream()
                .map(FormatoArchivo::extension)
                .sorted()
                .collect(Collectors.joining(", "));
        return "Formato de archivo no permitido. Formatos aceptados: " + extensiones;
    }
}
