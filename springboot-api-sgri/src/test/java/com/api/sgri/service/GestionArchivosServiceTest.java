package com.api.sgri.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Stream;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.ArgumentCaptor;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import com.api.sgri.config.PropiedadesDePrueba;
import com.api.sgri.exception.BadRequestException;
import com.api.sgri.model.ArchivoPendiente;
import com.api.sgri.model.CarpetaArchivos;
import com.api.sgri.repository.ArchivoPendienteRepository;
import com.api.sgri.service.AlmacenamientoArchivosService.ArchivoGuardado;

class GestionArchivosServiceTest {

    private static final byte[] PDF = "%PDF-1.7 contenido".getBytes(StandardCharsets.US_ASCII);

    @TempDir
    private Path raiz;

    private Path requerimientos;
    private AlmacenamientoArchivosService almacenamiento;
    private ArchivoPendienteRepository pendientes;
    private PlatformTransactionManager transactionManager;
    private GestionArchivosService gestion;
    private final AtomicLong siguienteId = new AtomicLong(1);

    @BeforeEach
    void preparar() {
        requerimientos = raiz.resolve("requerimientos");
        almacenamiento = spy(new AlmacenamientoArchivosService());
        pendientes = mock(ArchivoPendienteRepository.class);
        transactionManager = mock(PlatformTransactionManager.class);

        when(pendientes.save(any(ArchivoPendiente.class))).thenAnswer(invocacion -> {
            ArchivoPendiente pendiente = invocacion.getArgument(0);
            pendiente.setId(siguienteId.getAndIncrement());
            return pendiente;
        });
        when(pendientes.eliminarPorId(anyLong())).thenReturn(1);

        gestion = new GestionArchivosService();
        ReflectionTestUtils.setField(gestion, "almacenamientoArchivosService", almacenamiento);
        ReflectionTestUtils.setField(gestion, "archivoPendienteRepository", pendientes);
        ReflectionTestUtils.setField(gestion, "transactionManager", transactionManager);
        ReflectionTestUtils.setField(gestion, "appProperties", PropiedadesDePrueba.conCarpetas(
                requerimientos.toString(), raiz.resolve("comentarios").toString(), raiz.resolve("fotos").toString()));
        gestion.crearTransaccionPropia();

        TransactionSynchronizationManager.initSynchronization();
    }

    @AfterEach
    void limpiar() {
        TransactionSynchronizationManager.clearSynchronization();
    }

    private static MockMultipartFile pdf() {
        return new MockMultipartFile("archivos", "informe.pdf", "application/pdf", PDF);
    }

    private static void confirmar() {
        for (TransactionSynchronization sincronizacion : TransactionSynchronizationManager.getSynchronizations()) {
            sincronizacion.afterCommit();
            sincronizacion.afterCompletion(TransactionSynchronization.STATUS_COMMITTED);
        }
    }

    private static void revertir() {
        for (TransactionSynchronization sincronizacion : TransactionSynchronizationManager.getSynchronizations()) {
            sincronizacion.afterCompletion(TransactionSynchronization.STATUS_ROLLED_BACK);
        }
    }

    private long archivosEn(Path carpeta) throws IOException {
        if (!Files.exists(carpeta)) {
            return 0;
        }
        try (Stream<Path> contenido = Files.list(carpeta)) {
            return contenido.count();
        }
    }

    @Test
    void registraElPendienteAntesDeEscribirYLoQuitaEnLaMismaTransaccion() throws Exception {
        ArchivoGuardado guardado = gestion.guardar(pdf(), CarpetaArchivos.REQUERIMIENTOS, FormatoArchivo.ADJUNTOS);

        ArgumentCaptor<ArchivoPendiente> pendiente = ArgumentCaptor.forClass(ArchivoPendiente.class);
        verify(pendientes).save(pendiente.capture());
        assertThat(pendiente.getValue().getCarpeta()).isEqualTo(CarpetaArchivos.REQUERIMIENTOS);
        assertThat(pendiente.getValue().getRuta()).isEqualTo(guardado.ruta());
        verify(pendientes).eliminarPorId(pendiente.getValue().getId());
        verify(transactionManager).commit(any());
    }

    @Test
    void alConfirmarseQuedaElArchivo() throws Exception {
        ArchivoGuardado guardado = gestion.guardar(pdf(), CarpetaArchivos.REQUERIMIENTOS, FormatoArchivo.ADJUNTOS);

        confirmar();

        assertThat(Files.readAllBytes(requerimientos.resolve(guardado.ruta()))).isEqualTo(PDF);
        verify(pendientes, times(1)).eliminarPorId(anyLong());
    }

    @Test
    void siLaBaseFallaDespuesDeEscribirSeBorraElArchivoYSuPendiente() throws Exception {
        ArchivoGuardado guardado = gestion.guardar(pdf(), CarpetaArchivos.REQUERIMIENTOS, FormatoArchivo.ADJUNTOS);
        assertThat(Files.exists(requerimientos.resolve(guardado.ruta()))).isTrue();

        revertir();

        assertThat(archivosEn(requerimientos)).isZero();
        verify(pendientes, times(2)).eliminarPorId(1L);
    }

