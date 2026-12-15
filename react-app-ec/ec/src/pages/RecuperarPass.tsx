import { Link } from "react-router";
import LayoutAcceso from "../components/LayoutAcceso";

function RecuperarPass() {
  return (
    <LayoutAcceso
      titulo="¿Olvidaste tu contraseña?"
      descripcion="Tus requerimientos y comentarios siguen guardados en tu cuenta."
    >
      <h2 className="h3 mb-4">Recuperar contraseña</h2>
      <div className="alert alert-info" role="alert">
        La recuperación automática de contraseña todavía no está disponible.
        Contactá al administrador del sistema para restablecerla.
      </div>
      <Link to="/" className="btn acceso__boton w-100 mt-2">
        Volver a iniciar sesión
      </Link>
    </LayoutAcceso>
  );
}

export default RecuperarPass;
