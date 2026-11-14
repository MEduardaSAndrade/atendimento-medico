// Rotas de autenticação: /api/auth
const express = require('express');
const Usuario = require('../models/Usuario');

const router = express.Router();

// POST /api/auth/register — cadastra um usuário (RF01, RN01).
// 1ª entrega: rota aberta. 2ª entrega: protegida (secretária cadastra pacientes).
router.post('/register', async (req, res, next) => {
  try {
    const { erros, dados } = Usuario.validar(req.body);
    if (erros.length > 0) {
      return res.status(400).json({ mensagem: 'Dados inválidos.', erros });
    }

    if (await Usuario.buscarPorEmail(dados.email)) {
      return res.status(400).json({ mensagem: 'Este e-mail já está cadastrado.' });
    }

    const usuario = await Usuario.criar(dados);
    return res.status(201).json({ mensagem: 'Usuário cadastrado com sucesso.', usuario });
  } catch (err) {
    // Proteção extra contra corrida: o UNIQUE do banco também barra duplicados.
    if (err.code === 'ER_DUP_ENTRY') {
      const campo = /cpf/i.test(err.message) ? 'CPF' : 'e-mail';
      return res.status(400).json({ mensagem: `Este ${campo} já está cadastrado.` });
    }
    return next(err);
  }
});

// POST /api/auth/login — 2ª entrega (RF05, RN05, RN06).

module.exports = router;
