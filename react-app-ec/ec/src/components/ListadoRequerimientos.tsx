import { useState } from "react";
import { useNavigate } from "react-router";
import "./ListadoRequerimientos.css";
import type { Requerimiento } from "../types/Requerimiento";
import ModalDetalleRequerimiento from "./ModalDetalleRequerimiento";
import Paginacion from "./Paginacion";
import ColoresEstado from "../utils/ColoresEstado";
import { formatearFecha, inicioDelDia, inicioDelDiaSiguiente } from "../utils/fechas";
import { useTiposRequerimiento } from "../hooks/useTiposRequerimiento";
import { useUsuarios } from "../hooks/useUsuarios";
import { useRequerimientosPaginados } from "../hooks/useRequerimientosPaginados";
import { ESTADOS } from "../utils/constantes";

const ITEMS_POR_PAGINA = 5;

type CampoUsuario = "emisor" | "destinatario";

interface Filtros {
  tipo: string;
  categoria: string;
  estado: string;
  usuario: string;
  desde: string;
  hasta: string;
}

const SIN_FILTROS: Filtros = { tipo: "", categoria: "", estado: "", usuario: "", desde: "", hasta: "" };

interface ListadoRequerimientosProps {
  titulo: string;
  campoUsuario: CampoUsuario;
  etiquetaFiltroUsuario: string;
  etiquetaColumnaUsuario: string;
  filtroFijo?: Partial<Record<CampoUsuario, number>>;
  estadoInicial?: string;
  conFechas?: boolean;
  rutaEdicion?: string;
}

