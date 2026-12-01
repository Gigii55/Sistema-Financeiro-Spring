import { useEffect } from 'react';
import { restaurarAutenticacao } from './configs/axiosConfig';
import { BrowserRouter, Outlet, Route, Routes } from 'react-router-dom';
import Cadastro from './pages/Cadastro.jsx';
import Codigo from './pages/Codigo.jsx';
import EsqueceuSenha from './pages/EsqueceuSenha.jsx';
import Login from './pages/Login.jsx';
import Dashboard from './pages/Dashboard.jsx';
import AlterarSenha from './pages/AlterarSenha';
import Transacoes from './pages/Transacoes.jsx';
import RotaProtegida from './components/RotaProtegida';
import Categorias from './pages/Categorias.jsx';
import Carteiras from './pages/Carteiras.jsx';
import Perfil from './pages/Perfil.jsx';
import AstroChat from './components/AstroChat';
import PwaStatus from './components/PwaStatus';
import useAuth from './services/useAuth';

function PaginasAutenticadas() {
  const { usuario } = useAuth();

  return (
    <RotaProtegida>
      <Outlet />
      <AstroChat key={usuario?.id} />
    </RotaProtegida>
  );
}

function App() {
  useEffect(restaurarAutenticacao, []);

  return (
    <BrowserRouter>
    <PwaStatus />
    <Routes>
    <Route path="/" element={<Login />} />
    <Route path="/cadastro" element={<Cadastro />} />
    <Route path="/esqueceuSenha" element={<EsqueceuSenha />} />
    <Route path="/codigo" element={<Codigo />} />
    <Route element={<PaginasAutenticadas />}>
      <Route path="/dashboard" element={<Dashboard />} />
      <Route path="/app/perfil/senha" element={<AlterarSenha />} />
      <Route path="/transacoes" element={<Transacoes />} />
      <Route path="/categorias" element={<Categorias />} />
      <Route path="/carteiras" element={<Carteiras />} />
      <Route path="/perfil" element={<Perfil />} />
    </Route>
    </Routes>
    </BrowserRouter>
  )
}

export default App;
