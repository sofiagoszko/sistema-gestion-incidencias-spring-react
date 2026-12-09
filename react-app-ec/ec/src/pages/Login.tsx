import { useState, type FormEvent } from "react";
import { useNavigate, Link } from "react-router";
import "./Login.css";
import axios from "axios";
import { Eye, EyeOff } from "lucide-react";
import { apiClient, type RespuestaApi } from "../utils/apiClient";
import { useAuth } from "../utils/AuthContext";
import { mensajeDeError, mensajeDeRespuesta } from "../utils/mensajeError";

const CREDENCIALES_INVALIDAS = "Por favor, verifica tus credenciales y vuelve a intentarlo";
const STATUS_CREDENCIALES_INVALIDAS = [400, 401, 404];

function Login() {
  // Estado para los campos del formulario y el error
  const [usuario, setUsuario] = useState("");
  const [password, setPassword] = useState("");
  const [showPassword, setShowPassword] = useState(false);
  const [alertMessage, setAlertMessage] = useState("");
  const [alertType, setAlertType] = useState("");
  const [showAlert, setShowAlert] = useState(false);
  const navigate = useNavigate();
  const { login } = useAuth();

  const mostrarAlerta = (mensaje: string, tipo: "warning" | "danger") => {
    setAlertMessage(mensaje);
    setAlertType(tipo);
    setShowAlert(true);
  };

  const handleSubmit = async (e: FormEvent<HTMLFormElement>) => {
    e.preventDefault();
    try {
      const respuesta = await apiClient.post<RespuestaApi<string>>(
        "/usuario-empresa/credenciales",
        { userName: usuario, password }
      );
      if (login(respuesta.data.data)) {
        navigate("/home");
      } else {
        mostrarAlerta(mensajeDeRespuesta(500, null), "danger");
      }
    } catch (error) {
      if (axios.isAxiosError(error) && error.response && STATUS_CREDENCIALES_INVALIDAS.includes(error.response.status)) {
        mostrarAlerta(CREDENCIALES_INVALIDAS, "warning");
      } else {
        mostrarAlerta(mensajeDeError(error), "danger");
      }
    }
  };

  return (
    <main className="main__login">
      <div className="bg-white p-5 rounded-5 card__login">
        <h1 className="mb-4 text-center">Iniciar sesión</h1>
        <form onSubmit={handleSubmit} className="d-flex flex-column">
          {showAlert && alertMessage && (
            <div className={`alert alert-${alertType}`} role="alert">
              {alertMessage}
            </div>
          )}

          <div className="mb-3">
            <label htmlFor="usuario" className="form-label">
              Usuario
            </label>
            <input
              type="text"
              className="form-control rounded-3"
              id="usuario"
              value={usuario}
              onChange={(e) => setUsuario(e.target.value)}
              required
            />
          </div>
          <div className="mb-3">
            <label htmlFor="password" className="form-label">
              Password
            </label>
            <div className="input-group">
              <input
                type={showPassword ? "text" : "password"}
                className="form-control"
                id="password"
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                required
              />
              <button
                type="button"
                className="btn btn-outline-secondary"
                onClick={() => setShowPassword(!showPassword)}
              >
                {showPassword ? <EyeOff size={20} /> : <Eye size={20} />}
              </button>
            </div>
          </div>
          <div className="d-flex justify-content-evenly">
            <button className="btn btn-login-success text-white px-5 mt-3">
              Ingresar
            </button>
          </div>
        </form>
        <div className="mt-4">
          <Link to="/registro" className="text-muted small">
            Nuevo usuario
          </Link>
          <br />
          <Link to="/recuperar-contrasena" className="text-muted small">
            He olvidado mi contraseña
          </Link>
        </div>
      </div>
    </main>
  );
}

export default Login;
