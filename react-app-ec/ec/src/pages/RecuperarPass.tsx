import { Link } from "react-router";
import "./RecuperarPass.css";

function RecuperarPass() {
  return (
    <main className="main__recuperar-pass">
      <div className="bg-white p-5 rounded-5 card__recuperar-pass">
        <h1 className="mb-4 text-center fw-normal">Recuperar contraseña</h1>
        <div className="alert alert-info" role="alert">
          La recuperación automática de contraseña todavía no está disponible.
          Contactá al administrador del sistema para restablecerla.
        </div>
        <div className="d-flex justify-content-evenly">
          <Link
            to="/"
            className="btn btn-login-success text-white align-self-center px-5 mt-3"
          >
            Volver
          </Link>
        </div>
      </div>
    </main>
  );
}

export default RecuperarPass;
