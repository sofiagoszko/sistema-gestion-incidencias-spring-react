import assert from "node:assert/strict";
import { execFileSync, spawnSync } from "node:child_process";
import { mkdtempSync, readFileSync, rmSync, writeFileSync } from "node:fs";
import { tmpdir } from "node:os";
import { join } from "node:path";
import { after, before, describe, test } from "node:test";
import { fileURLToPath } from "node:url";
import {
  analizarCommit,
  compararVersiones,
  esEncabezadoValido,
  escaparMenciones,
  generarNotas,
  nivelDeCambio,
  parsearLog,
  siguienteVersion,
  ultimaVersion,
} from "./version.mjs";

const SCRIPT = fileURLToPath(new URL("./version.mjs", import.meta.url));
const commits = (...mensajes) => mensajes.map((mensaje, i) => analizarCommit(mensaje, `${i}`.padStart(40, "a")));

describe("analizarCommit", () => {
  test("reconoce tipo, alcance y descripción", () => {
    const commit = analizarCommit("feat(api): pagina los requerimientos\n\nCuerpo.", "abc");
    assert.deepEqual(
      { tipo: commit.tipo, alcance: commit.alcance, descripcion: commit.descripcion, convencional: commit.convencional },
      { tipo: "feat", alcance: "api", descripcion: "pagina los requerimientos", convencional: true },
    );
    assert.equal(commit.incompatible, false);
  });

  test("acepta commits sin alcance", () => {
    const commit = analizarCommit("docs: documenta el CD");
    assert.equal(commit.convencional, true);
    assert.equal(commit.alcance, null);
  });

  test("marca como incompatible el signo ! del encabezado", () => {
    assert.equal(analizarCommit("fix(api)!: cambia el contrato").incompatible, true);
    assert.equal(analizarCommit("refactor!: cambia el contrato").incompatible, true);
  });

  test("marca como incompatible el pie BREAKING CHANGE o BREAKING-CHANGE", () => {
    assert.equal(analizarCommit("feat: algo\n\nBREAKING CHANGE: cambia el contrato").incompatible, true);
    assert.equal(analizarCommit("fix: algo\n\nBREAKING-CHANGE: cambia el contrato").incompatible, true);
    assert.equal(analizarCommit("fix: algo\n\nmenciona un breaking change: en minúsculas").incompatible, false);
  });

  test("rechaza encabezados fuera de la convención", () => {
    for (const mensaje of [
      "Fix React Router security vulnerability",
      "ix(deps): resuelve alertas",
      "feature: algo",
      "Feat: algo",
      "feat:algo",
      "feat: ",
      "feat(): algo",
      "feat(api) : algo",
      "fixup! feat: algo",
      'Revert "feat: algo"',
    ]) {
      assert.equal(analizarCommit(mensaje).convencional, false, mensaje);
    }
  });

  test("ignora finales de línea CRLF", () => {
    const commit = analizarCommit("fix: algo\r\n\r\nBREAKING CHANGE: cambia\r\n");
    assert.equal(commit.descripcion, "algo");
    assert.equal(commit.incompatible, true);
  });
});

describe("nivelDeCambio", () => {
  test("asigna el nivel según el tipo", () => {
    const niveles = Object.fromEntries(
      ["feat", "fix", "perf", "refactor", "build", "revert", "docs", "ci", "test", "chore", "style"].map((tipo) => [
        tipo,
        nivelDeCambio(analizarCommit(`${tipo}: algo`)),
      ]),
    );
    assert.deepEqual(niveles, {
      feat: "minor",
      fix: "patch",
      perf: "patch",
      refactor: "patch",
      build: "patch",
      revert: "patch",
      docs: "ninguno",
      ci: "ninguno",
      test: "ninguno",
      chore: "ninguno",
      style: "ninguno",
    });
  });

  test("un commit fuera de la convención publica un patch", () => {
    assert.equal(nivelDeCambio(analizarCommit("carga de datos")), "patch");
  });

  test("un cambio incompatible es major aunque el tipo no publique", () => {
    assert.equal(nivelDeCambio(analizarCommit("docs!: cambia el contrato documentado")), "major");
  });
});

