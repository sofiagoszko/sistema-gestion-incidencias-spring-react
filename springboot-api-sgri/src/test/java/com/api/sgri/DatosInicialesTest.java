package com.api.sgri;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.support.EncodedResource;
import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.ScriptUtils;
import org.springframework.transaction.annotation.Transactional;

@Tag("integracion")
@SpringBootTest
@Transactional
class DatosInicialesTest {

    private static final EncodedResource SCRIPT = new EncodedResource(
            new FileSystemResource("../scripts/db/datos-iniciales.sql"), StandardCharsets.UTF_8);

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void elScriptCargaTiposYCategoriasSinDuplicarlos() {
        ejecutarScript();
        ejecutarScript();

        assertThat(jdbcTemplate.queryForList("""
                SELECT codigo FROM tipos_requerimiento
                WHERE codigo IN ('REH', 'RES', 'RED', 'ACC')
                """, String.class)).containsExactlyInAnyOrder("REH", "RES", "RED", "ACC");
        assertThat(jdbcTemplate.queryForList("""
                SELECT CONCAT(tipo.codigo, ': ', categoria.descripcion)
                FROM categorias_tipo categoria
                JOIN tipos_requerimiento tipo ON tipo.id = categoria.oid_tipo_requerimiento
                WHERE tipo.codigo IN ('REH', 'RES', 'RED', 'ACC')
                """, String.class)).containsExactlyInAnyOrder(
                        "REH: Equipos", "REH: Periféricos", "REH: Impresoras",
                        "RES: Instalación", "RES: Licencias", "RES: Errores",
                        "RED: Conexión", "RED: VPN", "RED: Correo",
                        "ACC: Alta de usuario", "ACC: Permisos", "ACC: Contraseñas");
    }

    private void ejecutarScript() {
        jdbcTemplate.execute((ConnectionCallback<Void>) conexion -> {
            ScriptUtils.executeSqlScript(conexion, SCRIPT);
            return null;
        });
    }
}
