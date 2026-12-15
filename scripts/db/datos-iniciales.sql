INSERT INTO tipos_requerimiento (codigo, descripcion)
SELECT nuevo.codigo, nuevo.descripcion
FROM (
    SELECT 'REH' AS codigo, 'Requerimiento de hardware' AS descripcion
    UNION ALL SELECT 'RES', 'Requerimiento de software'
    UNION ALL SELECT 'RED', 'Redes y comunicaciones'
    UNION ALL SELECT 'ACC', 'Accesos y permisos'
) AS nuevo
WHERE NOT EXISTS (
    SELECT 1 FROM tipos_requerimiento AS tipo WHERE tipo.codigo = nuevo.codigo
);

INSERT INTO categorias_tipo (descripcion, oid_tipo_requerimiento)
SELECT nueva.descripcion, tipo.id
FROM (
    SELECT 'REH' AS codigo, 'Equipos' AS descripcion
    UNION ALL SELECT 'REH', 'Periféricos'
    UNION ALL SELECT 'REH', 'Impresoras'
    UNION ALL SELECT 'RES', 'Instalación'
    UNION ALL SELECT 'RES', 'Licencias'
    UNION ALL SELECT 'RES', 'Errores'
    UNION ALL SELECT 'RED', 'Conexión'
    UNION ALL SELECT 'RED', 'VPN'
    UNION ALL SELECT 'RED', 'Correo'
    UNION ALL SELECT 'ACC', 'Alta de usuario'
    UNION ALL SELECT 'ACC', 'Permisos'
    UNION ALL SELECT 'ACC', 'Contraseñas'
) AS nueva
JOIN tipos_requerimiento AS tipo ON tipo.codigo = nueva.codigo
WHERE NOT EXISTS (
    SELECT 1 FROM categorias_tipo AS categoria
    WHERE categoria.oid_tipo_requerimiento = tipo.id AND categoria.descripcion = nueva.descripcion
);
