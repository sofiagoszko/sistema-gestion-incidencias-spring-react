import { useState, useEffect, type ChangeEvent, type FormEvent } from "react";
import { useNavigate, Link, useParams, useLocation } from "react-router";
import Swal from "sweetalert2";
import { apiClient } from "../../utils/apiClient";
import { mensajeDeError } from "../../utils/mensajeError";
import { useUsuarios } from "../../hooks/useUsuarios";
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

interface RequerimientoForm {
  codigo: string;
  estado: string;
  prioridad: string;
  fechaHora: string;
  asunto: string;
  descripcion: string;
  categoriaTipo: string;
  tipoRequerimiento: string;
  usuarioEmisor: string;
  usuarioDestinatario: number | string;
}

function EditarRequerimiento() {
  const location = useLocation();
  const navigate = useNavigate();
  const { id } = useParams();
  const from = location.state?.from;
  const origen = ORIGENES_PERMITIDOS.includes(from) ? from : "/home";

  const { usuarios, error: errorUsuarios } = useUsuarios();
  const [requerimiento, setRequerimiento] = useState<RequerimientoForm>({
    codigo: "",
    estado: "",
    prioridad: "",
    fechaHora: "",
    asunto: "",
    descripcion: "",
    categoriaTipo: "",
    tipoRequerimiento: "",
    usuarioEmisor: "",
    usuarioDestinatario:"",
  });

  const { codigo, estado, prioridad, fechaHora, asunto, descripcion, categoriaTipo, tipoRequerimiento, usuarioEmisor, usuarioDestinatario} = requerimiento;

  useEffect(() => {
    cargarRequerimiento();
  }, []);

  useEffect(() => {
    if (errorUsuarios) {
      Swal.fire({ icon: "error", title: "Error", text: errorUsuarios });
    }
  }, [errorUsuarios]);

  const cargarRequerimiento = async () => {
    try {
      const resultado = await apiClient.get(`/requerimiento/requerimientos/${id}`);

      const data = resultado.data.data;
  
      setRequerimiento({
        codigo: data.codigo || "",
        estado: data.estado || "",
        prioridad: data.prioridad || "",
        fechaHora: data.fechaHora || "",
        asunto: data.asunto || "",
        descripcion: data.descripcion || "",
        categoriaTipo: data.categoriaTipo || "",
        tipoRequerimiento: data.tipoRequerimiento?.codigo || "",
        usuarioEmisor: `${data.usuarioEmisor?.nombre || ""} ${data.usuarioEmisor?.apellido || ""}`,
        usuarioDestinatario: data.usuarioDestinatario?.id || "",
      });
    } catch (error) {
      Swal.fire({ icon: "error", title: "Error", text: mensajeDeError(error) });
    }
  };

  const onInputChange = (e: ChangeEvent<HTMLInputElement | HTMLSelectElement>) => {
    const { name, value } = e.target;
    setRequerimiento((prevState) => ({
      ...prevState,
      [name]: value,
    }));
  };

  const onSubmit = async (e: FormEvent<HTMLFormElement>) => {
    e.preventDefault();

    try {
      const dataToSend = {
        estado,
        usuarioDestinatario: usuarioDestinatario === "" ? null : Number(usuarioDestinatario),
      };
      await apiClient.put(`/requerimiento/requerimientos/${id}`, dataToSend);

      Swal.fire({
        icon: "success",
        title: "Éxito",
        text: "Requerimiento modificado con éxito!",
      }).then(() => {
        navigate(origen);
      });
    } catch (error) {
      Swal.fire({
        icon: "error",
        title: "Error",
        text: mensajeDeError(error),
      });
    }
  };

  return (
    <Layout>
      <section className="content-placeholder bg-white rounded-4 align-self-center flex-grow-1 mb-5 p-5">
        <div className="row g-5">
          <div className="col-lg-5">
            <div className="panel-datos rounded-4 p-4">
              <h2 className="h4 mb-1 text-break">{asunto}</h2>
              <p className="text-muted small mb-4">{codigo}</p>
              <dl className="row mb-0">
                <dt className="col-5">Prioridad</dt>
                <dd className={`col-7 ${ColoresEstado[prioridad as keyof typeof ColoresEstado] ?? ""}`}>{prioridad}</dd>
                <dt className="col-5">Tipo</dt>
                <dd className="col-7 text-break">{tipoRequerimiento}</dd>
                <dt className="col-5">Categoría</dt>
                <dd className="col-7 text-break">{categoriaTipo}</dd>
                <dt className="col-5">Emisor</dt>
                <dd className="col-7 text-break">{usuarioEmisor}</dd>
                <dt className="col-5">Fecha de alta</dt>
                <dd className="col-7">{formatearFecha(fechaHora)}</dd>
                <dt className="col-5">Descripción</dt>
                <dd className="col-7 mb-0 text-break">{descripcion || "Sin descripción"}</dd>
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
                  onChange={onInputChange}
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
                  value={usuarioDestinatario}
                  onChange={onInputChange}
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
                <button type="submit" className="btn btn-login-success text-white px-4">
                  Guardar cambios
                </button>
              </div>
            </form>
          </div>
        </div>
      </section>
    </Layout>
  );
}

export default EditarRequerimiento;
