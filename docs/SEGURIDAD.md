# Seguridad

Este documento describe los controles de seguridad de SGRI después de la revisión de seguridad y calidad de diciembre de 2026. Hay que actualizarlo con cada cambio que toque la autenticación, los permisos, los archivos o la configuración.

Ante una vulnerabilidad, no abrir un issue público: avisar en privado a los integrantes del equipo.

## Autenticación

- Login con `POST /api/usuario-empresa/credenciales`. Si las credenciales son correctas, la API devuelve un JWT firmado con HS256.
- El token lleva el id y el nombre de usuario y vence según `JWT_EXPIRACION` (10 horas por defecto). Todas las demás rutas de `/api` lo exigen en el header `Authorization: Bearer <token>`.
- La clave de firma sale de la variable de entorno `JWT_SECRET`, de al menos 32 caracteres: sin ella la API no arranca. El secreto anterior estaba escrito en el código y quedó en el historial de Git, así que nunca hay que reutilizarlo.
- Cada request compara el token con la base: se rechaza si la cuenta ya no existe o si el token se emitió antes del último cambio de contraseña (`SesionesVigentes`). Cambiar la contraseña cierra todas las sesiones abiertas.
- Para cambiar el email o la contraseña hay que enviar la contraseña actual (`passwordActual`). Los intentos fallidos cuentan para el límite de login por usuario.
- El nombre de usuario, el email y el legajo tienen una restricción única en la base. Si hay registros repetidos de antes, Hibernate no puede crearla y lo avisa en el log al arrancar: hay que corregirlos a mano.
- Un usuario inexistente y una contraseña incorrecta reciben la misma respuesta (401, "Credenciales inválidas"). En los dos casos se compara contra un hash BCrypt para que el tiempo de respuesta no delate cuál fue.
- Las contraseñas se guardan con BCrypt. Política: al menos 8 caracteres, con una minúscula, una mayúscula, un número y un carácter especial, y como máximo 72 bytes, el límite de BCrypt.
- Un token inválido, vencido o mal formado recibe 401 con el formato de error de la API. El front, ante cualquier 401, borra la sesión y vuelve al login.
- Sesiones `STATELESS`: el servidor no guarda estado de sesión ni usa cookies.

## Autorización

La regla general es la siguiente: cualquier usuario autenticado lee todos los requerimientos y sus comentarios y adjuntos, pero solo el emisor o el destinatario de un requerimiento lo modifican. El emisor siempre sale del token, nunca de lo que manda el cliente.

| Recurso | Leer | Crear | Modificar | Borrar |
| --- | --- | --- | --- | --- |
| Usuarios | Listado con id, nombre y apellido para cualquier usuario autenticado; el detalle, solo el propio | Registro público | Solo el propio | Solo el propio |
| Requerimientos | Cualquier usuario autenticado | Cualquier usuario autenticado; el servidor fija emisor, fecha, código y estado | Emisor o destinatario; solo estado y destinatario | No hay endpoint |
| Comentarios | Cualquier usuario autenticado | Emisor o destinatario del requerimiento | No hay endpoint | No hay endpoint |
| Adjuntos | Cualquier usuario autenticado, con token | Emisor o destinatario del requerimiento | No aplica | Emisor o destinatario del requerimiento |
| Tipos y categorías | Cualquier usuario autenticado | Rol `ADMIN`, que hoy no tiene ningún usuario | No hay endpoint | No hay endpoint |

Borrar una cuenta borra en cascada, de forma intencional, los requerimientos que el usuario emitió y los que tiene asignados, aunque los haya emitido otra persona, junto con todos sus comentarios y adjuntos. No se puede deshacer.

Como el registro es público y cualquier usuario autenticado lee todos los requerimientos, la API no debe quedar expuesta fuera de la red de la empresa.

Rutas públicas: `POST /api/usuario-empresa/credenciales`, `POST /api/usuario-empresa/registracion` y `GET /actuator/health`. Solo con `SWAGGER_HABILITADO=true` también es pública la documentación de la API (`/swagger-ui.html`, `/swagger-ui/**` y `/v3/api-docs/**`); por defecto está deshabilitada y no conviene habilitarla en producción, porque describe todos los endpoints. Cualquier otra ruta fuera de `/api` se rechaza (`denyAll`). Los controles están en los services (`RequerimientoService.verificarParte` y `UsuarioEmpresaService`), no en el front: ocultar un botón en la interfaz es solo una ayuda de uso.

Los DTOs de entrada (`*Request`) solo tienen los campos que el cliente puede definir y se validan con Bean Validation. Las respuestas exponen DTOs, nunca entidades, y los usuarios anidados en requerimientos y comentarios se reducen a id, nombre y apellido.

## Archivos

