import { useState, useEffect, FormEvent } from "react";
import { useNavigate, Link } from "react-router";
import Layout from "../../components/Layout";
import "./Nuevo.css"; // Importa los estilos CSS
import axios from "axios";
import { toast } from "react-toastify";
import { TipoRequerimiento } from "../../types/TipoRequerimiento";
import { Categoria } from "../../types/Categoria";
import { Usuario } from "../../types/Usuario";

const Nuevo = () => {
  const authToken = localStorage.getItem("authToken") || "";
  const userId = localStorage.getItem("userId") || "";
  const navigate = useNavigate();
  const [tipos, setTipos] = useState<TipoRequerimiento[]>([]);
  const [tipo, setTipo] = useState<number>();
  const [categoriasSeleccionables, setCategoriasSeleccionables] = useState<Categoria[]>();
  const [usuarios, setUsuarios] = useState<Usuario[]>();
  const [destinatario, setDestinatario] = useState(0);
  const [prioridad, setPrioridad] = useState("");
  const [asunto, setAsunto] = useState("");
  const [descripcion, setDescripcion] = useState("");
  const [categoria, setCategoria] = useState<string>();
  const [adjuntos, setAdjuntos] = useState<File[]>();

  useEffect(() => {
    if (authToken) {
      axios
        .get(`${import.meta.env.VITE_API_URL}/tipo-requerimiento/tipos`, {
          headers: {
            Authorization: `Bearer ${authToken}`,
          },
        })
        .then((res) => {
          setTipos(res.data);
        });
    }
    axios
      .get(`${import.meta.env.VITE_API_URL}/usuario-empresa/usuarios`, {
        headers: {
          Authorization: `Bearer ${authToken}`,
        },
      })
      .then((res) => {
        setUsuarios(res.data.data);
      });
  }, []);
  const handleSubmit = (e: FormEvent<HTMLFormElement>) => {
    e.preventDefault();

    const tipoSeleccionado = tipos.find((tipoSel) => tipoSel.id == tipo);
    console.log(tipoSeleccionado);
    const codigoGenerado = `${
      tipoSeleccionado?.codigo
    }_${new Date().getFullYear()}_${Math.floor(
      1000000000 + Math.random() * 9000000000
    )}`;
    const formData = new FormData();
    formData.append(
      "datos",
      new Blob(
        [
          JSON.stringify({
            estado: destinatario ? "Asignado" : "Abierto",
            prioridad,
            fechaHora: new Date().toISOString().split(".")[0],
            asunto,
            descripcion,
            codigo: codigoGenerado,
            categoriaTipo: categoria,
            tipoRequerimiento: tipo,
            usuarioEmisor: userId,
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

    fetch(`${import.meta.env.VITE_API_URL}/requerimiento/nuevo`, {
      method: "POST",
      headers: {
        Authorization: `Bearer ${authToken}`,
      },
      body: formData,
    }).then(() => {
      toast("Requerimiento creado con exito");
      setTimeout(() => navigate("/home"), 3000);
    });
  };
  return (
    <Layout>
      <section className="content-placeholder bg-white rounded-4 align-self-center flex-grow-1 mb-5">
        <h1 className="text-center mt-3">Alta nuevo requerimiento</h1>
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
                  let tipoSeleccionado = tipos.find(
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