    @Test
    void conVariosArchivosUnFalloRevierteTodosLosYaEscritos() throws Exception {
        gestion.guardar(pdf(), CarpetaArchivos.REQUERIMIENTOS, FormatoArchivo.ADJUNTOS);
        gestion.guardar(pdf(), CarpetaArchivos.REQUERIMIENTOS, FormatoArchivo.ADJUNTOS);
        assertThatThrownBy(() -> gestion.guardar(
                new MockMultipartFile("archivos", "x.html", "application/pdf", PDF), CarpetaArchivos.REQUERIMIENTOS, FormatoArchivo.ADJUNTOS))
                .isInstanceOf(BadRequestException.class);
        assertThat(archivosEn(requerimientos)).isEqualTo(2);

        revertir();

        assertThat(archivosEn(requerimientos)).isZero();
    }

    @Test
    void siFallaLaEscrituraNoQuedaNadaAlRevertir() throws Exception {
        doThrow(new IOException("disco lleno")).when(almacenamiento).escribir(any(), anyString(), anyString());

        assertThatThrownBy(() -> gestion.guardar(pdf(), CarpetaArchivos.REQUERIMIENTOS, FormatoArchivo.ADJUNTOS))
                .isInstanceOf(IOException.class);
        revertir();

        assertThat(archivosEn(requerimientos)).isZero();
        verify(pendientes, times(1)).eliminarPorId(1L);
    }

    @Test
    void unArchivoInvalidoNoRegistraNiEscribeNada() throws Exception {
        assertThatThrownBy(() -> gestion.guardar(
                new MockMultipartFile("archivos", "x.pdf", "application/pdf", "<html>".getBytes(StandardCharsets.US_ASCII)),
                CarpetaArchivos.REQUERIMIENTOS, FormatoArchivo.ADJUNTOS))
                .isInstanceOf(BadRequestException.class);

        verify(pendientes, never()).save(any());
        assertThat(TransactionSynchronizationManager.getSynchronizations()).isEmpty();
        assertThat(archivosEn(requerimientos)).isZero();
    }

    @Test
    void siNoEncuentraElPendienteFallaParaQueSeRevierta() throws Exception {
        when(pendientes.eliminarPorId(anyLong())).thenReturn(0);

        assertThatThrownBy(() -> gestion.guardar(pdf(), CarpetaArchivos.REQUERIMIENTOS, FormatoArchivo.ADJUNTOS))
                .isInstanceOf(IllegalStateException.class);
        revertir();

        assertThat(archivosEn(requerimientos)).isZero();
    }

    @Test
    void eliminarSoloBorraElArchivoDespuesDelCommit() throws Exception {
        Path archivo = Files.createDirectories(requerimientos).resolve("viejo.pdf");
        Files.write(archivo, PDF);

        gestion.eliminar(CarpetaArchivos.REQUERIMIENTOS, "viejo.pdf");
        assertThat(Files.exists(archivo)).isTrue();
        verify(pendientes).save(any(ArchivoPendiente.class));
        verifyNoInteractions(transactionManager);

        confirmar();

        assertThat(Files.exists(archivo)).isFalse();
        verify(pendientes).eliminarPorId(1L);
    }

    @Test
    void siElBorradoSeRevierteElArchivoQueda() throws Exception {
        Path archivo = Files.createDirectories(requerimientos).resolve("viejo.pdf");
        Files.write(archivo, PDF);

        gestion.eliminar(CarpetaArchivos.REQUERIMIENTOS, "viejo.pdf");
        revertir();

        assertThat(Files.exists(archivo)).isTrue();
        verify(pendientes, never()).eliminarPorId(anyLong());
    }

    @Test
    void siNoPuedeBorrarDespuesDelCommitElPendienteQuedaParaLaLimpieza() throws Exception {
        doReturn(false).when(almacenamiento).eliminar(anyString(), eq("bloqueado.pdf"));

        gestion.eliminar(CarpetaArchivos.REQUERIMIENTOS, "bloqueado.pdf");
        confirmar();

        verify(pendientes, never()).eliminarPorId(anyLong());
    }

    @Test
    void laLimpiezaBorraLosPendientesViejosYConservaLosQueNoPudoBorrar() throws Exception {
        Files.createDirectories(requerimientos);
        Files.write(requerimientos.resolve("huerfano.pdf"), PDF);
        ArchivoPendiente huerfano = new ArchivoPendiente(CarpetaArchivos.REQUERIMIENTOS, "huerfano.pdf");
        huerfano.setId(7L);
        ArchivoPendiente bloqueado = new ArchivoPendiente(CarpetaArchivos.REQUERIMIENTOS, "bloqueado.pdf");
        bloqueado.setId(8L);
        when(pendientes.findTop100ByRegistradoBeforeAndIdGreaterThanOrderByIdAsc(any(), eq(0L))).thenReturn(List.of(huerfano, bloqueado));
        when(pendientes.findTop100ByRegistradoBeforeAndIdGreaterThanOrderByIdAsc(any(), eq(8L))).thenReturn(List.of());
        doReturn(false).when(almacenamiento).eliminar(anyString(), eq("bloqueado.pdf"));

        Instant antes = Instant.now();
        gestion.limpiarPendientes();

        ArgumentCaptor<Instant> limite = ArgumentCaptor.forClass(Instant.class);
        verify(pendientes).findTop100ByRegistradoBeforeAndIdGreaterThanOrderByIdAsc(limite.capture(), eq(0L));
        assertThat(limite.getValue()).isBetween(antes.minus(Duration.ofHours(1)), Instant.now().minus(Duration.ofHours(1)));
        assertThat(Files.exists(requerimientos.resolve("huerfano.pdf"))).isFalse();
        verify(pendientes).eliminarPorId(7L);
        verify(pendientes, never()).eliminarPorId(8L);
    }
}
