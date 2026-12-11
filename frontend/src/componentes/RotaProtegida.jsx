import { Navigate } from 'react-router-dom';
import { obterToken, obterUsuario, rotaDoPerfil } from '../sessao';

/**
 * Só mostra a tela se houver token e o perfil logado estiver na lista (RF07).
 * Sem login → /login. Perfil errado → painel do próprio perfil.
 * (A proteção de verdade é o middleware do backend; isto evita telas indevidas.)
 */
export default function RotaProtegida({ perfis, children }) {
  const token = obterToken();
  const usuario = obterUsuario();

  if (!token || !usuario) {
    return <Navigate to="/login" replace />;
  }
  if (!perfis.includes(usuario.perfil)) {
    return <Navigate to={rotaDoPerfil(usuario.perfil)} replace />;
  }
  return children;
}
