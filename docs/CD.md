# Entrega continua

La entrega continua convierte cada push a `main` que pasa el CI en una versión numerada. Calcula la versión a partir de los commits, construye las imágenes de esa versión y, como último paso, crea la GitHub Release con el tag `X.Y.Z` sobre el commit validado.

Las imágenes no se publican en ningún registro. El artefacto de cada entrega es el tag: cualquier imagen de una versión se reconstruye desde él siguiendo `docs/DOCKER.md`.

## Flujo implementado

El workflow está en `.github/workflows/release.yml`:

1. Un pull request se integra en `main` con el check `ci-requerido` en verde (ver `docs/CI.md`).
2. El push a `main` vuelve a ejecutar el workflow `CI`.
3. Cuando el CI termina, el evento `workflow_run` dispara `Release`. Sigue solo si el CI terminó en `success`, lo disparó un `push` y el commit pertenece a este repositorio. Un CI que falla, uno de un pull request y uno ejecutado a mano no disparan una release.
4. `version`:
   - hace checkout del SHA que validó el CI, con todo el historial y los tags;
   - consulta a la API de GitHub que ese SHA siga siendo el último de `main`;
   - calcula la versión con `scripts/release/version.mjs`.

   Si mientras corría el CI llegó otro commit a `main`, no publica nada: la ejecución del commit más nuevo incluye estos cambios.
5. `imagen (api)` e `imagen (web)`: `docker build` de `sgri-api:X.Y.Z` y `sgri-web:X.Y.Z` con las etiquetas OCI `org.opencontainers.image.version`, `org.opencontainers.image.revision` y `org.opencontainers.image.source`.
6. `release`, el último paso:
   - regenera las notas y verifica que la versión sea la misma que calculó `version`;
   - verifica que el tag `X.Y.Z` no exista;
   - crea la GitHub Release `X.Y.Z` y su tag sobre el SHA validado con `gh release create`;
   - comprueba que el tag creado apunte a ese SHA.

Las ejecuciones comparten el grupo de concurrencia `release` y no se cancelan entre sí: corren de a una. Si quedan varias en espera, GitHub conserva solo la más reciente y cancela las demás, lo que es seguro porque la más reciente incluye los cambios de las anteriores.

## Convención de versiones

La versión sale de los commits sin merge que hay entre el último tag `X.Y.Z` alcanzable desde el commit (`git tag --merged`) y el commit validado. Los commits siguen Conventional Commits, como se describe en `docs/CI.md`. Si hay commits de distintos tipos, se aplica la regla más alta de la tabla:

| Commits desde el último tag | Resultado | Ejemplo desde `1.4.2` |
| --- | --- | --- |
| No hay ningún tag `X.Y.Z` | `1.0.0` | No aplica |
| Al menos un cambio incompatible: `!` antes de los dos puntos o pie `BREAKING CHANGE:` | Sube major | `2.0.0` |
| Al menos un `feat` | Sube minor | `1.5.0` |
| Al menos un `fix`, `perf`, `refactor`, `build`, `revert` o un commit que no sigue la convención | Sube patch | `1.4.3` |
| Solo `docs`, `ci`, `test`, `chore` o `style` | No hay release | No aplica |

Los tags no llevan prefijo `v` ni sufijos. El cálculo ignora cualquier otro tag, como `v1.0.0` o `1.0.0-rc.1`.

Un commit que no sigue la convención sube patch por precaución. En la práctica no llega a `main`, porque el job `convenciones` lo rechaza en el pull request. Si los pull requests se integran con squash, el mensaje del commit en `main` es el título del PR: un cambio incompatible tiene que llevar el `!` en ese título (ver `docs/CD-CONFIGURATION.md`).

La versión existe en el tag, en la release y en las etiquetas de las imágenes. El `pom.xml` y el `package.json` no se modifican: el CD no crea commits.

## Commits que no generan release

Cuando desde el último tag solo hay commits `docs`, `ci`, `test`, `chore` o `style`, el job `version` termina con `publicar=false` y los jobs de imágenes y de release quedan omitidos (`skipped`). Es el resultado esperado, no una falla. Esos commits aparecen en las notas de la próxima release, en la sección "Otros cambios".

## Notas de la release

El mismo script genera las notas, con estas secciones en orden: "Cambios incompatibles", "Nuevas funcionalidades", "Correcciones" y "Otros cambios". Cada commit aparece una sola vez, en la primera sección que le corresponde, con la forma `- **alcance:** descripción (sha corto)`. Las palabras que empiezan con `@` (por ejemplo, `@Valid`) se escriben como código para que GitHub no las tome como menciones. Los commits que no siguen la convención no se listan: se informa la cantidad al final.

