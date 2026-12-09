# Configuración de GitHub para el CI y el CD

Este documento lista lo que hay que configurar a mano en GitHub para que los controles de `docs/CI.md` y `docs/CD.md` se apliquen de verdad. Los workflows funcionan sin esta configuración, pero entonces nada impide integrar un pull request con el CI en rojo ni mover un tag.

No hace falta crear secretos, variables ni environments. El único token es el `GITHUB_TOKEN` que Actions genera en cada ejecución, con los permisos que declara cada job. Tampoco se configura ningún registro de imágenes, porque el CD no publica imágenes.

## Orden

1. Publicar la rama con los workflows y abrir el pull request hacia `main`, para que el CI se ejecute una vez y el check `ci-requerido` exista.
2. Configurar Actions, el método de integración y las releases inmutables.
3. Crear el ruleset de `main` y el de tags.
4. Integrar el pull request. El primer push a `main` con `release.yml` crea `1.0.0`.

## Actions

Ubicación: Settings > Actions > General.

| Nombre | Valor |
| --- | --- |
| Actions permissions | Allow \<dueño\>, and select non-\<dueño\>, actions and reusable workflows |
| Allow actions created by GitHub | Activado |
| Allow actions by Marketplace verified creators | Desactivado |
| Allow or block specified actions and reusable workflows | Vacío |
| Require actions to be pinned to a full-length commit SHA | Activado |
| Workflow permissions | Read repository contents and packages permissions |
| Allow GitHub Actions to create and approve pull requests | Desactivado |

Los workflows solo usan `actions/checkout`, `actions/setup-java` y `actions/setup-node`, fijadas por SHA. Con permisos de solo lectura por defecto, un job tiene escritura únicamente si la declara en `permissions:`; en este repositorio, solo el job `release`.

## Método de integración de pull requests

Ubicación: Settings > General > Pull Requests.

| Nombre | Valor |
| --- | --- |
| Allow merge commits | Activado |
| Allow squash merging | Desactivado |
| Allow rebase merging | Desactivado |
| Always suggest updating pull request branches | Activado |
| Automatically delete head branches | Activado |

Con merge commits, cada commit del pull request llega a `main` tal como lo validó el job `convenciones` y aparece en las notas de la release. Con squash, la versión depende solo del título del PR: el CI también lo valida, pero un `!` o un `BREAKING CHANGE` que esté en un commit y no en el título se pierde. Si se habilita squash, el título del PR tiene que resumir el cambio de mayor nivel.

## Ruleset de main

Ubicación: Settings > Rules > Rulesets > New ruleset > New branch ruleset.

| Nombre | Configuración | Valor |
| --- | --- | --- |
| Ruleset Name | | `main` |
| Enforcement status | | Active |
| Bypass list | | Vacía |
| Target branches | Add target | Include default branch |
| Restrict deletions | | Activado |
| Require a pull request before merging | Required approvals | 1 |
| | Dismiss stale pull request approvals when new commits are pushed | Activado |
| | Require conversation resolution before merging | Activado |
| Require status checks to pass | Require branches to be up to date before merging | Activado |
| | Status checks that are required | `ci-requerido`, de GitHub Actions |
| Block force pushes | | Activado |

Con la bypass list vacía, la regla también se aplica a los administradores. `Required approvals` en 1 exige que otra persona del equipo revise el pull request; con 0 el pull request sigue siendo obligatorio, pero nadie más lo revisa. Si `ci-requerido` no aparece en el buscador, el workflow todavía no se ejecutó en el repositorio: volver al paso 1 del orden.

## Ruleset de tags

Ubicación: Settings > Rules > Rulesets > New ruleset > New tag ruleset.

| Nombre | Configuración | Valor |
| --- | --- | --- |
| Ruleset Name | | `versiones` |
| Enforcement status | | Active |
| Bypass list | | Vacía |
| Target tags | Add target | Include by pattern: `*.*.*` |
| Restrict creations | | Desactivado, ver la limitación |
| Restrict updates | | Activado |
| Restrict deletions | | Activado |
| Block force pushes | | Activado |

Con este ruleset nadie puede mover ni borrar un tag de versión, tampoco el CD. El patrón también alcanza tags como `v1.0.0`, que el cálculo de versión ignora.

Limitación: "Restrict creations" impide crear tags a todos los que no estén en la bypass list, y la documentación de GitHub no indica que el `GITHUB_TOKEN` de Actions pueda agregarse a esa lista. Por eso queda desactivado: una persona con permiso de escritura puede crear a mano un tag `X.Y.Z`. El CD no lo sobrescribe (el job `release` falla si el tag existe), pero el próximo cálculo de versión lo toma como la última versión. Si en *Add bypass* aparece la app GitHub Actions, activar "Restrict creations" y agregarla. Si no aparece, la alternativa completa es una GitHub App propia con `contents: write` en la bypass list, con su token generado en el job `release`. Esa opción requiere guardar la clave privada de la app como secreto y sumar una acción nueva, así que queda como propuesta.

## Releases inmutables

Ubicación: Settings > General > Releases.

| Nombre | Valor |
| --- | --- |
| Enable release immutability | Activado |

Una release inmutable no permite mover ni borrar su tag ni cambiar sus archivos adjuntos. Solo se aplica a las releases creadas después de activarla, así que hay que activarla antes de integrar el pull request que crea `1.0.0`.

## Secretos y variables

| Nombre | Valor o procedencia |
| --- | --- |
| `GITHUB_TOKEN` | Lo genera Actions en cada ejecución; `contents: write` solo en el job `release` |
| Secretos del repositorio | Ninguno |
| Variables del repositorio | Ninguna |
| Environments | Ninguno |

## Verificación

- En el pull request: los checks `backend`, `backend-integracion`, `frontend`, `scripts`, `convenciones`, `docker (api)`, `docker (web)` y `ci-requerido` en verde, y el botón de merge bloqueado mientras `ci-requerido` no lo esté.
- Después de integrar: en Actions, una ejecución de `CI` sobre `main` seguida de una de `Release` con los jobs `version`, `imagen (api)`, `imagen (web)` y `release` en verde.
- En Releases, la release `1.0.0` marcada como la última, con sus notas, y en Tags, el tag `1.0.0` sobre el commit integrado.
- Intentar borrar el tag `1.0.0` desde la interfaz o con `git push --delete origin 1.0.0` tiene que fallar.