describe("ultimaVersion", () => {
  test("ordena numéricamente y descarta tags que no son X.Y.Z", () => {
    assert.equal(ultimaVersion(["1.9.0", "1.10.0", "v2.0.0", "2.0", "2.0.0-rc.1", "01.0.0", "1.10.0 "]), "1.10.0");
  });

  test("devuelve null si no hay versiones", () => {
    assert.equal(ultimaVersion([]), null);
    assert.equal(ultimaVersion(["v1.0.0", "inicio"]), null);
  });

  test("compara las tres partes", () => {
    assert.ok(compararVersiones("2.0.0", "1.99.99") > 0);
    assert.ok(compararVersiones("1.2.3", "1.2.10") < 0);
    assert.equal(compararVersiones("1.2.3", "1.2.3"), 0);
  });
});

describe("siguienteVersion", () => {
  test("sin versiones previas publica 1.0.0", () => {
    assert.deepEqual(siguienteVersion(null, commits("docs: algo")), { version: "1.0.0", publicar: true, nivel: "inicial" });
  });

  test("feat sube minor y reinicia patch", () => {
    assert.equal(siguienteVersion("1.4.2", commits("fix: a", "feat: b")).version, "1.5.0");
  });

  test("fix sube patch", () => {
    assert.equal(siguienteVersion("1.4.2", commits("fix: a", "docs: b")).version, "1.4.3");
  });

  test("un cambio incompatible sube major y reinicia minor y patch", () => {
    assert.equal(siguienteVersion("1.4.2", commits("feat: a", "fix!: b")).version, "2.0.0");
    assert.equal(siguienteVersion("1.4.2", commits("feat: a\n\nBREAKING CHANGE: b")).version, "2.0.0");
  });

  test("solo docs, ci, test, chore o style no publica", () => {
    assert.deepEqual(siguienteVersion("1.4.2", commits("docs: a", "ci: b", "test: c", "chore: d", "style: e")), {
      version: "1.4.2",
      publicar: false,
      nivel: "ninguno",
    });
  });

  test("sin commits nuevos no publica", () => {
    assert.equal(siguienteVersion("1.4.2", []).publicar, false);
  });

  test("un commit fuera de la convención publica un patch", () => {
    assert.equal(siguienteVersion("1.4.2", commits("docs: a", "arreglo varias cosas")).version, "1.4.3");
  });
});

describe("generarNotas", () => {
  test("agrupa por sección y resume los commits fuera de la convención", () => {
    const notas = generarNotas(
      "2.0.0",
      "1.4.2",
      commits("fix(api)!: cambia el login", "feat(front): pagina", "fix: corrige fechas", "ci: agrega el CD", "carga de datos", "más datos"),
    );
    assert.equal(
      notas,
      [
        "Cambios desde 1.4.2.",
        "",
        "## Cambios incompatibles",
        "",
        `- **api:** cambia el login (aaaaaaa)`,
        "",
        "## Nuevas funcionalidades",
        "",
        "- **front:** pagina (aaaaaaa)",
        "",
        "## Correcciones",
        "",
        "- corrige fechas (aaaaaaa)",
        "",
        "## Otros cambios",
        "",
        "- **ci:** agrega el CD (aaaaaaa)",
        "",
        "Además incluye 2 commits que no siguen Conventional Commits.",
        "",
      ].join("\n"),
    );
  });

  test("la primera versión lo indica y omite las secciones vacías", () => {
    const notas = generarNotas("1.0.0", null, commits("refactor(api): unifica mappers", "carga de datos"));
    assert.equal(
      notas,
      "Primera versión: 1.0.0.\n\n## Otros cambios\n\n- **refactor(api):** unifica mappers (aaaaaaa)\n\nAdemás incluye 1 commit que no sigue Conventional Commits.\n",
    );
  });

  test("encierra las menciones en código para no notificar a nadie", () => {
    assert.equal(escaparMenciones("agrega @Valid y avisa a @equipo-sgri"), "agrega `@Valid` y avisa a `@equipo-sgri`");
    assert.equal(escaparMenciones("escribe a soporte@example.com y `@Valid`"), "escribe a soporte@example.com y `@Valid`");
  });
});

describe("parsearLog y esEncabezadoValido", () => {
  test("separa commits y mensajes de varias líneas", () => {
    const salida = `${"a".repeat(40)}\x1ffeat: uno\n\ncuerpo\n\x1e\n${"b".repeat(40)}\x1fsin convención\n\x1e\n`;
    const resultado = parsearLog(salida);
    assert.deepEqual(
      resultado.map(({ sha, tipo, convencional }) => ({ sha, tipo, convencional })),
      [
        { sha: "a".repeat(40), tipo: "feat", convencional: true },
        { sha: "b".repeat(40), tipo: null, convencional: false },
      ],
    );
    assert.deepEqual(parsearLog(""), []);
  });

  test("valida títulos de PR", () => {
    assert.equal(esEncabezadoValido("feat(api): pagina requerimientos (#12)"), true);
    assert.equal(esEncabezadoValido("Feature/paginacion"), false);
  });
});

