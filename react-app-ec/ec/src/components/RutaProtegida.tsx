import { Navigate, Outlet } from "react-router";
import { useAuth } from "../utils/AuthContext";

const RutaProtegida = () => {
  const { isAuthenticated } = useAuth();
  return isAuthenticated ? <Outlet /> : <Navigate to="/" replace />;
};

export default RutaProtegida;
