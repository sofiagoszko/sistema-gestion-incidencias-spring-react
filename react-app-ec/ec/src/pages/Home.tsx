import { useState } from "react";
import { Link } from "react-router";
import Layout from "../components/Layout";
import ModalDetalleRequerimiento from "../components/ModalDetalleRequerimiento";
import { useRequerimientosPaginados } from "../hooks/useRequerimientosPaginados";
import { useResumen } from "../hooks/useResumen";
import type { RequerimientoListado } from "../types/Requerimiento";
import { useAuth } from "../utils/AuthContext";
import ColoresEstado from "../utils/ColoresEstado";
import { formatearFecha } from "../utils/fechas";
import "../components/ListadoRequerimientos.css";
import "./Home.css";

const MAX_URGENTES = 5;
const MIS_SOLICITUDES = "/requerimiento/mis-solicitudes";
const MIS_ASIGNACIONES = "/requerimiento/mis-asignaciones";

interface TarjetaResumenProps {
  etiqueta: string;
  cantidad?: number;
  ruta: string;
  estado: string;
}

const TarjetaResumen = ({ etiqueta, cantidad, ruta, estado }: TarjetaResumenProps) => (
  <Link
    to={`${ruta}?estado=${estado}`}
    className="tarjeta-resumen flex-grow-1 rounded-3 px-3 py-2 text-decoration-none text-black"
  >
    <span className="d-block fs-3 fw-bold lh-sm">{cantidad ?? "-"}</span>
    {etiqueta}
  </Link>
);

const ResumenUsuario = ({ usuarioId }: { usuarioId: number }) => {
  const { resumen, error: errorResumen } = useResumen();
  const { pagina: urgentes, error: errorUrgentes } = useRequerimientosPaginados({
    destinatario: usuarioId,
    estado: "Asignado",
    prioridad: "Urgente",
    size: MAX_URGENTES,
  });
  const [reqSeleccionado, setReqSeleccionado] = useState<RequerimientoListado | undefined>(undefined);

  const error = errorResumen ?? errorUrgentes;

  return (
    <section className="content-placeholder bg-white rounded-4 align-self-center flex-grow-1 mb-5 p-5">
      {error && (
        <div className="alert alert-danger" role="alert">
          {error}
        </div>
      )}

      <div className="row g-4 mb-5">
        <div className="col-lg-7">
          <h2 className="h4 mb-3">Mis Solicitudes</h2>
          <div className="d-flex flex-wrap gap-3">
            <TarjetaResumen
              etiqueta="Abiertas"
              cantidad={resumen?.solicitudes.abiertas}
              ruta={MIS_SOLICITUDES}
              estado="Abierto"
            />
            <TarjetaResumen
              etiqueta="Asignadas"
              cantidad={resumen?.solicitudes.asignadas}
              ruta={MIS_SOLICITUDES}
              estado="Asignado"
            />
            <TarjetaResumen
              etiqueta="Cerradas"
              cantidad={resumen?.solicitudes.cerradas}
              ruta={MIS_SOLICITUDES}
              estado="Cerrado"
            />
          </div>
        </div>
        <div className="col-lg-5">
          <h2 className="h4 mb-3">Mis Asignaciones</h2>
          <div className="d-flex flex-wrap gap-3">
            <TarjetaResumen
              etiqueta="Pendientes"
              cantidad={resumen?.asignaciones.pendientes}
              ruta={MIS_ASIGNACIONES}
              estado="Asignado"
            />
            <TarjetaResumen
              etiqueta="Cerradas"
              cantidad={resumen?.asignaciones.cerradas}
              ruta={MIS_ASIGNACIONES}
              estado="Cerrado"
            />
          </div>
        </div>
      </div>

      <h2 className="h4 mb-3">
        Urgentes pendientes{" "}
        {urgentes && <span className={ColoresEstado.Urgente}>({urgentes.totalElementos})</span>}
      </h2>
      {urgentes && urgentes.contenido.length === 0 && (
        <p className="text-muted">No tenés urgentes pendientes</p>
      )}
      {urgentes && urgentes.contenido.length > 0 && (
        <div className="table-responsive">
          <table className="table">
            <thead className="table-primary-color">
              <tr>
                <th scope="col">Código</th>
                <th scope="col">Asunto</th>
                <th scope="col">Asignado por</th>
                <th scope="col">Fecha de Alta</th>
              </tr>
            </thead>
            <tbody>
              {urgentes.contenido.map((req) => (
                <tr key={req.id}>
                  <td>
                    <div className="d-flex gap-2 align-items-center">
                      {req.codigo}
                      <button className="btn" onClick={() => setReqSeleccionado(req)} aria-label="Ver detalle">
                        <i className="bi bi-eye"></i>
                      </button>
                    </div>
                  </td>
                  <td className="align-middle">{req.asunto}</td>
                  <td className="align-middle">{`${req.usuarioEmisor.nombre} ${req.usuarioEmisor.apellido}`}</td>
                  <td className="align-middle">{formatearFecha(req.fechaHora)}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      {reqSeleccionado && (
        <ModalDetalleRequerimiento
          key={reqSeleccionado.id}
          requerimientoId={reqSeleccionado.id}
          codigo={reqSeleccionado.codigo}
          closeModal={() => setReqSeleccionado(undefined)}
        />
      )}
    </section>
  );
};

const Home = () => {
  const { usuarioId } = useAuth();

  return <Layout>{usuarioId !== null && <ResumenUsuario usuarioId={usuarioId} />}</Layout>;
};

export default Home;
