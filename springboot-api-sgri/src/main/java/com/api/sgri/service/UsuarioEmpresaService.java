package com.api.sgri.service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.api.sgri.dto.UsuarioActualizarRequest;
import com.api.sgri.dto.UsuarioEmpresaDTO;
import com.api.sgri.dto.UsuarioRegistroRequest;
import com.api.sgri.dto.UsuarioResumenDTO;
import com.api.sgri.exception.BadRequestException;
import com.api.sgri.exception.DuplicateUserException;
import com.api.sgri.exception.ForbiddenException;
import com.api.sgri.exception.NotFoundException;
import com.api.sgri.exception.TooManyRequestsException;
import com.api.sgri.mapper.UsuarioEmpresaMapper;
import com.api.sgri.model.ArchivoAdjunto;
import com.api.sgri.model.ArchivoComentario;
import com.api.sgri.model.CarpetaArchivos;
import com.api.sgri.model.Comentario;
import com.api.sgri.model.Requerimiento;
import com.api.sgri.model.UsuarioEmpresa;
import com.api.sgri.repository.UsuarioEmpresaRepository;
import com.api.sgri.security.LimitesDeAcceso;
import com.api.sgri.security.UsuarioActual;

@Service
public class UsuarioEmpresaService {

    static final String MENSAJE_PASSWORD_INSEGURA =
            "La contraseña debe tener al menos 8 caracteres, una minúscula, una mayúscula, un número y un carácter especial";

    static final String MENSAJE_PASSWORD_ACTUAL_REQUERIDA = "Para cambiar el email o la contraseña, ingresá tu contraseña actual";
    static final String MENSAJE_PASSWORD_ACTUAL_INCORRECTA = "La contraseña actual no es correcta";

    private static final Pattern PASSWORD_SEGURA =
            Pattern.compile("^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[^A-Za-z0-9]).{8,}$");
    private static final int PASSWORD_MAX_BYTES = 72;

    @Autowired
    private UsuarioEmpresaRepository usuarioEmpresaRepository;

    @Autowired
    private UsuarioEmpresaMapper usuarioEmpresaMapper;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private UsuarioActual usuarioActual;

    @Autowired
    private GestionArchivosService gestionArchivosService;

    @Autowired
    private LimitesDeAcceso limitesDeAcceso;

    public UsuarioEmpresa crearUsuarioEmpresa(UsuarioRegistroRequest request) throws BadRequestException, DuplicateUserException {
        validarPassword(request.getPassword());

        if (usuarioEmpresaRepository.existsByEmail(request.getEmail())
                || usuarioEmpresaRepository.existsByUserName(request.getUserName())
                || usuarioEmpresaRepository.existsByLegajo(request.getLegajo())) {
            throw new DuplicateUserException("Nombre de usuario, email o legajo duplicado");
        }

        UsuarioEmpresa usuarioEmpresa = new UsuarioEmpresa(
                request.getNombre(),
                request.getApellido(),
                request.getEmail(),
                passwordEncoder.encode(request.getPassword()),
                request.getUserName(),
                request.getLegajo(),
                request.getCargo(),
                request.getDepartamento());

        return guardar(usuarioEmpresa);
    }

    public UsuarioEmpresa getUsuarioEmpresaByIdEntity(Long id) throws NotFoundException {
        return usuarioEmpresaRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Usuario no encontrado"));
    }

    public UsuarioEmpresaDTO updateUsuarioEmpresa(Long id, UsuarioActualizarRequest request)
            throws ForbiddenException, NotFoundException, BadRequestException, DuplicateUserException, TooManyRequestsException {
        verificarPropietario(id);
        UsuarioEmpresa usuarioEmpresa = getUsuarioEmpresaByIdEntity(id);

        boolean cambiaPassword = !esVacio(request.getPassword());
        if (cambiaPassword) {
            validarPassword(request.getPassword());
        }

        boolean cambiaEmail = !request.getEmail().equals(usuarioEmpresa.getEmail());
        if (cambiaPassword || cambiaEmail) {
            verificarPasswordActual(usuarioEmpresa, request.getPasswordActual());
        }

        if (cambiaEmail && usuarioEmpresaRepository.existsByEmail(request.getEmail())) {
            throw new DuplicateUserException("Ya existe un usuario con ese email");
        }

        usuarioEmpresa.setEmail(request.getEmail());
        usuarioEmpresa.setCargo(request.getCargo());
        usuarioEmpresa.setDepartamento(request.getDepartamento());
        if (cambiaPassword) {
            usuarioEmpresa.setPassword(passwordEncoder.encode(request.getPassword()));
            usuarioEmpresa.setTokensValidosDesde(Instant.now().truncatedTo(ChronoUnit.SECONDS));
        }

        return usuarioEmpresaMapper.toDTO(guardar(usuarioEmpresa));
    }

    public List<UsuarioResumenDTO> getUsuarioEmpresas() {
        return usuarioEmpresaRepository.findAll().stream()
                .map(usuarioEmpresaMapper::toResumen)
                .toList();
    }

    public UsuarioEmpresaDTO getUsuarioEmpresaById(Long id) throws ForbiddenException, NotFoundException {
        verificarPropietario(id);
        return usuarioEmpresaMapper.toDTO(getUsuarioEmpresaByIdEntity(id));
    }

