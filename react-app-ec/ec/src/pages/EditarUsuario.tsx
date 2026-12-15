import { useState, type FormEvent } from "react";
import { useNavigate, Link, useParams } from "react-router";
import { apiClient } from "../utils/apiClient";
import { useAuth } from "../utils/AuthContext";
import Swal from "sweetalert2";
import Layout from "../components/Layout";
import SelectOpciones from "../components/SelectOpciones";
import { useUsuario } from "../hooks/useUsuario";
import type { Usuario } from "../types/Usuario";
import imagenPerfil from "../SERGI_fondo_blanco.jpeg";
import "./Home.css";
import "./EditarUsuario.css";
import { mensajeDeError } from "../utils/mensajeError";
import { validarPassword } from "../utils/validaciones";
import { CARGOS, DEPARTAMENTOS } from "../utils/constantes";

const FormularioUsuario = ({ usuario }: { usuario: Usuario }) => {
  const navigate = useNavigate();
  const { logout } = useAuth();
  const [email, setEmail] = useState(usuario.email);
  const [cargo, setCargo] = useState(usuario.cargo);
  const [departamento, setDepartamento] = useState(usuario.departamento);
  const [password, setPassword] = useState("");
  const [passwordActual, setPasswordActual] = useState("");
  const [enviando, setEnviando] = useState(false);

  const requierePasswordActual = password !== "" || email !== usuario.email;

  const onSubmit = async (e: FormEvent<HTMLFormElement>) => {
    e.preventDefault();

    const errorPassword = password ? validarPassword(password) : null;
    if (errorPassword) {
      Swal.fire({ icon: "warning", title: "Contraseña insegura", text: errorPassword });
      return;
    }

    setEnviando(true);
    try {
      await apiClient.put(`/usuario-empresa/usuarios/${usuario.id}`, {
        email,
        cargo,
        departamento,
        password,
        passwordActual: requierePasswordActual ? passwordActual : undefined,
      });
    } catch (error) {
      setEnviando(false);
      Swal.fire({ icon: "error", title: "Error", text: mensajeDeError(error) });
      return;
    }

    await Swal.fire({
      icon: "success",
      title: "Éxito",
      text: password
        ? "¡Contraseña modificada con éxito! Iniciá sesión nuevamente."
        : "¡Usuario modificado con éxito!",
    });
    if (password) {
      logout();
    } else {
      navigate("/home");
    }
  };

  return (
    <div className="row g-5">
      <div className="col-lg-4">
        <div className="panel-datos rounded-4 p-4 text-center">
          <img src={imagenPerfil} alt="Imagen de perfil" className="perfil__foto rounded-circle border mb-3" />
          <h2 className="h4 mb-4">{`${usuario.nombre} ${usuario.apellido}`}</h2>
          <dl className="row text-start mb-0">
            <dt className="col-5">Usuario</dt>
            <dd className="col-7 text-break">{usuario.userName}</dd>
            <dt className="col-5">Legajo</dt>
            <dd className="col-7 mb-0">{usuario.legajo}</dd>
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
              onChange={(e) => setEmail(e.target.value)}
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
              onChange={(e) => setPassword(e.target.value)}
              name="password"
            />
          </div>
          <SelectOpciones
            id="departamento"
            etiqueta="Departamento"
            textoVacio="Seleccione un departamento"
            opciones={DEPARTAMENTOS}
            valor={departamento}
            onCambiar={setDepartamento}
          />
          <SelectOpciones
            id="cargo"
            etiqueta="Cargo"
            textoVacio="Seleccione un cargo"
            opciones={CARGOS}
            valor={cargo}
            onCambiar={setCargo}
          />
          {requierePasswordActual && (
            <div className="mb-3 col-12">
              <label htmlFor="passwordActual" className="form-label">
                Contraseña actual
              </label>
              <input
                type="password"
                className="form-control"
                id="passwordActual"
                placeholder="Necesaria para cambiar el correo o la contraseña"
                autoComplete="current-password"
                value={passwordActual}
                onChange={(e) => setPasswordActual(e.target.value)}
                required
              />
            </div>
          )}
          <div className="col-12 d-flex justify-content-end gap-2 mt-3">
            <Link to="/home" className="btn btn-outline-secondary px-4">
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

function EditarUsuario() {
  const { id = "" } = useParams();
  const { usuario, error } = useUsuario(id);

  return (
    <Layout>
      <section className="content-placeholder bg-white rounded-4 align-self-center flex-grow-1 mb-5 p-5">
        {error && (
          <div className="alert alert-danger" role="alert">
            {error}
          </div>
        )}
        {usuario && <FormularioUsuario key={usuario.id} usuario={usuario} />}
      </section>
    </Layout>
  );
}

export default EditarUsuario;