describe("línea de comandos sobre un repositorio real", () => {
  let repo;
  let entorno;

  const git = (...argumentos) => execFileSync("git", argumentos, { cwd: repo, env: entorno, encoding: "utf8" });
  const commit = (mensaje) => git("commit", "--allow-empty", "-q", "-m", mensaje);
  const ejecutar = (...argumentos) => {
    const salidaGithub = join(repo, "..", "github-output");
    writeFileSync(salidaGithub, "");
    const resultado = spawnSync(process.execPath, [SCRIPT, ...argumentos], {
      cwd: repo,
      env: { ...entorno, GITHUB_OUTPUT: salidaGithub },
      encoding: "utf8",
    });
    const salidas = Object.fromEntries(
      readFileSync(salidaGithub, "utf8")
        .split("\n")
        .filter(Boolean)
        .map((linea) => linea.split("=")),
    );
    return { ...resultado, salidas };
  };

  before(() => {
    const base = mkdtempSync(join(tmpdir(), "sgri-version-"));
    repo = join(base, "repo");
    const configuracionVacia = join(base, "gitconfig");
    writeFileSync(configuracionVacia, "");
    const { TITULO_PR, GITHUB_OUTPUT, ...resto } = process.env;
    entorno = {
      ...resto,
      GIT_CONFIG_NOSYSTEM: "1",
      GIT_CONFIG_GLOBAL: configuracionVacia,
      GIT_MERGE_AUTOEDIT: "no",
      GIT_AUTHOR_NAME: "test",
      GIT_AUTHOR_EMAIL: "test@example.invalid",
      GIT_COMMITTER_NAME: "test",
      GIT_COMMITTER_EMAIL: "test@example.invalid",
    };
    execFileSync("git", ["init", "-q", "-b", "main", repo], { env: entorno });
  });

  after(() => rmSync(join(repo, ".."), { recursive: true, force: true }));

  test("calcula versiones a partir de tags y commits", () => {
    commit("carga inicial");
    commit("feat: primera funcionalidad");
    let resultado = ejecutar("--notas", join(repo, "..", "notas.md"));
    assert.equal(resultado.status, 0, resultado.stderr);
    assert.deepEqual(resultado.salidas, { version: "1.0.0", publicar: "true", anterior: "" });
    assert.match(readFileSync(join(repo, "..", "notas.md"), "utf8"), /^Primera versión: 1\.0\.0\./);

    git("tag", "1.0.0");
    git("tag", "v9.0.0");
    commit("docs: actualiza el README");
    resultado = ejecutar();
    assert.deepEqual(resultado.salidas, { version: "1.0.0", publicar: "false", anterior: "1.0.0" });

    git("checkout", "-q", "-b", "feature/x");
    commit("fix(api): corrige algo");
    git("checkout", "-q", "main");
    git("merge", "-q", "--no-ff", "-m", "Merge pull request #1 from feature/x", "feature/x");
    resultado = ejecutar();
    assert.deepEqual(resultado.salidas, { version: "1.0.1", publicar: "true", anterior: "1.0.0" });
  });

  test("--validar rechaza commits y títulos fuera de la convención", () => {
    const base = git("rev-parse", "HEAD").trim();
    commit("feat(front): algo válido");
    let resultado = ejecutar("--validar", `${base}..HEAD`);
    assert.equal(resultado.status, 0, resultado.stderr);

    commit("arreglo cosas");
    resultado = ejecutar("--validar", `${base}..HEAD`);
    assert.equal(resultado.status, 1);
    assert.match(resultado.stderr, /no sigue Conventional Commits: "arreglo cosas"/);

    const soloValido = git("rev-parse", "HEAD~1").trim();
    resultado = spawnSync(process.execPath, [SCRIPT, "--validar", `${base}..${soloValido}`], {
      cwd: repo,
      env: { ...entorno, TITULO_PR: "Feature/x" },
      encoding: "utf8",
    });
    assert.equal(resultado.status, 1);
    assert.match(resultado.stderr, /título del PR/);
  });

  test("rechaza opciones desconocidas", () => {
    const resultado = ejecutar("--publicar");
    assert.notEqual(resultado.status, 0);
  });
});
