import { useState, useEffect, type ChangeEvent, type FormEvent } from "react";
import { useNavigate, Link, useParams, useLocation } from "react-router";
import Swal from "sweetalert2";
import { apiClient } from "../../utils/apiClient";
import { mensajeDeError } from "../../utils/mensajeError";
import { useUsuarios } from "../../hooks/useUsuarios";
import { ESTADOS } from "../../utils/constantes";

//import "./Registro.css";

const ORIGENES_PERMITIDOS = [
  "/home",
  "/requerimiento/mis-asignaciones",
  "/requerimiento/mis-solicitudes",
  "/requerimiento/solicitudes",
];

interface RequerimientoForm {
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

  const { estado, prioridad, asunto, descripcion, categoriaTipo, tipoRequerimiento, usuarioEmisor, usuarioDestinatario} = requerimiento;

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
    <main className="main__registro">
      <div className="bg-white p-5 rounded-5 card__registro">
        <h1 className="mb-4 text-center">Editar Requerimiento</h1>

        <form onSubmit={onSubmit} className="row justify-content-center">
          <div className="row g-3">
            <div className="col-md-6">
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
            <div className="col-md-6">
              <label htmlFor="prioridad" className="form-label">
                Prioridad
              </label>
              <input
                type="text"
                className="form-control"
                id="prioridad"
                placeholder="Apellido"
                value={prioridad}
                required
                disabled
                name="prioridad"
              />
            </div>
            <div className="col-md-6">
              <label htmlFor="asunto" className="form-label">
                Asunto
              </label>
              <input
                type="text"
                className="form-control"
                id="asunto"
                value={asunto}
                disabled
                required
                name="asunto"
              />
            </div>
            <div className="col-md-6">
              <label htmlFor="descripcion" className="form-label">
                Descripción
              </label>
              <input
                type="text"
                className="form-control"
                id="descripcion"
                value={descripcion}
                required
                disabled
                name="descripcion"
              />
            </div>
            <div className="col-md-6">
              <label htmlFor="tipoRequerimiento" className="form-label">
                Tipo
              </label>
              <input
                type="text"
                className="form-control"
                id="tipoRequerimiento"
                value={tipoRequerimiento}
                required
                disabled
                name="tipoRequerimiento"
              />
            </div>
            <div className="col-md-6">
              <label htmlFor="categoriaTipo" className="form-label">
                Categoría
              </label>
              <input
                type="text"
                className="form-control"
                id="categoriaTipo"
                value={categoriaTipo}
                required
                disabled
                name="categoriaTipo"
              />
            </div>
            <div className="col-md-6">
              <label htmlFor="usuarioEmisor" className="form-label">
                Ususario Emisor
              </label>
              <input
                type="text"
                className="form-control"
                id="usuarioEmisor"
                value={usuarioEmisor}
                required
                disabled
                name="usuarioEmisor"
              />
            </div>
            <div className="col-md-6">
              <label htmlFor="usuarioDestinatario" className="form-label">
                Usuario Destinatario
              </label>
              <select
                className="form-control"
                id="usuarioDestinatario"
                name="usuarioDestinatario"
                value={usuarioDestinatario}
                onChange={onInputChange}
              >
                <option value="" hidden>
                  Destinatario
                </option>
                {usuarios &&
                  usuarios.map((user) => (
                    <option value={user.id} key={user.id}>
                      {`${user.nombre} ${user.apellido}`}
                    </option>
                  ))}
               </select>
            </div>
          </div>
          <div className="d-flex justify-content-evenly  mt-4">
            <Link
              to={origen}
              className="btn btn-danger text-white align-self-center px-5 mt-3"
            >
              Cancelar
            </Link>
            <button
              type="submit"
              className="btn btn-login-success text-white align-self-center px-5 mt-3"
            >
              Aceptar
            </button>
          </div>
        </form>
      </div>
    </main>
  );
}

export default EditarRequerimiento;
