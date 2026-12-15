package com.api.sgri.controller;

import java.io.IOException;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.api.sgri.dto.AuthDTO;
import com.api.sgri.dto.UsuarioActualizarRequest;
import com.api.sgri.dto.UsuarioEmpresaDTO;
import com.api.sgri.dto.UsuarioRegistroRequest;
import com.api.sgri.exception.BadRequestException;
import com.api.sgri.exception.DuplicateUserException;
import com.api.sgri.exception.ForbiddenException;
import com.api.sgri.exception.NotFoundException;
import com.api.sgri.exception.TooManyRequestsException;
import com.api.sgri.exception.UnauthorizedException;
import com.api.sgri.mapper.UsuarioEmpresaMapper;
import com.api.sgri.model.UsuarioEmpresa;
import com.api.sgri.response.ResponseFactory;
import com.api.sgri.service.AuthService;
import com.api.sgri.service.UsuarioEmpresaService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@Tag(name = "Usuarios")
@RestController
@RequestMapping("api/usuario-empresa")
public class UsuarioEmpresaController {

    @Autowired
    private AuthService authService;

    @Autowired
    private ResponseFactory responseFactory;

    @Autowired
    private UsuarioEmpresaService usuarioEmpresaService;

    @Autowired
    private UsuarioEmpresaMapper usuarioEmpresaMapper;

    @GetMapping("/usuarios")
    @Operation(summary = "Lista los usuarios")
    public ResponseEntity<Object> getUsuarios() {
        return responseFactory.ok("Usuarios obtenidos con éxito", usuarioEmpresaService.getUsuarioEmpresas());
    }

    @GetMapping("/usuarios/{id}")
    @Operation(summary = "Obtiene los datos del propio usuario")
    public ResponseEntity<Object> getUsuario(@PathVariable Long id) throws ForbiddenException, NotFoundException {
        return responseFactory.ok("Usuario obtenido con éxito", usuarioEmpresaService.getUsuarioEmpresaById(id));
    }

    @PostMapping("/credenciales")
    @Operation(summary = "Inicia sesión y devuelve el token")
    @SecurityRequirements
    public ResponseEntity<Object> loginByCredentials(@Valid @RequestBody AuthDTO authDTO)
            throws UnauthorizedException, TooManyRequestsException {
        String authToken = authService.loginByCredentials(authDTO.getUserName(), authDTO.getPassword());
        return responseFactory.ok("usuario autenticado", authToken);
    }

    @PostMapping("/registracion")
    @Operation(summary = "Registra un usuario")
    @SecurityRequirements
    public ResponseEntity<Object> createUsuario(@Valid @RequestBody UsuarioRegistroRequest request)
            throws BadRequestException, DuplicateUserException {
        UsuarioEmpresa usuarioEmpresa = usuarioEmpresaService.crearUsuarioEmpresa(request);
        return responseFactory.created("Se ha registrado el usuario", usuarioEmpresaMapper.toDTO(usuarioEmpresa));
    }

    @PutMapping("/usuarios/{id}")
    @Operation(summary = "Actualiza el propio usuario")
    public ResponseEntity<Object> updateUsuario(@PathVariable Long id, @Valid @RequestBody UsuarioActualizarRequest request)
            throws ForbiddenException, BadRequestException, NotFoundException, DuplicateUserException, TooManyRequestsException {
        UsuarioEmpresaDTO usuarioActualizado = usuarioEmpresaService.updateUsuarioEmpresa(id, request);
        return responseFactory.ok("Usuario actualizado con éxito", usuarioActualizado);
    }

    @DeleteMapping("/usuarios/{id}")
    @Operation(summary = "Elimina el propio usuario")
    public ResponseEntity<Object> deleteUsuario(@PathVariable Long id) throws ForbiddenException, NotFoundException {
        UsuarioEmpresa usuarioEliminado = usuarioEmpresaService.deleteUsuarioEmpresa(id);
        return responseFactory.ok("Usuario eliminado con éxito", usuarioEmpresaMapper.toDTO(usuarioEliminado));
    }

    @PostMapping("/usuarios/{id}/fotoPerfil")
    @Operation(summary = "Actualiza la foto de perfil")
    public ResponseEntity<Object> actualizarFotoPerfil(@PathVariable Long id, @RequestParam("archivo") MultipartFile archivo)
            throws ForbiddenException, IOException, NotFoundException, BadRequestException {
        UsuarioEmpresa usuarioActualizado = usuarioEmpresaService.actualizarFotoPerfil(id, archivo);
        return responseFactory.ok("Foto de perfil actualizada correctamente", usuarioEmpresaMapper.toDTO(usuarioActualizado));
    }

}
