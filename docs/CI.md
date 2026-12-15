# Integración continua

## Objetivo y flujo Git

La integración continua valida cada cambio antes de que llegue a `main` y vuelve a validarlo después de integrarlo. Ningún cambio se integra sin tests, lint, build y construcción de imágenes en verde.

El flujo es `feature/* → PR → main`. Crear cada rama de trabajo desde `main`; `main` representa la versión estable. No se hacen pushes directos a `main`: todo entra por pull request y con el check `ci-requerido` aprobado.

## Workflow y controles

El workflow está en `.github/workflows/ci.yml`. Se ejecuta en cada pull request hacia `main`, en cada push a `main` y a mano con `workflow_dispatch`. Si llega un commit nuevo a un PR, se cancela la ejecución anterior del mismo PR; las ejecuciones de `main` nunca se cancelan.

| Job | Responsabilidad | Límite |
| --- | --- | --- |
| `backend` | Temurin 21 con caché de Maven; `sh ./mvnw -B -ntp verify`: tests unitarios y empaquetado del jar | 15 min |
| `backend-integracion` | Servicio `mysql:8.4` descartable y `JWT_SECRET` aleatorio; `sh ./mvnw -B -ntp -Pintegracion test` y verificación de que se ejecutó al menos un test | 15 min |
| `frontend` | Node 24 con caché de npm; `npm ci`, `npm run lint`, `npm run build` y `npm audit --audit-level=high` | 10 min |
| `scripts` | Node 24; `node --test scripts/release/version.test.mjs`: tests del cálculo de versión y de las notas de release | 5 min |
| `convenciones` | Solo en pull requests: `node scripts/release/version.mjs --validar` sobre los commits del PR y su título | 5 min |
| `docker (api)` y `docker (web)` | `docker build` de las imágenes finales, sin publicarlas | 20 min |
| `ci-requerido` | Gate: corre siempre y falla si algún job falló, se canceló o se omitió; la única omisión aceptada es `convenciones` fuera de un pull request | 5 min |

`ci-requerido` es el único check que hay que marcar como obligatorio en GitHub: depende de todos los demás, así que agregar o renombrar un job no obliga a cambiar la configuración de la rama, solo la lista `needs` del gate.

Los jobs corren en `ubuntu-24.04`. Solo se usan acciones oficiales (`actions/checkout`, `actions/setup-java` y `actions/setup-node`), fijadas por SHA con la versión como comentario. Cada SHA se verificó contra el tag publicado y la última release estable de la acción. Para actualizar una acción, tomar el SHA del tag de su nueva release y reemplazar el SHA y el comentario en `ci.yml` y `release.yml`.

## Convención de commits

