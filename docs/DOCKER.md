# Docker de SGRI

El sistema se distribuye en dos imágenes: `sgri-api`, la API de Spring Boot construida desde `springboot-api-sgri/Dockerfile`, y `sgri-web`, el front de React servido por nginx y construido desde `react-app-ec/ec/Dockerfile`. La base de datos no forma parte de ninguna imagen: en local se usa un contenedor `mysql:8.4` y en cada entorno, la base que ese entorno provea.

El CI construye las dos imágenes en cada pull request para detectar a tiempo un Dockerfile roto, y el CD las construye para cada release como `sgri-api:X.Y.Z` y `sgri-web:X.Y.Z` (ver `docs/CD.md`). Las imágenes no se publican en ningún registro: para desplegar una versión, se reconstruye desde su tag.

## Construcción

Ejecutar los comandos desde la raíz del repositorio:

```powershell
# API
docker build -t sgri-api springboot-api-sgri

# Front: VITE_API_URL es la URL pública de la API, terminada en /api
docker build --build-arg VITE_API_URL=http://localhost:8080/api -t sgri-web react-app-ec/ec
```

La imagen de la API compila con la versión de Maven fijada en el wrapper (`sh ./mvnw`) y no ejecuta los tests, porque ya los ejecuta el CI. La imagen del front falla si falta `VITE_API_URL`.

Para construir una versión publicada, hacer checkout de su tag (`git checkout X.Y.Z`) y usar la versión como tag de la imagen, por ejemplo `docker build -t sgri-api:1.0.0 springboot-api-sgri`.

## Ejecución local

```powershell
# Generar los secretos de la sesión (no se escriben en ningún archivo)
$rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
$bytes = New-Object byte[] 48
$rng.GetBytes($bytes); $env:JWT_SECRET = [Convert]::ToBase64String($bytes)
$rng.GetBytes($bytes); $env:DB_PASSWORD = [Convert]::ToBase64String($bytes)
$env:MYSQL_PASSWORD = $env:DB_PASSWORD

# Red y base de datos
docker network create sgri
docker run -d --name sgri-mysql --network sgri --restart unless-stopped -e MYSQL_RANDOM_ROOT_PASSWORD=yes -e MYSQL_DATABASE=sgri -e MYSQL_USER=sgri -e MYSQL_PASSWORD -v sgri-mysql:/var/lib/mysql mysql:8.4

# API y front
docker run -d --name sgri-api --network sgri --restart unless-stopped -p 127.0.0.1:8080:8080 -e DB_URL=jdbc:mysql://sgri-mysql:3306/sgri -e DB_USER=sgri -e DB_PASSWORD -e JWT_SECRET -e APP_BASE_URL=http://localhost:8080 -e CORS_ORIGENES=http://localhost:4173 -v sgri-uploads:/app/uploads sgri-api
docker run -d --name sgri-web --restart unless-stopped -p 127.0.0.1:4173:4173 sgri-web

# Estado y logs
docker ps --filter name=sgri-
docker logs -f sgri-api
```

La base arranca sin tipos de requerimiento ni categorías. Cuando la API esté `healthy`, cargarlos con el script de datos iniciales, que se puede repetir sin duplicar nada:

```powershell
docker cp scripts/db/datos-iniciales.sql sgri-mysql:/tmp/datos-iniciales.sql
docker exec sgri-mysql sh -c 'MYSQL_PWD=$MYSQL_PASSWORD mysql -u$MYSQL_USER --default-character-set=utf8mb4 $MYSQL_DATABASE < /tmp/datos-iniciales.sql'
```

`-e VARIABLE` sin valor toma el valor de la variable de entorno de la sesión, así los secretos no quedan escritos en el comando ni en el historial. La base no publica puertos: solo la API la alcanza, por la red `sgri`. Si la API arranca antes de que MySQL esté listo, falla y `--restart unless-stopped` la vuelve a iniciar hasta que conecta.

`DB_PASSWORD` tiene que ser la misma con la que se creó el volumen `sgri-mysql`. Generarla una sola vez y guardarla en un gestor de contraseñas; si se pierde, la única salida es borrar el volumen, y con él los datos. Un `JWT_SECRET` nuevo solo invalida las sesiones abiertas. No reutilizar en local los secretos de otro entorno.

## Variables de la API

