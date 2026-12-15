<div align="center">

<img src="./SERGI_sin_fondo.png" alt="Logo de SGRI" width="160">

# SGRI

**Sistema de Gestión de Requerimientos e Incidencias**

</div>

SGRI es un sistema de comunicación interna para que los empleados de una empresa registren requerimientos e incidencias, los asignen a un responsable, los comenten y sigan su estado hasta cerrarlos.

Lo desarrolla el grupo G03 de la materia Diseño de Sistemas de Información (2024), de Ingeniería en Sistemas de Información de la Universidad Tecnológica Nacional, Facultad Regional La Plata.

## Funcionalidades

- Registro e inicio de sesión. Cada usuario edita sus propios datos y su foto de perfil.
- Inicio con el resumen de las solicitudes y asignaciones propias y los urgentes pendientes. Cada tarjeta abre su listado ya filtrado.
- Alta de requerimientos con tipo, categoría, prioridad (Baja, Media, Alta o Urgente), destinatario opcional y hasta 5 adjuntos PDF, Word o Excel. El servidor asigna el código, la fecha y el estado inicial.
- Tres listados: "Mis asignaciones", "Mis solicitudes" y todas las solicitudes. Se paginan y filtran en el servidor por estado, tipo, categoría, emisor, destinatario y rango de fechas.
- Detalle de cada requerimiento con sus comentarios y adjuntos. El emisor y el destinatario pueden cambiar el estado (Abierto, Asignado o Cerrado), reasignarlo, comentar y adjuntar archivos.
- Cualquier usuario autenticado puede leer todos los requerimientos. Las reglas completas de permisos están en [docs/SEGURIDAD.md](docs/SEGURIDAD.md).

## Capturas

<div align="center">

<img src="docs/capturas/home.png" alt="Inicio con el resumen de solicitudes, asignaciones y urgentes" width="800">

</div>

<details>
<summary>Inicio de sesión</summary>
<br>

<img src="docs/capturas/login.png" alt="Pantalla de inicio de sesión" width="800">

</details>

<details>
<summary>Listado con filtros</summary>
<br>

<img src="docs/capturas/listado.png" alt="Listado de requerimientos con sus filtros" width="800">

</details>

<details>
<summary>Detalle de un requerimiento</summary>
<br>

<img src="docs/capturas/detalle.png" alt="Detalle de un requerimiento" width="800">

</details>

<details>
<summary>Alta de un requerimiento</summary>
<br>

<img src="docs/capturas/alta.png" alt="Formulario de alta de un requerimiento" width="800">

</details>

## Tecnologías

| Capa | Tecnologías |
| --- | --- |
| API | Java 21, Spring Boot 3.3 (Web, Security, Data JPA, Validation y Actuator), JWT, Bucket4j, Swagger (springdoc-openapi) y Maven Wrapper |
| Base de datos | MySQL 8 |
| Front | React 18 con TypeScript, Vite 7, React Router 7, Axios, Bootstrap 5, SweetAlert2 y React Toastify |
| Entrega | Docker (Temurin 21 y nginx sin root) y GitHub Actions |

## Estructura del repositorio

```text
springboot-api-sgri/   API REST: controller, service, repository, model, dto, mapper, security, jwt, config y exception
react-app-ec/ec/       Front: pages, components, hooks, types y utils, más el Dockerfile con nginx
scripts/db/            Datos iniciales: tipos de requerimiento y categorías
scripts/release/       Cálculo de la versión y de las notas de cada release
docs/                  CI, CD, configuración de GitHub, Docker y seguridad
.github/               Workflows de CI y CD
```

## Desarrollo local

Requisitos: JDK 21, Node 24, Git y una base MySQL 8 vacía. Docker es opcional.

### Base de datos

Con Docker, una base de desarrollo que solo escucha en la máquina local:

```powershell
$env:MYSQL_PASSWORD = "<contraseña para el usuario sgri>"
docker run -d --name sgri-mysql-dev -e MYSQL_RANDOM_ROOT_PASSWORD=yes -e MYSQL_DATABASE=sgri -e MYSQL_USER=sgri -e MYSQL_PASSWORD -p 127.0.0.1:3306:3306 -v sgri-mysql-dev:/var/lib/mysql mysql:8.4
```

