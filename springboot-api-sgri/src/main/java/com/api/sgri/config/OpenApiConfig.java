package com.api.sgri.config;

import org.springdoc.core.customizers.OperationCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.Encoding;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;

@Configuration
public class OpenApiConfig {

    private static final String ESQUEMA_TOKEN = "token";
    private static final String PARTE_DATOS = "datos";

    @Bean
    public OpenAPI openApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("SGRI")
                        .version("v1")
                        .description("API de gestión de requerimientos e incidencias. Para usar los endpoints con candado, "
                                + "iniciar sesión en POST /api/usuario-empresa/credenciales y pegar en Authorize el token "
                                + "que viene en el campo data."))
                .components(new Components().addSecuritySchemes(ESQUEMA_TOKEN, new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList(ESQUEMA_TOKEN));
    }

    @Bean
    public OperationCustomizer datosMultipartComoJson() {
        return (operacion, metodo) -> {
            Content contenido = operacion.getRequestBody() == null ? null : operacion.getRequestBody().getContent();
            var multipart = contenido == null ? null : contenido.get(MediaType.MULTIPART_FORM_DATA_VALUE);
            if (multipart != null && multipart.getSchema().getProperties() != null
                    && multipart.getSchema().getProperties().containsKey(PARTE_DATOS)) {
                multipart.addEncoding(PARTE_DATOS, new Encoding().contentType(MediaType.APPLICATION_JSON_VALUE));
            }
            return operacion;
        };
    }
}
