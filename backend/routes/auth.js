// Rotas de autenticação: /api/auth
const express = require('express');
const jwt = require('jsonwebtoken');
const Usuario = require('../models/Usuario');
const { auth, permitir } = require('../middleware/auth');

const router = express.Router();

// POST /api/auth/login — qualquer pessoa (RF05, RN05, RN06).
router.post('/login', async (req, res, next) => {
  try {
    const { email, senha } = req.body || {};
    if (!email || !senha) {
      return res.status(400).json({ mensagem: 'Informe o e-mail e a senha.' });
    }

    const usuario = await Usuario.autenticar(email, senha);
    if (!usuario) {
      // Mensagem genérica: não revela se o e-mail existe (RN05).
      return res.status(401).json({ mensagem: 'E-mail ou senha inválidos' });
    }

    const token = jwt.sign(
      { id: usuario.id, perfil: usuario.perfil },
      process.env.JWT_SECRET,
      { expiresIn: '1d' }
    );
    return res.status(200).json({
      mensagem: 'Login realizado com sucesso.',
      token,
      usuario: { id: usuario.id, nome: usuario.nome, email: usuario.email, perfil: usuario.perfil },
    });
  } catch (err) {
    return next(err);
  }
});

// GET /api/auth/me — dados do usuário logado (o frontend usa para conferir o token).
router.get('/me', auth, async (req, res, next) => {
  try {
    const usuario = await Usuario.buscarPorId(req.usuario.id);
    if (!usuario) {
      return res.status(401).json({ mensagem: 'Usuário não encontrado. Faça login novamente.' });
    }
    return res.status(200).json(usuario);
  } catch (err) {
    return next(err);
  }
});

// POST /api/auth/register — a secretária cadastra pacientes (RF01, RF08, RN01, RN04).
router.post('/register', auth, permitir('secretaria'), async (req, res, next) => {
  try {
    const perfil = String((req.body && req.body.perfil) || 'paciente').trim().toLowerCase();
    if (perfil !== 'paciente') {
      return res.status(403).json({ mensagem: 'A secretária só pode cadastrar pacientes.' });
    }

    const { erros, dados } = Usuario.validar({ ...req.body, perfil });
    if (erros.length > 0) {
      return res.status(400).json({ mensagem: 'Dados inválidos.', erros });
    }

    if (await Usuario.buscarPorEmail(dados.email)) {
      return res.status(400).json({ mensagem: 'Este e-mail já está cadastrado.' });
    }

    const usuario = await Usuario.criar(dados); // a senha vira hash bcrypt aqui
    return res.status(201).json({ mensagem: 'Paciente cadastrado com sucesso.', usuario });
  } catch (err) {
    // Proteção extra contra corrida: o UNIQUE do banco também barra duplicados.
    if (err.code === 'ER_DUP_ENTRY') {
      const campo = /cpf/i.test(err.message) ? 'CPF' : 'e-mail';
      return res.status(400).json({ mensagem: `Este ${campo} já está cadastrado.` });
    }
    return next(err);
  }
});

module.exports = router;