Hibernate crea las tablas al arrancar la API. Los tipos de requerimiento y sus categorías se cargan después, con un script ([Datos iniciales](#datos-iniciales)), porque la API no permite darlos de alta a ningún usuario.

### API

La configuración versionada (`application.properties`) no tiene valores sensibles: la base y el secreto de los tokens entran por variables de entorno o por el perfil `local`. Para usar el perfil, crear `springboot-api-sgri/src/main/resources/application-local.properties`, que Git ignora:

```properties
spring.datasource.url=jdbc:mysql://localhost:3306/sgri
spring.datasource.username=sgri
spring.datasource.password=<contraseña del usuario sgri>
app.jwt.secret=<al menos 32 caracteres aleatorios>
SWAGGER_HABILITADO=true
```

Para generar el secreto: `node -e "console.log(require('crypto').randomBytes(48).toString('base64'))"`. Después, desde `springboot-api-sgri`:

```powershell
$env:SPRING_PROFILES_ACTIVE = "local"
.\mvnw.cmd spring-boot:run
```

En Linux o macOS: `SPRING_PROFILES_ACTIVE=local ./mvnw spring-boot:run`. La API queda en `http://localhost:8080` y `http://localhost:8080/actuator/health` responde `{"status":"UP"}`. Las demás variables (CORS, límites, rutas de archivos, rate limiting) tienen valores por defecto y están en [docs/DOCKER.md](docs/DOCKER.md).

Con `SWAGGER_HABILITADO=true`, la documentación de la API está en `http://localhost:8080/swagger-ui.html`. Para probar los endpoints con candado, iniciar sesión en `POST /api/usuario-empresa/credenciales`, copiar el token del campo `data` y pegarlo en **Authorize**. Por defecto está deshabilitada.

### Datos iniciales

Sin tipos y categorías no se pueden crear requerimientos. [scripts/db/datos-iniciales.sql](scripts/db/datos-iniciales.sql) carga cuatro tipos (hardware, software, redes y accesos) con tres categorías cada uno. Ejecutarlo desde la raíz del repositorio, una vez que la API arrancó y creó las tablas. Se puede repetir: no duplica ni modifica lo que ya existe.

Con la base en Docker:

```powershell
docker cp scripts/db/datos-iniciales.sql sgri-mysql-dev:/tmp/datos-iniciales.sql
docker exec sgri-mysql-dev sh -c 'MYSQL_PWD=$MYSQL_PASSWORD mysql -u$MYSQL_USER --default-character-set=utf8mb4 $MYSQL_DATABASE < /tmp/datos-iniciales.sql'
```

Con MySQL instalado en la máquina:

```powershell
mysql -u sgri -p --default-character-set=utf8mb4 sgri -e "source scripts/db/datos-iniciales.sql"
```

### Front

Desde `react-app-ec/ec`:

```powershell
Copy-Item .env.example .env
npm ci
npm run dev
```

El front queda en `http://localhost:5173`. `.env` define `VITE_API_URL`, la URL de la API terminada en `/api`. Ese valor es público, porque queda en el JavaScript que descarga el navegador: nunca poner secretos en variables `VITE_`.

### Con Docker

[docs/DOCKER.md](docs/DOCKER.md) explica cómo construir las imágenes `sgri-api` y `sgri-web` y levantar la base, la API y el front con un solo bloque de comandos. En ese caso, el front queda en `http://localhost:4173`.

## Tests y verificaciones

| Qué | Comando | Desde |
| --- | --- | --- |
| Tests unitarios de la API, sin base de datos | `.\mvnw.cmd test` | `springboot-api-sgri` |
| Tests unitarios y empaquetado del jar | `.\mvnw.cmd verify` | `springboot-api-sgri` |
| Tests de integración, con una base MySQL descartable | `.\mvnw.cmd -Pintegracion test` | `springboot-api-sgri` |
| Lint y build del front | `npm run lint` y `npm run build` | `react-app-ec/ec` |
| Tests del cálculo de versión | `node --test scripts/release/version.test.mjs` | raíz del repositorio |

Los tests de integración necesitan las variables `DB_URL`, `DB_USER`, `DB_PASSWORD` y `JWT_SECRET`. Nunca correrlos contra la base de desarrollo: [docs/CI.md](docs/CI.md) explica cómo lo hace el CI.

## Flujo de trabajo

1. Crear una rama `feature/<tema>` desde `main`.
2. Escribir los commits con [Conventional Commits](https://www.conventionalcommits.org/es/v1.0.0/): `<tipo>(<alcance>)!: <descripción>`, por ejemplo `feat(api): pagina los requerimientos en el servidor`. Los tipos aceptados son `feat`, `fix`, `perf`, `refactor`, `build`, `revert`, `docs`, `ci`, `test`, `chore` y `style`.
3. Abrir un pull request hacia `main`, con un título que siga la misma convención. El CI ejecuta los tests, el lint, los builds, la validación de commits y la construcción de las imágenes. Solo se integra con el check `ci-requerido` en verde.
4. Al integrar, el CD calcula la versión a partir de los commits y crea la release y el tag `X.Y.Z` en GitHub. Un `feat` sube la versión menor, un `fix` sube la de parche y un cambio incompatible (`!`) sube la mayor.

No se hacen pushes directos a `main`.

## Documentación

| Documento | Contenido |
| --- | --- |
| [docs/CI.md](docs/CI.md) | Integración continua: jobs, convención de commits, servicios de test y diagnóstico |
| [docs/CD.md](docs/CD.md) | Entrega continua: cálculo de versiones, releases, despliegue de una versión y rollback |
| [docs/CD-CONFIGURATION.md](docs/CD-CONFIGURATION.md) | Configuración de GitHub: rulesets, Actions, método de merge y releases inmutables |
| [docs/DOCKER.md](docs/DOCKER.md) | Imágenes, variables de entorno de la API, volúmenes y healthchecks |
| [docs/SEGURIDAD.md](docs/SEGURIDAD.md) | Autenticación, permisos, archivos, rate limiting, CORS, formato de errores y manejo de secretos |

## Integrantes

| Integrante | Aportes |
| --- | --- |
| Silvia Romero | Adjuntos en requerimientos y comentarios, foto de perfil, formulario de alta de requerimientos y consultas por emisor y destinatario |
| Sofía Goszko | Base de la API, home, registro e inicio de sesión, gestión de usuarios, requerimientos y comentarios, paginación y filtros en el servidor, seguridad, tests, Docker, CI/CD y documentación |
| Aldo Fleitas | Base del front: estructura del proyecto, navegación y primera versión de las pantallas de acceso, listados y alta de requerimientos |
| Sebastian Merlino | Edición de requerimientos, paginación inicial de "Mis asignaciones" y "Mis solicitudes" y ajustes en la edición de usuario |

## Profesores

1. Leopoldo Nahuel
2. Javier Marchesini
