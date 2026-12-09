import {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useMemo,
  useState,
  type ReactNode,
} from "react";
import { useNavigate } from "react-router";
import { registrarSesionExpirada } from "./apiClient";
import { borrarSesion, guardarToken, leerSesion, type Sesion } from "./sesion";

interface AuthContextValue {
  isAuthenticated: boolean;
  usuarioId: number | null;
  userName: string | null;
  login: (token: string) => boolean;
  logout: () => void;
}

const AuthContext = createContext<AuthContextValue | undefined>(undefined);

function sesionInicial(): Sesion | null {
  const sesion = leerSesion();
  if (!sesion) {
    borrarSesion();
  }
  return sesion;
}

export const AuthProvider = ({ children }: { children: ReactNode }) => {
  const [sesion, setSesion] = useState<Sesion | null>(sesionInicial);
  const navigate = useNavigate();

  const logout = useCallback(() => {
    borrarSesion();
    setSesion(null);
    navigate("/");
  }, [navigate]);

  const login = useCallback((token: string) => {
    guardarToken(token);
    const nuevaSesion = leerSesion();
    if (!nuevaSesion) {
      borrarSesion();
    }
    setSesion(nuevaSesion);
    return nuevaSesion !== null;
  }, []);

  useEffect(() => {
    registrarSesionExpirada(logout);
  }, [logout]);

  const valor = useMemo(
    () => ({
      isAuthenticated: sesion !== null,
      usuarioId: sesion?.usuarioId ?? null,
      userName: sesion?.userName ?? null,
      login,
      logout,
    }),
    [sesion, login, logout]
  );

  return <AuthContext.Provider value={valor}>{children}</AuthContext.Provider>;
};

export const useAuth = () => {
  const context = useContext(AuthContext);
  if (context === undefined) {
    throw new Error("useAuth must be used within an AuthProvider");
  }
  return context;
};
