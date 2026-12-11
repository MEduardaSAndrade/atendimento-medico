// Middlewares de autenticação (RN07) e autorização (RN08).
const jwt = require('jsonwebtoken');

/**
 * auth — exige "Authorization: Bearer <token>" válido.
 * Sem token, token inválido ou expirado → 401.
 * Se o token for válido, guarda { id, perfil } em req.usuario para as próximas etapas.
 */
function auth(req, res, next) {
  const cabecalho = req.headers.authorization || '';
  const [tipo, token] = cabecalho.split(' ');

  if (tipo !== 'Bearer' || !token) {
    return res.status(401).json({ mensagem: 'Acesso negado. Faça login para continuar.' });
  }

  try {
    const { id, perfil } = jwt.verify(token, process.env.JWT_SECRET);
    req.usuario = { id, perfil };
    return next();
  } catch (err) {
    const mensagem = err.name === 'TokenExpiredError'
      ? 'Sua sessão expirou. Faça login novamente.'
      : 'Token inválido. Faça login novamente.';
    return res.status(401).json({ mensagem });
  }
}

/**
 * permitir(...perfis) — só deixa passar os perfis da lista.
 * Deve vir depois de auth. Perfil fora da lista → 403.
 *   router.post('/', auth, permitir('secretaria'), criarConsulta);
 */
function permitir(...perfis) {
  return (req, res, next) => {
    if (!req.usuario || !perfis.includes(req.usuario.perfil)) {
      return res.status(403).json({ mensagem: 'Você não tem permissão para esta ação.' });
    }
    return next();
  };
}

module.exports = { auth, permitir };
