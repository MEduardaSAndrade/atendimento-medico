// Middleware de autenticação e autorização — implementado na 2ª entrega (RN07 e RN08).
//
// auth:              lê "Authorization: Bearer <token>" e valida com jwt.verify (sem token/inválido → 401)
// permitir(...perfis): perfil fora da lista da rota → 403
//
// Nesta 1ª entrega as rotas ainda não são protegidas.

module.exports = {};