- Adjuntos de requerimientos y comentarios: PDF, DOC, DOCX, XLS y XLSX. Fotos de perfil: JPG y PNG.
- La extensión tiene que estar en la lista y los primeros bytes del archivo tienen que coincidir con la firma del formato. El `Content-Type` que declara el cliente no se usa.
- Límites: 1 MB por archivo y 10 MB por request (`MAX_TAMANIO_ARCHIVO` y `MAX_TAMANIO_REQUEST`), y 5 adjuntos por requerimiento o comentario (`MAX_ADJUNTOS`).
- Cada archivo se guarda con un nombre UUID y la extensión validada. El nombre original solo se guarda en la base para mostrarlo. Antes de escribir y antes de leer se normaliza la ruta y se verifica que quede dentro de la carpeta configurada.
- La descarga exige token y siempre se sirve como `attachment`, con el tipo MIME del formato validado y el nombre codificado en el header `Content-Disposition`. Junto con `X-Content-Type-Options: nosniff`, el navegador nunca ejecuta un archivo subido en el origen de la API.
- Si falla el guardado en la base después de escribir un archivo, el archivo queda registrado como pendiente y una tarea periódica lo borra (`LIMPIEZA_ARCHIVOS_INTERVALO` y `LIMPIEZA_ARCHIVOS_ANTIGUEDAD`). No quedan archivos huérfanos en disco.

## Rate limiting

El limitador usa Bucket4j y guarda el estado en memoria. Al superar un límite, la API responde 429 con el header `Retry-After`.

| Límite | Por defecto | Clave |
| --- | --- | --- |
| Login por IP | 20 intentos por minuto | IP de la conexión |
| Login por usuario | 5 intentos fallidos cada 15 minutos | Id del usuario; si no existe, el nombre sin distinguir mayúsculas ni acentos |
| Registro por IP | 5 registros por hora | IP de la conexión |
| Escrituras por usuario | 30 `POST`, `PUT` o `DELETE` por minuto | Id del usuario autenticado |

Los valores se configuran con las variables `RATE_LIMIT_*` de `docs/DOCKER.md`. El limitador recuerda como máximo `RATE_LIMIT_MAX_CLAVES` IPs y usuarios a la vez, para que la memoria no crezca sin límite. Detrás de un proxy inverso, todas las IPs se ven como la del proxy: ver la nota sobre `SERVER_FORWARDHEADERSSTRATEGY` en `docs/DOCKER.md`.

## CORS, CSRF y headers

- CORS solo se aplica a `/api/**`, con los orígenes de `CORS_ORIGENES`, los métodos `GET`, `POST`, `PUT`, `DELETE` y `OPTIONS`, y los headers `Authorization` y `Content-Type`. Expone `Content-Disposition` y `Retry-After` y no permite credenciales, porque el token viaja en un header y no en una cookie.
- CSRF está deshabilitado a propósito: la API no usa cookies, así que un sitio ajeno no puede hacer requests autenticados en nombre del usuario. Si el token pasa a una cookie, hay que reactivarlo.
- La API mantiene los headers por defecto de Spring Security: `X-Content-Type-Options: nosniff`, `X-Frame-Options: DENY` y `Cache-Control: no-store`. HSTS solo se envía sobre HTTPS.
- nginx agrega en el front una Content Security Policy con `script-src 'self'` y `connect-src` limitado a la API, `frame-ancestors 'none'`, `Referrer-Policy` y `Permissions-Policy`, y oculta su versión.
- Actuator solo expone `/actuator/health`, que devuelve `{"status":"UP"}` sin detalles. El resto de los endpoints responde 401.
- Ni la API ni el front terminan TLS: en producción tienen que estar detrás de un proxy con HTTPS.

## Formato de errores

Todos los errores salen del `GlobalExceptionHandler` con el formato de `HttpBodyResponse`: `status`, `statusCode`, `message`, `userFriendlyMessage`, `data`, `timestamp` y `path`.

| Situación | Código |
| --- | --- |
| Datos inválidos, formato de archivo no permitido o límite de adjuntos alcanzado | 400 |
| Sin token, token inválido o credenciales incorrectas | 401 |
| Usuario autenticado sin permiso sobre el recurso | 403 |
| Recurso inexistente | 404 |
| Usuario, email o legajo duplicado | 409 |
| Rate limit superado | 429 |
| Cualquier otro error | 500, con un mensaje genérico |

En un 500, el detalle (excepción, SQL, rutas del servidor) solo va al log del servidor, nunca a la respuesta.

## Logs y secretos

- Nunca se loguean contraseñas, tokens ni bodies de requests. Los DTOs y entidades con contraseña la excluyen de su `toString`.
- El nivel por defecto es `INFO`, sin `show-sql`. El front no escribe respuestas ni tokens en la consola.
- Secretos y credenciales entran solo por variables de entorno (`JWT_SECRET`, `DB_URL`, `DB_USER`, `DB_PASSWORD`). `application.properties` está versionado únicamente con placeholders y valores por defecto no sensibles.
- `application-local.properties` (perfil `local`) y los `.env` del front están en `.gitignore` y en los `.dockerignore`.
- `VITE_API_URL` es pública: queda en el JavaScript que descarga el navegador. Nunca poner secretos en variables `VITE_`.
- El CI no usa secretos del repositorio. El de integración genera un `JWT_SECRET` aleatorio en cada ejecución y lo enmascara en el log.
