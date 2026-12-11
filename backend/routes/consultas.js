// Rotas de consultas: /api/consultas
// Todas exigem login (auth) e o perfil certo (permitir) — matriz da seção 3.1.
const express = require('express');
const Consulta = require('../models/Consulta');
const { auth, permitir } = require('../middleware/auth');

const router = express.Router();

// Todas as rotas deste arquivo exigem token (RN07, RN08).
router.use(auth);

// POST /api/consultas — secretária agenda uma consulta (RF02, RF08, RN02).
router.post('/', permitir('secretaria'), async (req, res, next) => {
  try {
    const { erros, dados } = await Consulta.validarNova({ ...req.body, status: 'agendada' });
    if (erros.length > 0) {
      return res.status(400).json({ mensagem: 'Dados inválidos.', erros });
    }

    const consulta = await Consulta.criar(dados);
    return res.status(201).json({ mensagem: 'Consulta agendada com sucesso.', consulta });
  } catch (err) {
    if (err.code === 'ER_DUP_ENTRY') {
      return res.status(400).json({ mensagem: 'Este médico já tem uma consulta marcada nesse horário.' });
    }
    return next(err);
  }
});

// GET /api/consultas — secretária vê todas, com nomes de paciente e médico (RF03).
router.get('/', permitir('secretaria'), async (req, res, next) => {
  try {
    return res.status(200).json(await Consulta.listar());
  } catch (err) {
    return next(err);
  }
});

// GET /api/consultas/medico — agenda do médico logado (RF09, RN09).
router.get('/medico', permitir('medico'), async (req, res, next) => {
  try {
    return res.status(200).json(await Consulta.listarPorMedico(req.usuario.id));
  } catch (err) {
    return next(err);
  }
});

// GET /api/consultas/minhas — consultas do paciente logado (RF10, RN09).
router.get('/minhas', permitir('paciente'), async (req, res, next) => {
  try {
    return res.status(200).json(await Consulta.listarPorPaciente(req.usuario.id));
  } catch (err) {
    return next(err);
  }
});

// PATCH /api/consultas/:id/atendimento — o médico da consulta registra o atendimento (RF09, RN09).
router.patch('/:id/atendimento', permitir('medico'), async (req, res, next) => {
  try {
    const id = Consulta.idValido(req.params.id);
    if (!id) {
      return res.status(400).json({ mensagem: 'O id da consulta deve ser um número inteiro.' });
    }

    const consulta = await Consulta.buscarPorId(id);
    if (!consulta) {
      return res.status(404).json({ mensagem: 'Consulta não encontrada.' });
    }

    const observacoes = req.body && req.body.observacoes;
    const problema = Consulta.validarAtendimento(consulta, req.usuario.id, observacoes);
    if (problema) {
      return res.status(problema.status).json({ mensagem: problema.mensagem });
    }

    const atualizada = await Consulta.alterar(id, {
      status: 'realizada',
      observacoes: observacoes.trim(),
    });
    return res.status(200).json({ mensagem: 'Atendimento registrado com sucesso.', consulta: atualizada });
  } catch (err) {
    return next(err);
  }
});

// PATCH /api/consultas/:id — secretária remarca (data_hora) ou cancela (status) (RF04, RF08).
router.patch('/:id', permitir('secretaria'), async (req, res, next) => {
  try {
    const id = Consulta.idValido(req.params.id);
    if (!id) {
      return res.status(400).json({ mensagem: 'O id da consulta deve ser um número inteiro.' });
    }

    const atual = await Consulta.buscarPorId(id);
    if (!atual) {
      return res.status(404).json({ mensagem: 'Consulta não encontrada.' });
    }

    const corpo = req.body || {};
    // Registrar atendimento é exclusivo do médico (matriz 3.1).
    if (corpo.observacoes !== undefined || String(corpo.status || '').toLowerCase() === 'realizada') {
      return res.status(403).json({ mensagem: 'Só o médico da consulta pode registrar o atendimento.' });
    }
    if (atual.status !== 'agendada') {
      return res.status(400).json({
        mensagem: `Esta consulta já está ${atual.status} e não pode ser remarcada nem cancelada.`,
      });
    }

    const { erros, campos } = await Consulta.validarAlteracao(atual, corpo);
    if (erros.length > 0) {
      return res.status(400).json({ mensagem: 'Dados inválidos.', erros });
    }

    const consulta = await Consulta.alterar(id, campos);
    return res.status(200).json({ mensagem: 'Consulta atualizada com sucesso.', consulta });
  } catch (err) {
    if (err.code === 'ER_DUP_ENTRY') {
      return res.status(400).json({ mensagem: 'Este médico já tem uma consulta marcada nesse horário.' });
    }
    return next(err);
  }
});

module.exports = router;
