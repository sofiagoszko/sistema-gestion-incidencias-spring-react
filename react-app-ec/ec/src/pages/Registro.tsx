import { useState, type FormEvent } from "react";
import { useNavigate, Link } from "react-router";
import LayoutAcceso from "../components/LayoutAcceso";
import SelectOpciones from "../components/SelectOpciones";
import Swal from "sweetalert2";
import axios from "axios";
import { apiClient } from "../utils/apiClient";
import { mensajeDeError } from "../utils/mensajeError";
import { validarLegajo, validarPassword } from "../utils/validaciones";
import { CARGOS, DEPARTAMENTOS } from "../utils/constantes";

function Registro() {
  // Estado para los campos del formulario y el error
  const [nombre, setNombre] = useState("");
  const [apellido, setApellido] = useState("");
  const [email, setEmail] = useState("");
  const [legajo, setLegajo] = useState("");
  const [departamento, setDepartamento] = useState("");
  const [cargo, setCargo] = useState("");
  const [usuario, setUsuario] = useState("");
  const [password, setPassword] = useState("");
  const [alertMessage, setAlertMessage] = useState("");
  const [alertType, setAlertType] = useState("");
  const [showAlert, setShowAlert] = useState(false);
  const [enviando, setEnviando] = useState(false);
  const navigate = useNavigate();

  // Maneja el envío del formulario
  const mostrarAlerta = (mensaje: string, tipo: "warning" | "danger") => {
    setAlertMessage(mensaje);
    setAlertType(tipo);
    setShowAlert(true);
  };

  const handleSubmit = async (e: FormEvent<HTMLFormElement>) => {
    e.preventDefault();
    setShowAlert(false);

    const errorValidacion = validarLegajo(legajo) ?? validarPassword(password);
    if (errorValidacion) {
      mostrarAlerta(errorValidacion, "warning");
      return;
    }

    setEnviando(true);
    try {
      await apiClient.post("/usuario-empresa/registracion", {
        nombre,
        apellido,
        email,
        password,
        userName: usuario,
        legajo,
        cargo,
        departamento,
      });
    } catch (error) {
      const esErrorDelServidor = !axios.isAxiosError(error) || !error.response || error.response.status >= 500;
      mostrarAlerta(mensajeDeError(error), esErrorDelServidor ? "danger" : "warning");
      return;
    } finally {
      setEnviando(false);
    }

    Swal.fire({
      icon: "success",
      title: "Éxito",
      text: "¡Usuario creado con éxito!",
    });
    navigate("/");
  };

  return (
    <LayoutAcceso
      ancho
      titulo="Sumate a tu equipo."
      descripcion="Con tu cuenta podés crear requerimientos, recibir asignaciones y comentar cada avance."
    >
      <h2 className="h3 mb-4">Crear una cuenta</h2>

      {showAlert && alertMessage && (
        <div className={`alert alert-${alertType}`} role="alert">
          {alertMessage}
        </div>
      )}

      <form onSubmit={handleSubmit} className="row">
        <div className="mb-3 col-12 col-md-6">
          <label htmlFor="nombre" className="form-label">
            Nombre <span className="text-danger">*</span>
          </label>
          <input
            type="text"
            className="form-control"
            id="nombre"
            placeholder="Nombre"
            value={nombre}
            onChange={(e) => setNombre(e.target.value)}
            required
          />
        </div>
        <div className="mb-3 col-12 col-md-6">
          <label htmlFor="apellido" className="form-label">
            Apellido <span className="text-danger">*</span>
          </label>
          <input
            type="text"
            className="form-control"
            id="apellido"
            placeholder="Apellido"
            value={apellido}
            onChange={(e) => setApellido(e.target.value)}
            required
          />
        </div>
        <div className="mb-3 col-12 col-md-6">
          <label htmlFor="email" className="form-label">
            Correo electrónico <span className="text-danger">*</span>
          </label>
          <input
            type="email"
            className="form-control"
            id="email"
            placeholder="Correo electrónico"
            value={email}
            onChange={(e) => setEmail(e.target.value)}
            required
          />
        </div>
        <div className="mb-3 col-12 col-md-6">
          <label htmlFor="legajo" className="form-label">
            Legajo <span className="text-danger">*</span>
          </label>
          <input
            type="number"
            className="form-control"
            id="legajo"
            value={legajo}
            onChange={(e) => setLegajo(e.target.value)}
            required
          />
        </div>
        <SelectOpciones
          id="departamento"
          etiqueta="Departamento"
          textoVacio="Seleccione un departamento"
          opciones={DEPARTAMENTOS}
          valor={departamento}
          onCambiar={setDepartamento}
          requerido
        />
        <SelectOpciones
          id="cargo"
          etiqueta="Cargo"
          textoVacio="Seleccione un cargo"
          opciones={CARGOS}
          valor={cargo}
          onCambiar={setCargo}
          requerido
        />
        <div className="mb-3 col-12 col-md-6">
          <label htmlFor="usuario" className="form-label">
            Usuario <span className="text-danger">*</span>
          </label>
          <input
            type="text"
            className="form-control"
            id="usuario"
            placeholder="Usuario"
            value={usuario}
            onChange={(e) => setUsuario(e.target.value)}
            required
          />
        </div>
        <div className="mb-3 col-12 col-md-6">
          <label htmlFor="password" className="form-label">
            Contraseña <span className="text-danger">*</span>
          </label>
          <input
            type="password"
            className="form-control"
            id="password"
            placeholder="Contraseña"
            value={password}
            onChange={(e) => setPassword(e.target.value)}
            required
          />
        </div>
        <div className="col-12">
          <button className="btn acceso__boton w-100 mt-2" disabled={enviando}>Registrarme</button>
        </div>
      </form>
      <p className="mt-4 mb-0 small">
        ¿Ya tenés cuenta? <Link to="/">Iniciá sesión</Link>
      </p>
    </LayoutAcceso>
  );
}

export default Registro;
