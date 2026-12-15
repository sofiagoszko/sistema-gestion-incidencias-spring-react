import { useState, type FormEvent } from "react";
import { useNavigate, Link, useParams, useLocation } from "react-router";
import Swal from "sweetalert2";
import { apiClient } from "../../utils/apiClient";
import { mensajeDeError } from "../../utils/mensajeError";
import { useRequerimiento } from "../../hooks/useRequerimiento";
import { useUsuarios } from "../../hooks/useUsuarios";
import type { Requerimiento } from "../../types/Requerimiento";
import type { UsuarioResumen } from "../../types/UsuarioResumen";
import { ESTADOS } from "../../utils/constantes";
import { formatearFecha } from "../../utils/fechas";
import ColoresEstado from "../../utils/ColoresEstado";
import Layout from "../../components/Layout";
import "../Home.css";

const ORIGENES_PERMITIDOS = [
  "/home",
  "/requerimiento/mis-asignaciones",
  "/requerimiento/mis-solicitudes",
  "/requerimiento/solicitudes",
];

interface FormularioRequerimientoProps {
  requerimiento: Requerimiento;
  usuarios: UsuarioResumen[];
  origen: string;
}

const FormularioRequerimiento = ({ requerimiento, usuarios, origen }: FormularioRequerimientoProps) => {
  const navigate = useNavigate();
  const [estado, setEstado] = useState(requerimiento.estado);
  const [destinatario, setDestinatario] = useState(String(requerimiento.usuarioDestinatario?.id ?? ""));
  const [enviando, setEnviando] = useState(false);

  const onSubmit = async (e: FormEvent<HTMLFormElement>) => {
    e.preventDefault();

    setEnviando(true);
    try {
      await apiClient.put(`/requerimiento/requerimientos/${requerimiento.id}`, {
        estado,
        usuarioDestinatario: destinatario === "" ? null : Number(destinatario),
      });
    } catch (error) {
      setEnviando(false);
      Swal.fire({ icon: "error", title: "Error", text: mensajeDeError(error) });
      return;
    }

    await Swal.fire({ icon: "success", title: "Éxito", text: "Requerimiento modificado con éxito!" });
    navigate(origen);
  };

  return (
    <div className="row g-5">
      <div className="col-lg-5">
        <div className="panel-datos rounded-4 p-4">
          <h2 className="h4 mb-1 text-break">{requerimiento.asunto}</h2>
          <p className="text-muted small mb-4">{requerimiento.codigo}</p>
          <dl className="row mb-0">
            <dt className="col-5">Prioridad</dt>
            <dd className={`col-7 ${ColoresEstado[requerimiento.prioridad as keyof typeof ColoresEstado] ?? ""}`}>{requerimiento.prioridad}</dd>
            <dt className="col-5">Tipo</dt>
            <dd className="col-7 text-break">{requerimiento.tipoRequerimiento.codigo}</dd>
            <dt className="col-5">Categoría</dt>
            <dd className="col-7 text-break">{requerimiento.categoriaTipo}</dd>
            <dt className="col-5">Emisor</dt>
            <dd className="col-7 text-break">{`${requerimiento.usuarioEmisor.nombre} ${requerimiento.usuarioEmisor.apellido}`}</dd>
            <dt className="col-5">Fecha de alta</dt>
            <dd className="col-7">{formatearFecha(requerimiento.fechaHora)}</dd>
            <dt className="col-5">Descripción</dt>
            <dd className="col-7 mb-0 text-break">{requerimiento.descripcion || "Sin descripción"}</dd>
          </dl>
        </div>
      </div>
      <div className="col-lg-7">
        <h1 className="h3 mb-4">Editar requerimiento</h1>
        <form onSubmit={onSubmit} className="row">
          <div className="mb-3 col-12 col-md-6">
            <label htmlFor="estado" className="form-label">
              Estado
            </label>
            <select
              name="estado"
              id="estado"
              className="form-select"
              value={estado}
              onChange={(e) => setEstado(e.target.value)}
            >
              {ESTADOS.map((opcion) => (
                <option value={opcion} key={opcion}>
                  {opcion}
                </option>
              ))}
            </select>
          </div>
          <div className="mb-3 col-12 col-md-6">
            <label htmlFor="usuarioDestinatario" className="form-label">
              Destinatario
            </label>
            <select
              name="usuarioDestinatario"
              id="usuarioDestinatario"
              className="form-select"
              value={destinatario}
              onChange={(e) => setDestinatario(e.target.value)}
            >
              <option value="" hidden>
                Sin destinatario
              </option>
              {usuarios.map((user) => (
                <option value={user.id} key={user.id}>
                  {`${user.nombre} ${user.apellido}`}
                </option>
              ))}
            </select>
          </div>
          <div className="col-12 d-flex justify-content-end gap-2 mt-3">
            <Link to={origen} className="btn btn-outline-secondary px-4">
              Cancelar
            </Link>
            <button type="submit" className="btn btn-login-success text-white px-4" disabled={enviando}>
              Guardar cambios
            </button>
          </div>
        </form>
      </div>
    </div>
  );
};

function EditarRequerimiento() {
  const location = useLocation();
  const { id = "" } = useParams();
  const from = location.state?.from;
  const origen = ORIGENES_PERMITIDOS.includes(from) ? from : "/home";

  const { usuarios, error: errorUsuarios } = useUsuarios();
  const { requerimiento, error: errorRequerimiento } = useRequerimiento(id);
  const error = errorRequerimiento ?? errorUsuarios;

  return (
    <Layout>
      <section className="content-placeholder bg-white rounded-4 align-self-center flex-grow-1 mb-5 p-5">
        {error && (
          <div className="alert alert-danger" role="alert">
            {error}
          </div>
        )}
        {requerimiento && (
          <FormularioRequerimiento
            key={requerimiento.id}
            requerimiento={requerimiento}
            usuarios={usuarios}
            origen={origen}
          />
        )}
      </section>
    </Layout>
  );
}

export default EditarRequerimiento;