    public UsuarioEmpresa getUsuarioEmpresaByUserName(String userName) {
        return usuarioEmpresaRepository.findByUserName(userName).orElse(null);
    }

    @Transactional(rollbackFor = Exception.class)
    public UsuarioEmpresa deleteUsuarioEmpresa(Long id) throws ForbiddenException, NotFoundException {
        verificarPropietario(id);
        UsuarioEmpresa usuario = getUsuarioEmpresaByIdEntity(id);
        eliminarArchivosDe(usuario);
        usuarioEmpresaRepository.delete(usuario);
        return usuario;
    }

    @Transactional(rollbackFor = Exception.class)
    public UsuarioEmpresa actualizarFotoPerfil(Long id, MultipartFile archivo)
            throws ForbiddenException, IOException, NotFoundException, BadRequestException {
        verificarPropietario(id);
        UsuarioEmpresa usuario = getUsuarioEmpresaByIdEntity(id);

        String fotoAnterior = usuario.getFotoPerfil();
        String fotoNueva = gestionArchivosService.guardar(archivo, CarpetaArchivos.FOTOS, FormatoArchivo.IMAGENES).ruta();

        usuario.setFotoPerfil(fotoNueva);
        UsuarioEmpresa actualizado = usuarioEmpresaRepository.save(usuario);
        if (fotoAnterior != null) {
            gestionArchivosService.eliminar(carpetaDeFoto(fotoAnterior), fotoAnterior);
        }
        return actualizado;
    }

    private void eliminarArchivosDe(UsuarioEmpresa usuario) {
        if (usuario.getFotoPerfil() != null) {
            gestionArchivosService.eliminar(carpetaDeFoto(usuario.getFotoPerfil()), usuario.getFotoPerfil());
        }

        Map<Long, Requerimiento> requerimientos = new LinkedHashMap<>();
        usuario.getRequerimientosEmitidos().forEach(requerimiento -> requerimientos.putIfAbsent(requerimiento.getId(), requerimiento));
        usuario.getRequerimientosPropietario().forEach(requerimiento -> requerimientos.putIfAbsent(requerimiento.getId(), requerimiento));

        Map<Long, Comentario> comentarios = new LinkedHashMap<>();
        for (Requerimiento requerimiento : requerimientos.values()) {
            for (ArchivoAdjunto archivoAdjunto : requerimiento.getArchivosAdjuntos()) {
                gestionArchivosService.eliminar(CarpetaArchivos.REQUERIMIENTOS, archivoAdjunto.getRuta());
            }
            requerimiento.getComentarios().forEach(comentario -> comentarios.putIfAbsent(comentario.getId(), comentario));
        }
        usuario.getComentarios().forEach(comentario -> comentarios.putIfAbsent(comentario.getId(), comentario));

        Set<Long> archivosComentario = new HashSet<>();
        for (Comentario comentario : comentarios.values()) {
            for (ArchivoComentario archivoComentario : comentario.getArchivosComentario()) {
                if (archivosComentario.add(archivoComentario.getId())) {
                    gestionArchivosService.eliminar(CarpetaArchivos.COMENTARIOS, archivoComentario.getRuta());
                }
            }
        }
    }

    private static CarpetaArchivos carpetaDeFoto(String ruta) {
        return AlmacenamientoArchivosService.esNombreGenerado(ruta) ? CarpetaArchivos.FOTOS : CarpetaArchivos.REQUERIMIENTOS;
    }

    private void verificarPropietario(Long id) throws ForbiddenException {
        if (!id.equals(usuarioActual.id())) {
            throw new ForbiddenException("Un usuario solo puede ver y modificar sus propios datos");
        }
    }

    private UsuarioEmpresa guardar(UsuarioEmpresa usuarioEmpresa) throws DuplicateUserException {
        try {
            return usuarioEmpresaRepository.save(usuarioEmpresa);
        } catch (DataIntegrityViolationException e) {
            throw new DuplicateUserException("Nombre de usuario, email o legajo duplicado", e);
        }
    }

    private void verificarPasswordActual(UsuarioEmpresa usuarioEmpresa, String passwordActual)
            throws BadRequestException, TooManyRequestsException {
        if (esVacio(passwordActual)) {
            throw new BadRequestException(MENSAJE_PASSWORD_ACTUAL_REQUERIDA);
        }
        String clave = LimitesDeAcceso.claveDeUsuario(usuarioEmpresa.getId());
        Optional<Duration> bloqueo = limitesDeAcceso.loginPorUsuario().bloqueo(clave);
        if (bloqueo.isPresent()) {
            throw new TooManyRequestsException(bloqueo.get());
        }
        if (!passwordEncoder.matches(passwordActual, usuarioEmpresa.getPassword())) {
            limitesDeAcceso.loginPorUsuario().consumir(clave);
            throw new BadRequestException(MENSAJE_PASSWORD_ACTUAL_INCORRECTA);
        }
    }

    private void validarPassword(String password) throws BadRequestException {
        if (password.getBytes(StandardCharsets.UTF_8).length > PASSWORD_MAX_BYTES) {
            throw new BadRequestException("La contraseña no puede superar los 72 caracteres");
        }
        if (!PASSWORD_SEGURA.matcher(password).matches()) {
            throw new BadRequestException(MENSAJE_PASSWORD_INSEGURA);
        }
    }

    private static boolean esVacio(String valor) {
        return valor == null || valor.isBlank();
    }
}
