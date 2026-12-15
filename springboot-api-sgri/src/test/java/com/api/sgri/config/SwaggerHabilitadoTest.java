package com.api.sgri.config;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

@Tag("integracion")
@SpringBootTest(properties = "SWAGGER_HABILITADO=true")
@AutoConfigureMockMvc
class SwaggerHabilitadoTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void publicaLaDocumentacionConLasAltasMultipartEnJson() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/requerimiento/nuevo'].post.requestBody.content"
                        + "['multipart/form-data'].encoding.datos.contentType").value("application/json"));
        mockMvc.perform(get("/swagger-ui/index.html")).andExpect(status().isOk());
    }

    @Test
    void laApiSigueExigiendoToken() throws Exception {
        mockMvc.perform(get("/api/requerimiento/resumen")).andExpect(status().isUnauthorized());
    }
}
