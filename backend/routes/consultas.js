// Rotas de consultas: /api/consultas
const express = require('express');
const Consulta = require('../models/Consulta');

const router = express.Router();

// POST /api/consultas — agenda uma consulta (RF02, RN02).
router.post('/', async (req, res, next) => {
  try {
    const { erros, dados } = await Consulta.validarNova(req.body);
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

// GET /api/consultas — lista todas as consultas com os nomes de paciente e médico (RF03).
router.get('/', async (req, res, next) => {
  try {
    const consultas = await Consulta.listar();
    return res.status(200).json(consultas);
  } catch (err) {
    return next(err);
  }
});

// Rotas da 2ª entrega (precisam do token para saber quem é o usuário):
// GET /api/consultas/medico, GET /api/consultas/minhas, PATCH /api/consultas/:id/atendimento

// PATCH /api/consultas/:id — altera status, observações e/ou data_hora (remarcar) (RF04).
router.patch('/:id', async (req, res, next) => {
  try {
    const id = Consulta.idValido(req.params.id);
    if (!id) {
      return res.status(400).json({ mensagem: 'O id da consulta deve ser um número inteiro.' });
    }

    const atual = await Consulta.buscarPorId(id);
    if (!atual) {
      return res.status(404).json({ mensagem: 'Consulta não encontrada.' });
    }

    const { erros, campos } = await Consulta.validarAlteracao(atual, req.body);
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
