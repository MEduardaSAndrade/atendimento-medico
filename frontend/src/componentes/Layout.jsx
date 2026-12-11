import { useNavigate } from 'react-router-dom';
import { FaHeartbeat, FaSignOutAlt, FaUserCircle } from 'react-icons/fa';
import { limparSessao, obterUsuario } from '../sessao';
import { ROTULO_PERFIL } from '../formato';
import './Layout.css';

/** Barra superior com o nome do usuário e o botão Sair (RF11). */
export default function Layout({ titulo, children }) {
  const navigate = useNavigate();
  const usuario = obterUsuario() || {};

  function sair() {
    limparSessao(); // apaga o token
    navigate('/login', { replace: true });
  }

  return (
    <div className="layout">
      <header className="topo">
        <div className="marca">
          <FaHeartbeat aria-hidden="true" />
          <span>Clínica · Atendimento Médico</span>
        </div>
        <div className="usuario-logado">
          <FaUserCircle aria-hidden="true" />
          <div>
            <strong>{usuario.nome}</strong>
            <small>{ROTULO_PERFIL[usuario.perfil]}</small>
          </div>
          <button type="button" className="botao-sair" onClick={sair}>
            <FaSignOutAlt aria-hidden="true" /> Sair
          </button>
        </div>
      </header>
      <main className="conteudo">
        <h1>{titulo}</h1>
        {children}
      </main>
    </div>
  );
}
