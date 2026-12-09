import { BrowserRouter as Router, Routes, Route } from "react-router";
import Home from "./pages/Home";
import EditarUsuario from "./pages/EditarUsuario.js";
import Login from "./pages/Login";
import Registro from "./pages/Registro";
import RecuperarPass from "./pages/RecuperarPass";
import NuevoRequerimiento from "./pages/Requerimiento/Nuevo";
import MisAsignaciones from "./pages/Requerimiento/MisAsignaciones";
import MisSolicitudes from "./pages/Requerimiento/MisSolicitudes";
import Solicitudes from "./pages/Requerimiento/Solicitudes";
import EditarRequerimiento from "./pages/Requerimiento/EditarRequerimiento.js";
import RutaProtegida from "./components/RutaProtegida";
import { AuthProvider } from "./utils/AuthContext";
function App() {
  return (
      <Router>
        <AuthProvider>
        <Routes>
          <Route path="/" element={<Login />} />
          <Route path="/registro" element={<Registro />} />
          <Route path="/recuperar-contrasena" element={<RecuperarPass />} />
          <Route element={<RutaProtegida />}>
            <Route path="/home" element={<Home />} />
            <Route path="/usuario/:id" element={<EditarUsuario />}/>
            <Route path="/requerimiento/nuevo" element={<NuevoRequerimiento />} />
            <Route
              path="/requerimiento/mis-asignaciones"
              element={<MisAsignaciones />}
            />
            <Route
              path="/requerimiento/mis-solicitudes"
              element={<MisSolicitudes />}
            />
            <Route path="/requerimiento/solicitudes" element={<Solicitudes />} />
            <Route path="/requerimiento/editar/:id" element={<EditarRequerimiento />}/>
          </Route>
        </Routes>
        </AuthProvider>
      </Router>
    
  );
}

export default App;
