import { Navigate } from 'react-router-dom';
import useAuth from '../services/useAuth';

function RotaProtegida({ children }) {
  const { usuario, pronta } = useAuth();

  if (!pronta) return <p role="status">Verificando autenticação…</p>;

  if (!usuario) {
    return <Navigate to="/" replace />;
  }

  return children;
}

export default RotaProtegida;