const ListadoRequerimientos = ({
  titulo,
  campoUsuario,
  etiquetaFiltroUsuario,
  etiquetaColumnaUsuario,
  filtroFijo,
  estadoInicial = "",
  conFechas = false,
  rutaEdicion,
}: ListadoRequerimientosProps) => {
  const navigate = useNavigate();
  const { tipos, error: errorTipos } = useTiposRequerimiento();
  const { usuarios, error: errorUsuarios } = useUsuarios();
  const [filtros, setFiltros] = useState<Filtros>({ ...SIN_FILTROS, estado: estadoInicial });
  const [paginaActual, setPaginaActual] = useState(0);
  const [reqSeleccionado, setReqSeleccionado] = useState<Requerimiento | undefined>(undefined);

  const { pagina, cargando, error } = useRequerimientosPaginados({
    page: paginaActual,
    size: ITEMS_POR_PAGINA,
    estado: filtros.estado || undefined,
    tipo: filtros.tipo || undefined,
    categoria: filtros.categoria || undefined,
    [campoUsuario]: filtros.usuario || undefined,
    desde: filtros.desde ? inicioDelDia(filtros.desde) : undefined,
    hasta: filtros.hasta ? inicioDelDiaSiguiente(filtros.hasta) : undefined,
    ...filtroFijo,
  });

  const errorCarga = error ?? errorTipos ?? errorUsuarios;
  const categorias = tipos.find((tipo) => String(tipo.id) === filtros.tipo)?.categorias ?? [];

  const cambiarFiltros = (cambios: Partial<Filtros>) => {
    setFiltros((anteriores) => ({ ...anteriores, ...cambios }));
    setPaginaActual(0);
  };

  const restablecerFiltros = () => {
    setFiltros(SIN_FILTROS);
    setPaginaActual(0);
  };

  const nombreUsuario = (req: Requerimiento) => {
    const usuario = campoUsuario === "emisor" ? req.usuarioEmisor : req.usuarioDestinatario;
    return usuario ? `${usuario.nombre} ${usuario.apellido}` : "";
  };

  return (
    <section className="content-placeholder bg-white rounded-4 align-self-center flex-grow-1 mb-5 p-5">
      <h2>{titulo}</h2>
      {errorCarga && (
        <div className="alert alert-danger" role="alert">
          {errorCarga}
        </div>
      )}

      <div className="d-flex flex-wrap gap-3 justify-content-between mb-4">
        <div className="d-flex flex-wrap gap-3 flex-grow-1">
          <div className="form-floating">
            <select
              id="filtro-tipo"
              className="form-select min-w-select filtros"
              value={filtros.tipo}
              onChange={(e) => cambiarFiltros({ tipo: e.target.value, categoria: "" })}
            >
              <option value="" hidden></option>
              {tipos.map((tipo) => (
                <option value={tipo.id} key={tipo.id}>
                  {tipo.codigo}
                </option>
              ))}
            </select>
            <label htmlFor="filtro-tipo">Tipo</label>
          </div>
          <div className="form-floating">
            <select
              id="filtro-categoria"
              className="form-select min-w-select filtros"
              value={filtros.categoria}
              onChange={(e) => cambiarFiltros({ categoria: e.target.value })}
              disabled={!categorias.length}
            >
              <option value="" hidden></option>
              {categorias.map((categoria) => (
                <option value={categoria.descripcion} key={categoria.id}>
                  {categoria.descripcion}
                </option>
              ))}
            </select>
            <label htmlFor="filtro-categoria">Categoría</label>
          </div>
          <div className="form-floating">
            <select
              id="filtro-estado"
              className="form-select min-w-select filtros"
              value={filtros.estado}
              onChange={(e) => cambiarFiltros({ estado: e.target.value })}
            >
              <option value="" hidden></option>
              {ESTADOS.map((estado) => (
                <option value={estado} key={estado}>
                  {estado}
                </option>
              ))}
            </select>
            <label htmlFor="filtro-estado">Estado</label>
          </div>
          <div className="form-floating">
            <select
              id="filtro-usuario"
              className="form-select min-w-select filtros"
              value={filtros.usuario}
              onChange={(e) => cambiarFiltros({ usuario: e.target.value })}
            >
              <option value="" hidden></option>
              {usuarios.map((usuario) => (
                <option value={usuario.id} key={usuario.id}>
                  {`${usuario.nombre} ${usuario.apellido}`}
                </option>
              ))}
            </select>
            <label htmlFor="filtro-usuario">{etiquetaFiltroUsuario}</label>
          </div>
          {conFechas && (
            <>
              <div className="form-floating">
                <input
                  type="date"
                  id="filtro-desde"
                  className="form-control min-w-select filtros"
                  value={filtros.desde}
                  max={filtros.hasta || undefined}
                  onChange={(e) => cambiarFiltros({ desde: e.target.value })}
                />
                <label htmlFor="filtro-desde">Fecha Desde</label>
              </div>
              <div className="form-floating">
                <input
                  type="date"
                  id="filtro-hasta"
                  className="form-control min-w-select filtros"
                  value={filtros.hasta}
                  min={filtros.desde || undefined}
                  onChange={(e) => cambiarFiltros({ hasta: e.target.value })}
                />
                <label htmlFor="filtro-hasta">Fecha Hasta</label>
              </div>
            </>
          )}
        </div>
        <div className="d-flex justify-content-center">
          <button className="btn btn-secondary boton" onClick={restablecerFiltros}>
            Limpiar
          </button>
        </div>
      </div>

      <div className="table-responsive">
        <table className="table" aria-busy={cargando}>
          <thead className="table-primary-color">
            <tr>
              <th scope="col">Código</th>
              <th scope="col">Estado</th>
              <th scope="col">Prioridad</th>
              <th scope="col">Tipo</th>
              <th scope="col">{etiquetaColumnaUsuario}</th>
              <th scope="col">Fecha de Alta</th>
              <th scope="col">Asunto</th>
              <th scope="col">Categoría</th>
            </tr>
          </thead>
          <tbody>
            {pagina?.contenido.map((req) => (
              <tr key={req.id}>
                <td>
                  <div className="d-flex gap-2 align-items-center">
                    {req.codigo}
                    <button className="btn" onClick={() => setReqSeleccionado(req)} aria-label="Ver detalle">
                      <i className="bi bi-eye"></i>
                    </button>
                    {rutaEdicion && (
                      <button
                        className="btn btn-sm me-3"
                        onClick={() => navigate(`/requerimiento/editar/${req.id}`, { state: { from: rutaEdicion } })}
                        aria-label="Editar"
                      >
                        <svg xmlns="http://www.w3.org/2000/svg" width="16" height="16" fill="currentColor" className="bi bi-pencil-fill" viewBox="0 0 16 16">
                          <path d="M12.854.146a.5.5 0 0 0-.707 0L10.5 1.793 14.207 5.5l1.647-1.646a.5.5 0 0 0 0-.708zm.646 6.061L9.793 2.5 3.293 9H3.5a.5.5 0 0 1 .5.5v.5h.5a.5.5 0 0 1 .5.5v.5h.5a.5.5 0 0 1 .5.5v.5h.5a.5.5 0 0 1 .5.5v.207zm-7.468 7.468A.5.5 0 0 1 6 13.5V13h-.5a.5.5 0 0 1-.5-.5V12h-.5a.5.5 0 0 1-.5-.5V11h-.5a.5.5 0 0 1-.5-.5V10h-.5a.5.5 0 0 1-.175-.032l-.179.178a.5.5 0 0 0-.11.168l-2 5a.5.5 0 0 0 .65.65l5-2a.5.5 0 0 0 .168-.11z"/>
                        </svg>
                      </button>
                    )}
                  </div>
                </td>
                <td className="align-middle">{req.estado}</td>
                <td className="align-middle">
                  <span className={ColoresEstado[req.prioridad as keyof typeof ColoresEstado]}>
                    {req.prioridad}
                  </span>
                </td>
                <td className="align-middle">{req.tipoRequerimiento.codigo}</td>
                <td className="align-middle">{nombreUsuario(req)}</td>
                <td className="align-middle">{formatearFecha(req.fechaHora)}</td>
                <td className="align-middle">{req.asunto}</td>
                <td className="align-middle">{req.categoriaTipo}</td>
              </tr>
            ))}
            {pagina && pagina.contenido.length === 0 && (
              <tr>
                <td colSpan={8} className="text-center text-muted">
                  No hay requerimientos para mostrar
                </td>
              </tr>
            )}
          </tbody>
        </table>
      </div>

      {pagina && (
        <Paginacion pagina={pagina.pagina} totalPaginas={pagina.totalPaginas} onCambiar={setPaginaActual} />
      )}

      {reqSeleccionado && (
        <ModalDetalleRequerimiento
          key={reqSeleccionado.id}
          requerimiento={reqSeleccionado}
          mostrarModal
          closeModal={() => setReqSeleccionado(undefined)}
        />
      )}
    </section>
  );
};

export default ListadoRequerimientos;
