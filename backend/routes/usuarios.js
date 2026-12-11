// Rotas de usuários: /api/usuarios
// Usada pela secretária para escolher paciente e médico ao agendar.
const express = require('express');
const Usuario = require('../models/Usuario');
const { auth, permitir } = require('../middleware/auth');

const router = express.Router();

// GET /api/usuarios?perfil=paciente|medico — secretária.
router.get('/', auth, permitir('secretaria'), async (req, res, next) => {
  try {
    const perfil = String(req.query.perfil || '').toLowerCase();
    if (!['paciente', 'medico'].includes(perfil)) {
      return res.status(400).json({ mensagem: 'Informe o perfil: paciente ou medico.' });
    }
    return res.status(200).json(await Usuario.listarPorPerfil(perfil));
  } catch (err) {
    return next(err);
  }
});

module.exports = router;