Para revisar en local la versión y las notas que generaría el CD, desde la raíz del repositorio:

```powershell
git fetch --tags
node scripts/release/version.mjs --notas "$env:TEMP\notas-sgri.md"
Get-Content "$env:TEMP\notas-sgri.md"
```

El resultado corresponde al commit que tenga checkout el clon local, así que tiene que estar actualizado con `main` y con los tags del remoto.

## Contratos y seguridad

- Solo se taguea el SHA que pasó el CI y que sigue siendo el último de `main`.
- `permissions: {}` a nivel de workflow. `version` y los jobs de imágenes tienen `contents: read`; solo `release` tiene `contents: write`.
- No hay secretos propios: el único token es el `GITHUB_TOKEN` que Actions genera en cada ejecución.
- Todos los checkouts usan `persist-credentials: false`. Los datos del evento llegan a los comandos por variables de entorno, nunca interpolados.
- Nunca se mueve, reescribe ni borra un tag. Si `X.Y.Z` ya existe, el job `release` falla y hay que revisar quién lo creó antes de volver a ejecutarlo.
- `workflow_run` usa siempre el `release.yml` de `main`: un pull request no puede cambiar el comportamiento del CD antes de integrarse.
- GitHub no dispara otros workflows con un tag creado con el `GITHUB_TOKEN`. Ningún workflow de este repositorio depende de tags.
- La imagen `sgri-web` del CD se construye con `VITE_API_URL=http://localhost:8080/api` porque no se despliega. Para desplegar el front, reconstruirla con la URL real de la API.

## Desplegar una versión

Desde un clon del repositorio:

```powershell
git fetch --tags
git checkout 1.2.0
docker build -t sgri-api:1.2.0 springboot-api-sgri
docker build --build-arg VITE_API_URL=https://api.ejemplo/api -t sgri-web:1.2.0 react-app-ec/ec
git switch main
```

Después, ejecutar los contenedores con las variables y volúmenes de `docs/DOCKER.md`, usando las imágenes `:1.2.0`. Antes de desplegar, hacer un backup de la base y del volumen de archivos del mismo momento.

## Rollback

Volver atrás es desplegar el tag anterior con los mismos pasos. El tag de la versión con problemas no se borra ni se mueve: la corrección sale como una versión nueva (`fix:` o `revert:`, que suben patch).

El rollback no revierte la base de datos. Con `JPA_DDL_AUTO=update`, Hibernate agrega tablas y columnas pero nunca las borra, así que una versión anterior suele funcionar sobre un esquema más nuevo. No hay garantía si una versión cambió un tipo de columna o una restricción, y los datos escritos por la versión nueva se conservan. Si hace falta volver también la base, restaurar el backup previo al despliegue (base y archivos juntos) y asumir la pérdida de lo escrito después.

## Activación y evidencia pendientes

`workflow_run` solo dispara workflows que están en la rama por defecto, así que el CD se activa cuando `release.yml` llega a `main`. Como el repositorio no tiene tags, la primera ejecución exitosa crea `1.0.0` con todo el historial. Para que `1.0.0` sea la versión ya corregida, integrar en un mismo pull request todos los cambios de la revisión de seguridad junto con este workflow. Antes de integrarlo, aplicar la configuración de `docs/CD-CONFIGURATION.md`.

Evidencia local del 8 de diciembre de 2026:

- `node --test scripts/release/version.test.mjs`: 27 tests sin fallas en Windows y en Linux (`node:24-alpine`). Cubren la primera versión, `feat`, `fix`, `!`, `BREAKING CHANGE`, solo `docs`, tags inválidos, commits fuera de la convención, las notas y la línea de comandos sobre un repositorio Git temporal con tags y merges.
- Sobre el historial real, sin tags, el script devolvió `version=1.0.0`, `publicar=true` y `anterior` vacío. Analizó 80 commits sin merge, 19 de ellos con formato convencional, y resumió los otros 61 en las notas.
- Las consultas de la API que usa el workflow (`git/ref/heads/main` y `git/matching-refs/tags/1.0.0`) se probaron en modo lectura contra el repositorio: la primera devolvió el SHA de `origin/main` y la segunda, una lista vacía.
- `release.yml` se parseó con PyYAML y se verificó que tenga acciones fijadas por SHA, checkouts sin credenciales persistidas, ninguna expresión dentro de un `run` y los permisos de cada job.

Pendiente, fuera del alcance local: la primera ejecución real del workflow, la creación de `1.0.0` y la configuración de GitHub. Esta evidencia no reemplaza esa ejecución.
