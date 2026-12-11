// Guarda o token e os dados do usuário logado (RN10).
// "Remember me" marcado → localStorage (continua após fechar o navegador).
// Desmarcado → sessionStorage (some ao fechar a aba).
const CHAVE_TOKEN = 'token';
const CHAVE_USUARIO = 'usuario';

export function salvarSessao(token, usuario, lembrar) {
  limparSessao();
  const armazenamento = lembrar ? localStorage : sessionStorage;
  armazenamento.setItem(CHAVE_TOKEN, token);
  armazenamento.setItem(CHAVE_USUARIO, JSON.stringify(usuario));
}

export function obterToken() {
  return localStorage.getItem(CHAVE_TOKEN) || sessionStorage.getItem(CHAVE_TOKEN);
}

export function obterUsuario() {
  const texto = localStorage.getItem(CHAVE_USUARIO) || sessionStorage.getItem(CHAVE_USUARIO);
  try {
    return texto ? JSON.parse(texto) : null;
  } catch {
    return null;
  }
}

export function limparSessao() {
  [localStorage, sessionStorage].forEach((s) => {
    s.removeItem(CHAVE_TOKEN);
    s.removeItem(CHAVE_USUARIO);
  });
}

/** Página inicial de cada perfil (RF07). */
export function rotaDoPerfil(perfil) {
  return { secretaria: '/secretaria', medico: '/medico', paciente: '/paciente' }[perfil] || '/login';
}
