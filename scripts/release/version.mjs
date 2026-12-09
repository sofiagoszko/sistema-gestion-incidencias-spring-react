import { execFileSync } from "node:child_process";
import { appendFileSync, writeFileSync } from "node:fs";
import { pathToFileURL } from "node:url";
import { parseArgs } from "node:util";

export const VERSION_INICIAL = "1.0.0";
export const TIPOS = ["feat", "fix", "perf", "refactor", "build", "revert", "docs", "ci", "test", "chore", "style"];

const TIPOS_SIN_RELEASE = new Set(["docs", "ci", "test", "chore", "style"]);
const NIVELES = ["ninguno", "patch", "minor", "major"];
const PATRON_VERSION = /^(0|[1-9]\d*)\.(0|[1-9]\d*)\.(0|[1-9]\d*)$/;
const PATRON_ENCABEZADO = new RegExp(`^(${TIPOS.join("|")})(?:\\(([\\w./-]+)\\))?(!)?: (\\S.*)$`);
const PATRON_INCOMPATIBLE = /^BREAKING[ -]CHANGE: \S/m;
const SEPARADOR_CAMPO = "\x1f";
const SEPARADOR_COMMIT = "\x1e";

export function analizarCommit(mensaje, sha = "") {
  const [primeraLinea = "", ...resto] = mensaje.trim().split(/\r?\n/);
  const encabezado = primeraLinea.trim();
  const incompatiblePorCuerpo = PATRON_INCOMPATIBLE.test(resto.join("\n"));
  const coincidencia = PATRON_ENCABEZADO.exec(encabezado);
  if (!coincidencia) {
    return {
      sha,
      encabezado,
      convencional: false,
      tipo: null,
      alcance: null,
      descripcion: encabezado,
      incompatible: incompatiblePorCuerpo,
    };
  }
  const [, tipo, alcance = null, exclamacion, descripcion] = coincidencia;
  return {
    sha,
    encabezado,
    convencional: true,
    tipo,
    alcance,
    descripcion: descripcion.trim(),
    incompatible: exclamacion === "!" || incompatiblePorCuerpo,
  };
}

export function nivelDeCambio(commit) {
  if (commit.incompatible) return "major";
  if (!commit.convencional) return "patch";
  if (commit.tipo === "feat") return "minor";
  if (TIPOS_SIN_RELEASE.has(commit.tipo)) return "ninguno";
  return "patch";
}

export function esVersionValida(texto) {
  return PATRON_VERSION.test(texto);
}

export function compararVersiones(a, b) {
  const partesA = a.split(".").map(Number);
  const partesB = b.split(".").map(Number);
  for (let i = 0; i < 3; i++) {
    if (partesA[i] !== partesB[i]) return partesA[i] - partesB[i];
  }
  return 0;
}

export function ultimaVersion(tags) {
  return tags.map((tag) => tag.trim()).filter(esVersionValida).sort(compararVersiones).at(-1) ?? null;
}

export function siguienteVersion(anterior, commits) {
  if (anterior === null) {
    return { version: VERSION_INICIAL, publicar: true, nivel: "inicial" };
  }
  const nivel = commits
    .map(nivelDeCambio)
    .reduce((maximo, actual) => (NIVELES.indexOf(actual) > NIVELES.indexOf(maximo) ? actual : maximo), "ninguno");
  if (nivel === "ninguno") {
    return { version: anterior, publicar: false, nivel };
  }
  const [major, minor, patch] = anterior.split(".").map(Number);
  const version = {
    major: `${major + 1}.0.0`,
    minor: `${major}.${minor + 1}.0`,
    patch: `${major}.${minor}.${patch + 1}`,
  }[nivel];
  return { version, publicar: true, nivel };
}

const SECCIONES = [
  { titulo: "Cambios incompatibles", incluye: (commit) => commit.incompatible },
  { titulo: "Nuevas funcionalidades", incluye: (commit) => commit.tipo === "feat" },
  { titulo: "Correcciones", incluye: (commit) => commit.tipo === "fix" },
  { titulo: "Otros cambios", incluye: (commit) => commit.convencional },
];