| Variable | Por defecto | Uso |
| --- | --- | --- |
| `DB_URL` | obligatoria | URL JDBC de MySQL |
| `DB_USER` | obligatoria | Usuario de la base |
| `DB_PASSWORD` | obligatoria | Contraseña de la base |
| `JWT_SECRET` | obligatoria | Clave de firma de los tokens; al menos 32 bytes. Sin ella la API no arranca |
| `JWT_EXPIRACION` | `10h` | Duración de los tokens |
| `APP_BASE_URL` | `http://localhost:8080` | Origen público de la API tal como lo ve el navegador; con él se arman las URLs de descarga de adjuntos |
| `CORS_ORIGENES` | `http://localhost:5173,http://localhost:4173` | Orígenes del front habilitados, separados por coma |
| `SWAGGER_HABILITADO` | `false` | Publica la documentación de la API en `/swagger-ui.html` y `/v3/api-docs`, sin token. Dejarla deshabilitada en producción |
| `PORT` | `8080` | Puerto interno de la API |
| `JPA_DDL_AUTO` | `update` | Estrategia de Hibernate para el esquema |
| `MAX_TAMANIO_ARCHIVO` | `1MB` | Tamaño máximo de cada archivo subido |
| `MAX_TAMANIO_REQUEST` | `10MB` | Tamaño máximo de cada request multipart |
| `MAX_ADJUNTOS` | `5` | Adjuntos por requerimiento o comentario |
| `PAGINACION_TAMANIO` | `10` | Tamaño de página por defecto de los listados |
| `PAGINACION_MAX` | `50` | Tamaño de página máximo |
| `RUTA_ADJUNTOS_REQUERIMIENTOS` | `uploads/requerimientos` | Carpeta de adjuntos de requerimientos |
| `RUTA_ADJUNTOS_COMENTARIOS` | `uploads/comentarios` | Carpeta de adjuntos de comentarios |
| `RUTA_FOTOS_PERFIL` | `uploads/fotos` | Carpeta de fotos de perfil |
| `LIMPIEZA_ARCHIVOS_INTERVALO` | `10m` | Cada cuánto se borran los archivos de operaciones que no terminaron |
| `LIMPIEZA_ARCHIVOS_ANTIGUEDAD` | `1h` | Antigüedad mínima de un archivo pendiente para borrarlo |
| `RATE_LIMIT_LOGIN_IP` y `RATE_LIMIT_LOGIN_IP_VENTANA` | `20` en `1m` | Intentos de login por IP |
| `RATE_LIMIT_LOGIN_USUARIO` y `RATE_LIMIT_LOGIN_USUARIO_VENTANA` | `5` en `15m` | Intentos de login por usuario |
| `RATE_LIMIT_REGISTRO_IP` y `RATE_LIMIT_REGISTRO_IP_VENTANA` | `5` en `1h` | Registros por IP |
| `RATE_LIMIT_ESCRITURAS` y `RATE_LIMIT_ESCRITURAS_VENTANA` | `30` en `1m` | Altas, cambios y borrados por usuario autenticado |
| `RATE_LIMIT_MAX_CLAVES` | `10000` | IPs y usuarios que el limitador recuerda a la vez |

Las rutas relativas se resuelven desde `/app`, así que en la imagen los archivos quedan dentro del volumen `/app/uploads`. `APP_BASE_URL` y `VITE_API_URL` tienen que apuntar a la misma API: `VITE_API_URL` es `APP_BASE_URL` seguido de `/api`. Si cambia `MAX_ADJUNTOS`, cambiar también `MAX_ADJUNTOS` en `react-app-ec/ec/src/utils/constantes.ts`, que limita la selección en el navegador.

Detrás de un proxy inverso, la API ve la IP del proxy y el rate limiting la trata como un único cliente. Habilitar `SERVER_FORWARDHEADERSSTRATEGY=native` (la propiedad `server.forward-headers-strategy`) solo si el proxy es confiable y reemplaza `X-Forwarded-For`; si no, cualquier cliente puede falsificar su IP. El perfil `local` (`SPRING_PROFILES_ACTIVE=local`) es solo para correr la API fuera de Docker: `application-local.properties` no entra en la imagen.

## Front

`VITE_API_URL` es un build arg y queda escrito en el JavaScript que descarga el navegador: es pública por definición. Nunca pasar secretos en variables `VITE_`. Cambiar la URL de la API exige reconstruir la imagen. El Dockerfile toma el origen de esa URL para el `connect-src` de la Content Security Policy de nginx, así que el navegador solo permite llamadas a esa API.

## Persistencia

La API guarda los archivos subidos en el volumen `/app/uploads`, que pertenece al usuario 10001 de la imagen. Un volumen con nombre (`sgri-uploads`) hereda esos permisos; si se monta una carpeta del host, esa carpeta tiene que permitir escritura al UID 10001. Los datos de MySQL van en su propio volumen (`sgri-mysql`). `docker rm` conserva los volúmenes; `docker volume rm` borra los datos y no forma parte de la operación habitual. La base guarda referencias a los archivos, así que un backup tiene que incluir los dos volúmenes del mismo momento.

## Salud, usuarios y puertos

La API escucha en el puerto 8080 y su healthcheck consulta `/actuator/health`, que devuelve solo `{"status":"UP"}`; el resto de los endpoints de actuator no está expuesto. El healthcheck da 90 segundos de gracia para el arranque. El proceso corre con el usuario `sgri` (UID 10001) y el jar pertenece a root, así que la aplicación no puede modificarlo. La JVM usa hasta el 75 % de la memoria del contenedor (`-XX:MaxRAMPercentage=75`): limitar la memoria con `--memory` para acotar el consumo.

El front escucha en el puerto 4173 con `nginx-unprivileged` (UID 101). Su healthcheck pide `/` y nginx agrega CSP, `X-Content-Type-Options`, `X-Frame-Options`, `Referrer-Policy` y `Permissions-Policy` a todas las respuestas.

## Imágenes y contexto

Los dos Dockerfiles son multi-stage: la etapa de build tiene JDK, Maven, Node y las dependencias de compilación, y la imagen final solo contiene el jar con un JRE, o los archivos estáticos con nginx. Las imágenes base se fijan por tag (`eclipse-temurin:21-jdk-alpine`, `eclipse-temurin:21-jre-alpine`, `node:24-alpine`, `nginxinc/nginx-unprivileged:1.30-alpine`). Para actualizar una imagen base, cambiar el tag en el Dockerfile y en esta lista.

Los `.dockerignore` dejan fuera del contexto `target/`, `node_modules/`, `dist/`, `uploads/`, `.env` y `application-local.properties`. Ninguna imagen incluye secretos ni configuración local: toda la configuración entra por variables de entorno al crear el contenedor. Los únicos build args son públicos.
