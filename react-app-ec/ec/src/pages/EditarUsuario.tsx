import { useState, useEffect, type ChangeEvent, type FormEvent } from "react";
import { useNavigate, Link, useParams } from "react-router";
import { apiClient } from "../utils/apiClient";
import Swal from "sweetalert2";
import Layout from "../components/Layout";
import imagenPerfil from "../SERGI_fondo_blanco.jpeg";
import "./Home.css";
import "./EditarUsuario.css";
import { mensajeDeError } from "../utils/mensajeError";
import { validarPassword } from "../utils/validaciones";
import { CARGOS, DEPARTAMENTOS } from "../utils/constantes";

function EditarUsuario() {
  const navigate = useNavigate();
  const { id } = useParams();

  const [empleado, setEmpleado] = useState({
    nombre: "",
    apellido: "",
    email: "",
    password: "",
    userName: "",
    legajo: "",
    cargo: "",
    departamento: "",
  });

  const {
    nombre,
    apellido,
    email,
    password,
    userName,
    legajo,
    cargo,
    departamento,
  } = empleado;

  useEffect(() => {
    cargarEmpleado();
  }, []);

  const cargarEmpleado = async () => {
    try {
      const resultado = await apiClient.get(`/usuario-empresa/usuarios/${id}`);
      setEmpleado({ ...resultado.data.data, password: "" });
    } catch (error) {
      Swal.fire({
        icon: "error",
        title: "Error",
        text: mensajeDeError(error),
      });
    }
  };

  const onInputChange = (e: ChangeEvent<HTMLInputElement | HTMLSelectElement>) => {
    const { name, value } = e.target;
    setEmpleado((prevState) => ({
      ...prevState,
      [name]: value,
    }));
  };

  const onSubmit = async (e: FormEvent<HTMLFormElement>) => {
    e.preventDefault();

    const errorPassword = password ? validarPassword(password) : null;
    if (errorPassword) {
      Swal.fire({
        icon: "warning",
        title: "Contraseña insegura",
        text: errorPassword,
      });
      return;
    }

    try {
      await apiClient.put(`/usuario-empresa/usuarios/${id}`, {
        email,
        cargo,
        departamento,
        password,
      });

      Swal.fire({
        icon: "success",
        title: "Éxito",
        text: "¡Usuario modificado con éxito!",
      }).then(() => {
        navigate("/home");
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
          <div className="col-lg-4">
            <div className="panel-datos rounded-4 p-4 text-center">
              <img src={imagenPerfil} alt="Imagen de perfil" className="perfil__foto rounded-circle border mb-3" />
              <h2 className="h4 mb-4">{`${nombre} ${apellido}`}</h2>
              <dl className="row text-start mb-0">
                <dt className="col-5">Usuario</dt>
                <dd className="col-7 text-break">{userName}</dd>
                <dt className="col-5">Legajo</dt>
                <dd className="col-7 mb-0">{legajo}</dd>
              </dl>
            </div>
          </div>
          <div className="col-lg-8">
            <h1 className="h3 mb-4">Mi cuenta</h1>
            <form onSubmit={onSubmit} className="row">
              <div className="mb-3 col-12 col-md-6">
                <label htmlFor="email" className="form-label">
                  Correo electrónico
                </label>
                <input
                  type="email"
                  className="form-control"
                  id="email"
                  placeholder="Correo electrónico"
                  value={email}
                  onChange={onInputChange}
                  required
                  name="email"
                />
              </div>
              <div className="mb-3 col-12 col-md-6">
                <label htmlFor="password" className="form-label">
                  Nueva Contraseña
                </label>
                <input
                  type="password"
                  className="form-control"
                  id="password"
                  placeholder="Nueva contraseña"
                  value={password}
                  onChange={onInputChange}
                  name="password"
                />
              </div>
              <div className="mb-3 col-12 col-md-6">
                <label htmlFor="departamento" className="form-label">
                  Departamento
                </label>
                <select
                  name="departamento"
                  id="departamento"
                  className="form-select"
                  value={departamento}
                  onChange={onInputChange}
                >
                  <option value="">Seleccione un departamento</option>
                  {DEPARTAMENTOS.map(({ valor, etiqueta }) => (
                    <option value={valor} key={etiqueta}>
                      {etiqueta}
                    </option>
                  ))}
                </select>
              </div>
              <div className="mb-3 col-12 col-md-6">
                <label htmlFor="cargo" className="form-label">
                  Cargo
                </label>
                <select
                  name="cargo"
                  id="cargo"
                  className="form-select"
                  value={cargo}
                  onChange={onInputChange}
                >
                  <option value="">Seleccione un cargo</option>
                  {CARGOS.map(({ valor, etiqueta }) => (
                    <option value={valor} key={etiqueta}>
                      {etiqueta}
                    </option>
                  ))}
                </select>
              </div>
              <div className="col-12 d-flex justify-content-end gap-2 mt-3">
                <Link to="/home" className="btn btn-outline-secondary px-4">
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

export default EditarUsuario;