Los commits siguen [Conventional Commits](https://www.conventionalcommits.org/es/v1.0.0/), porque el CD calcula la versión a partir de ellos (ver `docs/CD.md`). El encabezado tiene la forma `<tipo>(<alcance>)!: <descripción>`, con el alcance y el `!` opcionales. Los tipos aceptados son `feat`, `fix`, `perf`, `refactor`, `build`, `revert`, `docs`, `ci`, `test`, `chore` y `style`, siempre en minúsculas. Un cambio incompatible se marca con `!` antes de los dos puntos o con un pie `BREAKING CHANGE: <detalle>`.

El job `convenciones` valida cada commit del rango `origin/main..<último commit del PR>`, sin contar los merges, y también el título del PR, que es el mensaje del commit si el PR se integra con squash. Si falla, corregir el mensaje del commit en la rama (por ejemplo con `git rebase -i origin/main` y `reword`) o el título del PR, y volver a publicar la rama. Los commits que ya están en `main` y no siguen la convención no se validan.

## Datos y servicios

Las suites tienen dos ciclos de vida independientes:

1. Los tests unitarios (`backend`) no usan base de datos ni red: usan Mockito y directorios temporales. Excluyen el grupo `integracion` por configuración de surefire en `springboot-api-sgri/pom.xml`.
2. Los tests de integración (`backend-integracion`) levantan el contexto completo de Spring contra un contenedor `mysql:8.4` creado para el job y destruido al terminar. El perfil Maven `integracion` selecciona solo ese grupo. La base es `sgri_test`, la contraseña de root es aleatoria y el usuario `sgri` tiene una contraseña fija que solo existe dentro del runner. El `JWT_SECRET` se genera con `openssl rand` en cada ejecución y se enmascara en el log. Los archivos subidos van a `runner.temp`.

Surefire termina en verde aunque no ejecute ningún test, por eso el job de integración cuenta los tests de los reportes y falla si el total es cero. Nunca conectar estas suites a la base de desarrollo ni a la de producción.

Para correr la integración en local se necesita un MySQL descartable y las mismas variables que define el job (`DB_URL`, `DB_USER`, `DB_PASSWORD`, `JWT_SECRET` y las tres `RUTA_*`). Los tests unitarios no necesitan nada: `mvnw.cmd test` en Windows o `sh ./mvnw test` en Linux.

## Permisos y diagnóstico

El workflow tiene `permissions: contents: read`, hace checkout con `persist-credentials: false` y no usa secretos del repositorio. Un workflow que necesite escribir (releases, tags) declara ese permiso solo en el job que lo usa, nunca a nivel de workflow; así lo hace `release.yml`, descrito en `docs/CD.md`. El título del PR y las referencias de Git llegan a los scripts por variables de entorno, nunca interpolados en el comando.

Ante una falla, abrir el job rojo y leer el primer error, no el último. Cada job se reproduce en local con los mismos comandos de la tabla, desde `springboot-api-sgri` o `react-app-ec/ec`. Si `ci-requerido` falla con todos los demás en verde, alguno quedó `skipped` o `cancelled`: el gate lista el resultado de cada job. No subir los límites de tiempo, no saltear tests (`-DskipTests`) y no bajar el nivel de `npm audit` para que el pipeline pase: corregir la causa.

El wrapper de Maven se invoca como `sh ./mvnw`, porque el script calcula la carpeta del proyecto a partir de su propia ruta y con `sh mvnw` busca `mvnw/.mvn`. `.gitattributes` fija `mvnw` con fin de línea LF: con CRLF el script no corre en Linux ni dentro de Docker.

## Protección de la rama main

La configuración se hace en GitHub, en *Settings > Rules > Rulesets*, con un ruleset para `main` que:

- exija pull request antes de integrar;
- exija el check `ci-requerido` y que la rama esté actualizada con `main`;
- bloquee force push y borrado de la rama;
- no permita bypass, ni siquiera a administradores.

El check `ci-requerido` aparece en el buscador del ruleset recién después de la primera ejecución del workflow, así que primero se publica la rama con el workflow, se abre el PR y después se configura la regla. Los valores exactos de cada opción, junto con el ruleset de tags y la configuración de Actions, están en `docs/CD-CONFIGURATION.md`.

## Dependencias

Las dependencias no se actualizan automáticamente. Las alertas de Dependabot siguen activas en el repositorio (*Security > Dependabot alerts*): avisan cuando una dependencia de Maven o npm tiene una vulnerabilidad conocida, sin abrir pull requests. Además, el job `frontend` falla si `npm audit` encuentra vulnerabilidades altas o críticas.

Las actualizaciones de dependencias, acciones e imágenes base se hacen a mano en una rama `feature/*`, con commits `build(deps): ...` o `ci(deps): ...`, y pasan por el mismo CI que cualquier otro cambio. Una actualización de versión mayor (Spring Boot, React, Vite, Java o Node) es una migración y se planifica aparte.

## Evidencia local del 8 de diciembre de 2026

Comandos del CI: `backend` ejecutó 127 tests unitarios sin fallas y empaquetó el jar, en Windows con `mvnw.cmd` y en Linux dentro de `eclipse-temurin:21-jdk` con `sh ./mvnw -B -ntp verify`; el test de integración quedó excluido en los dos casos. `backend-integracion` ejecutó 1 test contra un `mysql:8.4` descartable con la misma configuración del servicio del workflow, y la verificación del conteo pasó con reportes y falló sin ellos. `frontend` pasó `npm ci`, lint (0 errores), build y `npm audit --audit-level=high` (0 vulnerabilidades). Las imágenes `api` y `web` se construyeron con el mismo comando del job `docker`.

`scripts` ejecutó 27 tests sin fallas en Windows (Node 24.21, Git 2.44) y en Linux dentro de `node:24-alpine` (Node 24.23, Git 2.56); incluyen un repositorio Git temporal con tags, ramas y merges. `convenciones` aprobó los 14 commits del rango `origin/main..HEAD` de la rama `feature/revision-seguridad` con un título de PR válido, y falló con un título fuera de la convención y con un rango que incluye commits antiguos sin formato.

Workflow: los YAML de `ci.yml` y `release.yml` se parsearon con PyYAML; todos los checkouts usan `persist-credentials: false`, todas las acciones están fijadas por SHA (`actions/checkout` v7.0.1, `actions/setup-java` v6.3.0 y `actions/setup-node` v7.2.0), ningún `run` interpola expresiones y el gate depende de todos los demás jobs. La expresión del gate se probó con `jq` 1.7.1 en 9 casos: aprueba con todos los resultados en `success` y con `convenciones` omitido en un push o una ejecución manual; falla con cualquier `failure`, `cancelled` u otro job omitido, y con `convenciones` omitido o fallido en un pull request.

Hallazgos corregidos durante la validación: `excludedGroups` estaba fijo en la configuración de surefire, así que `-Dgroups=integracion -DexcludedGroups=` ejecutaba 0 tests y terminaba en verde; se reemplazó por el perfil `integracion` y por la verificación del conteo. `sh mvnw` fallaba dentro de Docker por la ruta del wrapper; se usa `sh ./mvnw`.

Pendiente: la primera ejecución real en GitHub y la configuración del ruleset de `main` ocurren cuando se publique la rama. Esta evidencia no reemplaza esa ejecución.
