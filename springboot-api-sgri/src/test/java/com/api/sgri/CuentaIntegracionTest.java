package com.api.sgri;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.api.sgri.model.UsuarioEmpresa;
import com.api.sgri.repository.UsuarioEmpresaRepository;
import com.jayway.jsonpath.JsonPath;

@Tag("integracion")
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class CuentaIntegracionTest {

    private static final String PASSWORD = "Segura#2026";
    private static final String PASSWORD_NUEVA = "Nueva#2026";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UsuarioEmpresaRepository usuarioEmpresaRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private Long id;

    @BeforeEach
    void crearUsuario() {
        id = usuarioEmpresaRepository.saveAndFlush(usuario("prueba.cuenta", "cuenta@prueba.test", 2000000001)).getId();
    }

    private UsuarioEmpresa usuario(String userName, String email, int legajo) {
        return new UsuarioEmpresa("Ana", "Prueba", email, passwordEncoder.encode(PASSWORD), userName, legajo, "Cargo 1", "Departamento 2",
                null, null, null);
    }

    private String login(String userName, String password) throws Exception {
        String respuesta = mockMvc.perform(post("/api/usuario-empresa/credenciales")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userName\":\"" + userName + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return "Bearer " + JsonPath.read(respuesta, "$.data");
    }

    private void verResumen(String token, int esperado) throws Exception {
        mockMvc.perform(get("/api/requerimiento/resumen").header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().is(esperado));
    }

    @Test
    void cambiarLaPasswordRevocaElTokenAnterior() throws Exception {
        String token = login("prueba.cuenta", PASSWORD);
        verResumen(token, 200);
        Thread.sleep(1100);

        mockMvc.perform(put("/api/usuario-empresa/usuarios/" + id)
                        .header(HttpHeaders.AUTHORIZATION, token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"cuenta@prueba.test","cargo":"Cargo 1","departamento":"Departamento 2",
                                 "password":"%s","passwordActual":"%s"}
                                """.formatted(PASSWORD_NUEVA, PASSWORD)))
                .andExpect(status().isOk());

        verResumen(token, 401);
        verResumen(login("prueba.cuenta", PASSWORD_NUEVA), 200);
    }

    @Test
    void borrarLaCuentaInvalidaSuToken() throws Exception {
        String token = login("prueba.cuenta", PASSWORD);

        mockMvc.perform(delete("/api/usuario-empresa/usuarios/" + id).header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isOk());

        verResumen(token, 401);
    }

    @Test
    void laBaseRechazaUsuariosRepetidos() {
        assertThatThrownBy(() -> usuarioEmpresaRepository.saveAndFlush(usuario("otro.usuario", "cuenta@prueba.test", 2000000002)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
