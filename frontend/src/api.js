// Cliente axios da API. O endereço vem do .env (VITE_API_URL — RNF03).
import axios from 'axios';
import { obterToken, limparSessao } from './sessao';

const api = axios.create({
  baseURL: import.meta.env.VITE_API_URL || 'http://localhost:5000/api',
});

// Envia o token em toda requisição (RN10): Authorization: Bearer <token>
api.interceptors.request.use((config) => {
  const token = obterToken();
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

// Se a API responder 401 (sem token, inválido ou expirado), volta ao login (RN10).
api.interceptors.response.use(
  (resposta) => resposta,
  (erro) => {
    const ehLogin = erro.config && erro.config.url === '/auth/login';
    if (erro.response && erro.response.status === 401 && !ehLogin) {
      limparSessao();
      window.location.assign('/login?expirada=1');
    }
    return Promise.reject(erro);
  }
);

/** Converte um erro do axios em mensagem em português para mostrar na tela (RNF04). */
export function mensagemDeErro(erro) {
  if (!erro.response) {
    return 'Não foi possível conectar à API. Verifique se o backend está rodando.';
  }
  const { mensagem, erros } = erro.response.data || {};
  if (Array.isArray(erros) && erros.length > 0) {
    return erros.join(' ');
  }
  return mensagem || 'Ocorreu um erro. Tente novamente.';
}

export default api;
