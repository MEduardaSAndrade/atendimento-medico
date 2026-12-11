import { useState } from 'react';
import { Navigate, useNavigate, useSearchParams } from 'react-router-dom';
import { FaEnvelope, FaLock, FaUserCircle } from 'react-icons/fa';
import api, { mensagemDeErro } from './api';
import { obterToken, obterUsuario, rotaDoPerfil, salvarSessao } from './sessao';
import './Login.css';

export default function Login() {
  const navigate = useNavigate();
  const [parametros] = useSearchParams();

  // Inputs controlados (useState)
  const [email, setEmail] = useState('');
  const [senha, setSenha] = useState('');
  const [lembrar, setLembrar] = useState(false);
  const [erro, setErro] = useState(
    parametros.get('expirada') ? 'Sua sessão terminou. Faça login novamente.' : ''
  );
  const [info, setInfo] = useState('');
  const [enviando, setEnviando] = useState(false);

  // Já logado? Vai direto para o painel.
  const usuarioAtual = obterUsuario();
  if (obterToken() && usuarioAtual) {
    return <Navigate to={rotaDoPerfil(usuarioAtual.perfil)} replace />;
  }

  async function entrar(evento) {
    evento.preventDefault(); // não recarrega a página
    setErro('');
    setInfo('');
    if (!email.trim() || !senha) {
      setErro('Preencha o e-mail e a senha.');
      return;
    }
    setEnviando(true);
    try {
      const { data } = await api.post('/auth/login', { email: email.trim(), senha });
      salvarSessao(data.token, data.usuario, lembrar);
      navigate(rotaDoPerfil(data.usuario.perfil), { replace: true });
    } catch (err) {
      setErro(mensagemDeErro(err));
    } finally {
      setEnviando(false);
    }
  }

  function esqueciSenha(evento) {
    evento.preventDefault();
    setErro('');
    setInfo('Para redefinir sua senha, procure a secretária da clínica.');
  }

  return (
    <div className="login-fundo">
      <form className="login-cartao" onSubmit={entrar} noValidate>
        <div className="login-avatar" aria-hidden="true">
          <FaUserCircle />
        </div>
        <h1>Clínica · Atendimento Médico</h1>

        <label className="login-campo">
          <FaEnvelope aria-hidden="true" />
          <input
            type="email"
            placeholder="E-mail"
            autoComplete="username"
            value={email}
            onChange={(e) => setEmail(e.target.value)}
            aria-label="E-mail"
          />
        </label>

        <label className="login-campo">
          <FaLock aria-hidden="true" />
          <input
            type="password"
            placeholder="Senha"
            autoComplete="current-password"
            value={senha}
            onChange={(e) => setSenha(e.target.value)}
            aria-label="Senha"
          />
        </label>

        <div className="login-opcoes">
          <label>
            <input type="checkbox" checked={lembrar} onChange={(e) => setLembrar(e.target.checked)} />
            Remember me
          </label>
          <a href="#" onClick={esqueciSenha}>Forgot Password?</a>
        </div>

        {erro && <p className="login-erro" role="alert">{erro}</p>}
        {info && <p className="login-info" role="status">{info}</p>}

        <button type="submit" className="login-botao" disabled={enviando}>
          {enviando ? 'ENTRANDO...' : 'LOGIN'}
        </button>
      </form>
    </div>
  );
}
