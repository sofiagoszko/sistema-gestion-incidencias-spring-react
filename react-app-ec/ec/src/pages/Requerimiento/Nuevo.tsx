import { useState, FormEvent } from "react";
import { useNavigate, Link } from "react-router";
import Layout from "../../components/Layout";
import "./Nuevo.css"; // Importa los estilos CSS
import { toast } from "react-toastify";
import { Categoria } from "../../types/Categoria";
import { apiClient } from "../../utils/apiClient";
import { mensajeDeError } from "../../utils/mensajeError";
import { useTiposRequerimiento } from "../../hooks/useTiposRequerimiento";
import { useUsuarios } from "../../hooks/useUsuarios";

const Nuevo = () => {
  const navigate = useNavigate();
  const { tipos, error: errorTipos } = useTiposRequerimiento();
  const { usuarios, error: errorUsuarios } = useUsuarios();
  const errorCarga = errorTipos ?? errorUsuarios;
  const [tipo, setTipo] = useState<number>();
  const [categoriasSeleccionables, setCategoriasSeleccionables] = useState<Categoria[]>();
  const [destinatario, setDestinatario] = useState<number | null>(null);
  const [prioridad, setPrioridad] = useState("");
  const [asunto, setAsunto] = useState("");
  const [descripcion, setDescripcion] = useState("");
  const [categoria, setCategoria] = useState<string>();
  const [adjuntos, setAdjuntos] = useState<File[]>();

  const handleSubmit = (e: FormEvent<HTMLFormElement>) => {
    e.preventDefault();

    const formData = new FormData();
    formData.append(
      "datos",
      new Blob(
        [
          JSON.stringify({
            asunto,
            descripcion,
            prioridad,
            categoriaTipo: categoria,
            tipoRequerimiento: tipo,
            usuarioDestinatario: destinatario,
          }),
        ],
        { type: "application/json" }
      )
    );
    if (adjuntos)
      adjuntos.forEach((file) => {
        formData.append(`archivos`, file);
      });

    apiClient
      .post("/requerimiento/nuevo", formData)
      .then(() => {
        toast("Requerimiento creado con exito");
        setTimeout(() => navigate("/home"), 3000);
      })
      .catch((error) => toast.error(mensajeDeError(error)));
  };
  return (
    <Layout>
      <section className="content-placeholder bg-white rounded-4 align-self-center flex-grow-1 mb-5">
        <h1 className="text-center mt-3">Alta nuevo requerimiento</h1>
        {errorCarga && (
          <div className="alert alert-danger mx-4" role="alert">
            {errorCarga}
          </div>
        )}
        <form
          onSubmit={handleSubmit}
          className="row container mt-4 row-gap-4 mx-auto justify-content-center"
        >
          <div className="col-12 col-md-5">
            <div className="form-group">
              <label htmlFor="tipo">
                Tipo <span className="text-danger">*</span>
              </label>
              <select
                className="form-control"
                id="tipo"
                name="tipo"
                required
                onChange={(e) => {
                  const tipoSeleccionado = tipos.find(
                    (tipo) => String(tipo.id) === e.target.value
                  );
                  if (tipoSeleccionado) {
                    setTipo(tipoSeleccionado?.id);
                    setCategoriasSeleccionables(tipoSeleccionado?.categorias);
                  }
                }}
              >
                <option value="" hidden>
                  Tipo
                </option>
                {tipos.map((tipo) => (
                  <option value={tipo?.id || ""} key={tipo.id}>
                    {tipo?.codigo || ""}
                  </option>
                ))}
              </select>
            </div>
          </div>
          <div className="col-12 col-md-5">
            <div className="form-group">
              <label htmlFor="categoria">
                Categoría <span className="text-danger">*</span>
              </label>
              <select
                className="form-control"
                id="categoria"
                required
                disabled={!tipo}
                onChange={(e) => setCategoria(e.target.value)}
              >
                <option value="" hidden>
                  Categoría
                </option>
                {categoriasSeleccionables &&
                  categoriasSeleccionables.map((cat) => (
                    <option value={cat.descripcion} key={cat.id}>
                      {cat.descripcion}
                    </option>
                  ))}
              </select>
            </div>
          </div>

          <div className="col-12 col-md-5">
            <div className="form-group">
              <label htmlFor="prioridad">
                Prioridad <span className="text-danger">*</span>
              </label>
              <select
                className="form-control"
                id="prioridad"
                name="prioridad"
                required
                onChange={(e) => setPrioridad(e.target.value)}
              >
                <option value="" hidden>
                  Prioridad
                </option>
                <option value="Baja">Baja</option>
                <option value="Media">Media</option>
                <option value="Alta">Alta</option>
                <option value="Urgente">Urgente</option>
              </select>
            </div>
          </div>

          <div className="col-12 col-md-5">
            <div className="form-group">
              <label htmlFor="destinatario">Destinatario</label>
              <select
                className="form-control"
                id="destinatario"
                onChange={(e) => setDestinatario(Number(e.target.value))}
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

          <div className="col-12 col-md-5">
            <div className="form-group">
              <label htmlFor="asunto">
                Asunto <span className="text-danger">*</span>
              </label>
              <input
                type="text"
                className="form-control"
                id="asunto"
                placeholder="Asunto"
                required
                onChange={(e) => setAsunto(e.target.value)}
              />
            </div>
          </div>
          <div className="col-12 col-md-5">
            <div className="form-group">
              <label htmlFor="requerimiento">Requerimiento Relacionado</label>
              <select
                className="form-control"
                id="requerimiento"
                name="requerimiento"
              >
                {" "}
                <option value="" hidden>
                  Requerimiento
                </option>
                <option>REH-2024-0000000001</option>
                <option>ERR-2022-0000000002</option>
                <option>GOP-2024-0000000003</option>
              </select>
            </div>
          </div>

          <div className="col-10">
            <div className="form-group">
              <label htmlFor="prioridad">Descripción</label>
              <div className="form-floating">
                <textarea
                  className="form-control textarea-lg"
                  placeholder="Leave a comment here"
                  id="floatingTextarea"
                  onChange={(e) => setDescripcion(e.target.value)}
                ></textarea>
                <label htmlFor="floatingTextarea">Descripción</label>
              </div>
            </div>
          </div>

          <div className="col-12"></div>

          <div className="col-12 col-md-5 mx-auto">
            <div id="drop-area">
              <h2 className="m-0">Arrastra uno o más archivos</h2>
              <p className="m-0">
                <i className="bi bi-cloud-upload bi-lg"></i>
              </p>
              <input
                type="file"
                id="fileElem"
                multiple
                accept=".xls,.xlsx,.csv,application/vnd.ms-excel,application/vnd.openxmlformats-officedocument.spreadsheetml.sheet,
          .pdf,application/pdf,
          .doc,.docx,application/msword,application/vnd.openxmlformats-officedocument.wordprocessingml.document"
                onChange={(e) => {
                  setAdjuntos(Array.from(e.target.files ?? []).slice(0, 5));
                }}
              />
              <label
                htmlFor="fileElem"
                id="upload-btn"
                className="btn fw-semibold"
              >
                Buscar Archivos
              </label>
            </div>
            <ul id="fileList" className="d-flex flex-column gap-2">
              {adjuntos &&
                adjuntos.map((file) => (
                  <li className="w-100 bg-light border list-unstyled px-2 py-2 rounded-3">
                    {file.name}
                  </li>
                ))}
            </ul>
          </div>

          <div className="d-flex justify-content-around mb-5">
            <Link to="/home" className="btn btn-secondary">
              Cancelar
            </Link>
            <button type="submit" className="btn btn-success">
              Aceptar
            </button>
          </div>
        </form>
      </section>
    </Layout>
  );
};

export default Nuevo;