export function escaparMenciones(texto) {
  return texto.replace(/(^|[^\w`])(@[\w-]+)/g, "$1`$2`");
}

function lineaDeNota(commit, conTipo) {
  const sha = commit.sha.slice(0, 7);
  const sufijo = sha ? ` (${sha})` : "";
  const descripcion = escaparMenciones(commit.descripcion);
  const prefijo = !commit.convencional
    ? null
    : conTipo
      ? `${commit.tipo}${commit.alcance ? `(${commit.alcance})` : ""}`
      : commit.alcance;
  return prefijo ? `- **${prefijo}:** ${descripcion}${sufijo}` : `- ${descripcion}${sufijo}`;
}

export function generarNotas(version, anterior, commits) {
  const lineas = [anterior ? `Cambios desde ${anterior}.` : `Primera versión: ${version}.`];
  const pendientes = new Set(commits);
  for (const seccion of SECCIONES) {
    const incluidos = commits.filter((commit) => pendientes.has(commit) && seccion.incluye(commit));
    if (incluidos.length === 0) continue;
    incluidos.forEach((commit) => pendientes.delete(commit));
    const conTipo = seccion.titulo === "Otros cambios";
    lineas.push("", `## ${seccion.titulo}`, "", ...incluidos.map((commit) => lineaDeNota(commit, conTipo)));
  }
  if (pendientes.size === 1) {
    lineas.push("", "Además incluye 1 commit que no sigue Conventional Commits.");
  } else if (pendientes.size > 1) {
    lineas.push("", `Además incluye ${pendientes.size} commits que no siguen Conventional Commits.`);
  }
  return `${lineas.join("\n")}\n`;
}

export function esEncabezadoValido(encabezado) {
  return PATRON_ENCABEZADO.test(encabezado.trim());
}

export function parsearLog(salida) {
  return salida
    .split(SEPARADOR_COMMIT)
    .map((registro) => registro.replace(/^\s+/, ""))
    .filter((registro) => registro.includes(SEPARADOR_CAMPO))
    .map((registro) => {
      const corte = registro.indexOf(SEPARADOR_CAMPO);
      return analizarCommit(registro.slice(corte + 1), registro.slice(0, corte).trim());
    });
}

function git(argumentos) {
  return execFileSync("git", argumentos, { encoding: "utf8", maxBuffer: 64 * 1024 * 1024 });
}

function leerCommits(rango) {
  return parsearLog(git(["log", "--no-merges", "--format=%H%x1f%B%x1e", "--end-of-options", rango]));
}

function leerTags() {
  return git(["tag", "--merged", "HEAD"]).split(/\r?\n/).filter(Boolean);
}

function escribirSalidas(salidas) {
  const destino = process.env.GITHUB_OUTPUT;
  if (!destino) return;
  appendFileSync(destino, Object.entries(salidas).map(([clave, valor]) => `${clave}=${valor}\n`).join(""));
}

function validar(rango) {
  const commits = leerCommits(rango);
  const errores = commits
    .filter((commit) => !commit.convencional)
    .map((commit) => `El commit ${commit.sha.slice(0, 7)} no sigue Conventional Commits: "${commit.encabezado}"`);
  const titulo = process.env.TITULO_PR;
  if (titulo !== undefined && !esEncabezadoValido(titulo)) {
    errores.push(`El título del PR no sigue Conventional Commits: "${titulo}"`);
  }
  if (errores.length > 0) {
    errores.forEach((error) => console.error(error));
    console.error(`Formato esperado: <tipo>(<alcance opcional>)!: <descripción>, con tipo en: ${TIPOS.join(", ")}.`);
    return 1;
  }
  const detalleTitulo = titulo === undefined ? "" : " y el título del PR";
  console.log(`${commits.length} commits de ${rango}${detalleTitulo} siguen Conventional Commits.`);
  return 0;
}

function calcular(archivoNotas) {
  const anterior = ultimaVersion(leerTags());
  const commits = leerCommits(anterior ? `refs/tags/${anterior}..HEAD` : "HEAD");
  const { version, publicar, nivel } = siguienteVersion(anterior, commits);
  if (archivoNotas) {
    writeFileSync(archivoNotas, publicar ? generarNotas(version, anterior, commits) : "");
  }
  escribirSalidas({ version, publicar, anterior: anterior ?? "" });
  console.log(
    publicar
      ? `Versión ${version} (${nivel}); anterior: ${anterior ?? "ninguna"}; commits: ${commits.length}.`
      : `Sin cambios que publiquen una versión desde ${anterior}.`,
  );
  return 0;
}

export function main(argumentos) {
  const { values } = parseArgs({
    args: argumentos,
    options: { validar: { type: "string" }, notas: { type: "string" } },
    strict: true,
  });
  return values.validar === undefined ? calcular(values.notas) : validar(values.validar);
}

if (process.argv[1] && import.meta.url === pathToFileURL(process.argv[1]).href) {
  process.exitCode = main(process.argv.slice(2));
}
