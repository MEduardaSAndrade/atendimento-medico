// Model de consultas: funções de acesso à tabela `consultas`.
// Todo SQL usa parâmetros (?) — nunca concatenação de texto (RNF02).
const pool = require('../db');
const Usuario = require('./Usuario');

const STATUS = ['agendada', 'realizada', 'cancelada'];

// SELECT com JOIN para trazer os nomes do paciente e do médico (RF03).
const SELECT_COM_NOMES = `
  SELECT c.id, c.paciente_id, p.nome AS paciente_nome,
         c.medico_id, m.nome AS medico_nome, m.especialidade AS medico_especialidade,
         c.data_hora, c.status, c.observacoes, c.criado_em, c.atualizado_em
    FROM consultas c
    JOIN usuarios p ON p.id = c.paciente_id
    JOIN usuarios m ON m.id = c.medico_id`;

/**
 * Converte "2026-11-20 09:00", "2026-11-20T09:00" ou "2026-11-20 09:00:00"
 * para o formato DATETIME do MySQL ("2026-11-20 09:00:00"). Devolve null se for inválida.
 */
function normalizarDataHora(valor) {
  if (typeof valor !== 'string') return null;
  const m = valor.trim().match(/^(\d{4})-(\d{2})-(\d{2})[ T](\d{2}):(\d{2})(?::(\d{2}))?$/);
  if (!m) return null;
  const [, ano, mes, dia, hora, min, seg = '00'] = m;
  const d = new Date(Date.UTC(+ano, +mes - 1, +dia, +hora, +min, +seg));
  const valida =
    d.getUTCFullYear() === +ano && d.getUTCMonth() === +mes - 1 && d.getUTCDate() === +dia &&
    d.getUTCHours() === +hora && d.getUTCMinutes() === +min && d.getUTCSeconds() === +seg;
  return valida ? `${ano}-${mes}-${dia} ${hora}:${min}:${seg}` : null;
}

/** Data e hora atuais no formato DATETIME, no fuso do servidor (para comparar com data_hora). */
function agora() {
  const d = new Date();
  const p = (n) => String(n).padStart(2, '0');
  return `${d.getFullYear()}-${p(d.getMonth() + 1)}-${p(d.getDate())} `
    + `${p(d.getHours())}:${p(d.getMinutes())}:${p(d.getSeconds())}`;
}

function idValido(valor) {
  const n = Number(valor);
  return Number.isInteger(n) && n > 0 ? n : null;
}

/** Confere se o usuário existe e tem o perfil esperado (RN02). */
async function conferirPerfil(id, perfilEsperado, rotulo, erros) {
  const usuario = await Usuario.buscarPorId(id);
  if (!usuario) {
    erros.push(`${rotulo} com id ${id} não encontrado.`);
  } else if (usuario.perfil !== perfilEsperado) {
    erros.push(`O usuário ${id} não tem o perfil ${perfilEsperado}.`);
  }
}

/** Verifica se o médico já tem outra consulta no mesmo horário (RN02). */
async function horarioOcupado(medicoId, dataHora, ignorarConsultaId = null) {
  const [linhas] = await pool.execute(
    'SELECT id FROM consultas WHERE medico_id = ? AND data_hora = ? AND id <> ?',
    [medicoId, dataHora, ignorarConsultaId || 0]
  );
  return linhas.length > 0;
}

/**
 * RN02 — valida os dados de uma nova consulta.
 * Devolve { erros: [...], dados: {...} }.
 */
async function validarNova(entrada = {}) {
  const erros = [];

  const paciente_id = idValido(entrada.paciente_id);
  const medico_id = idValido(entrada.medico_id);
  const data_hora = normalizarDataHora(entrada.data_hora);
  const status = entrada.status === undefined ? 'agendada' : String(entrada.status).trim().toLowerCase();
  const observacoes = typeof entrada.observacoes === 'string' && entrada.observacoes.trim()
    ? entrada.observacoes.trim() : null;

  if (!paciente_id) erros.push('paciente_id é obrigatório e deve ser um número inteiro.');
  if (!medico_id) erros.push('medico_id é obrigatório e deve ser um número inteiro.');
  if (!entrada.data_hora) erros.push('data_hora é obrigatória.');
  else if (!data_hora) erros.push('data_hora inválida. Use o formato AAAA-MM-DD HH:MM.');
  if (!STATUS.includes(status)) erros.push('Status inválido. Use: agendada, realizada ou cancelada.');
  if (data_hora && data_hora <= agora()) erros.push('A consulta deve ser marcada para uma data e hora futuras.');

  if (paciente_id) await conferirPerfil(paciente_id, 'paciente', 'Paciente', erros);
  if (medico_id) await conferirPerfil(medico_id, 'medico', 'Médico', erros);

  if (erros.length === 0 && await horarioOcupado(medico_id, data_hora)) {
    erros.push('Este médico já tem uma consulta marcada nesse horário.');
  }

  return { erros, dados: { paciente_id, medico_id, data_hora, status, observacoes } };
}

/** Insere a consulta (dados já validados) e devolve o registro com os nomes. */
async function criar(dados) {
  const [resultado] = await pool.execute(
    `INSERT INTO consultas (paciente_id, medico_id, data_hora, status, observacoes)
     VALUES (?, ?, ?, ?, ?)`,
    [dados.paciente_id, dados.medico_id, dados.data_hora, dados.status, dados.observacoes]
  );
  return buscarPorId(resultado.insertId);
}

/** Lista todas as consultas com os nomes do paciente e do médico (RF03). */
async function listar() {
  const [linhas] = await pool.execute(`${SELECT_COM_NOMES} ORDER BY c.data_hora, c.id`);
  return linhas;
}

/** Agenda do médico: só as consultas em que ele é o médico (RF09, RN09). */
async function listarPorMedico(medicoId) {
  const [linhas] = await pool.execute(
    `${SELECT_COM_NOMES} WHERE c.medico_id = ? ORDER BY c.data_hora, c.id`, [medicoId]
  );
  return linhas;
}

/** Consultas do paciente: só as dele (RF10, RN09). */
async function listarPorPaciente(pacienteId) {
  const [linhas] = await pool.execute(
    `${SELECT_COM_NOMES} WHERE c.paciente_id = ? ORDER BY c.data_hora, c.id`, [pacienteId]
  );
  return linhas;
}

async function buscarPorId(id) {
  const [linhas] = await pool.execute(`${SELECT_COM_NOMES} WHERE c.id = ?`, [id]);
  return linhas[0] || null;
}

/**
 * RN02 — valida a alteração de uma consulta existente (status, observações e/ou data_hora).
 * Devolve { erros: [...], campos: {...} } apenas com os campos enviados.
 */
async function validarAlteracao(consultaAtual, entrada = {}) {
  const erros = [];
  const campos = {};

  if (entrada.status !== undefined) {
    const status = String(entrada.status).trim().toLowerCase();
    if (!STATUS.includes(status)) erros.push('Status inválido. Use: agendada, realizada ou cancelada.');
    else campos.status = status;
  }

  if (entrada.observacoes !== undefined) {
    if (entrada.observacoes !== null && typeof entrada.observacoes !== 'string') {
      erros.push('observacoes deve ser um texto.');
    } else {
      campos.observacoes = entrada.observacoes && entrada.observacoes.trim()
        ? entrada.observacoes.trim() : null;
    }
  }

  if (entrada.data_hora !== undefined) {
    const data_hora = normalizarDataHora(entrada.data_hora);
    if (!data_hora) {
      erros.push('data_hora inválida. Use o formato AAAA-MM-DD HH:MM.');
    } else if (data_hora <= agora()) {
      erros.push('A nova data e hora devem estar no futuro.');
    } else if (await horarioOcupado(consultaAtual.medico_id, data_hora, consultaAtual.id)) {
      erros.push('Este médico já tem uma consulta marcada nesse horário.');
    } else {
      campos.data_hora = data_hora;
    }
  }

  if (erros.length === 0 && Object.keys(campos).length === 0) {
    erros.push('Informe ao menos um campo para alterar: status, observacoes ou data_hora.');
  }

  return { erros, campos };
}

/** Atualiza somente os campos informados e devolve a consulta atualizada. */
async function alterar(id, campos) {
  // Os nomes das colunas vêm de uma lista fixa (nunca do usuário); os valores vão como parâmetros.
  const permitidos = ['status', 'observacoes', 'data_hora'];
  const colunas = permitidos.filter((c) => c in campos);
  const sets = colunas.map((c) => `${c} = ?`).join(', ');
  const valores = colunas.map((c) => campos[c]);

  await pool.execute(`UPDATE consultas SET ${sets} WHERE id = ?`, [...valores, id]);
  return buscarPorId(id);
}

/**
 * RN09 — o médico registra o atendimento só nas próprias consultas agendadas,
 * com observações. Devolve { status, mensagem } em caso de erro, ou null se puder registrar.
 */
function validarAtendimento(consulta, medicoId, observacoes) {
  if (consulta.medico_id !== medicoId) {
    return { status: 403, mensagem: 'Só o médico da consulta pode registrar o atendimento.' };
  }
  if (consulta.status !== 'agendada') {
    return { status: 400, mensagem: `Esta consulta já está ${consulta.status}.` };
  }
  if (typeof observacoes !== 'string' || !observacoes.trim()) {
    return { status: 400, mensagem: 'Escreva as observações do atendimento.' };
  }
  return null;
}

module.exports = {
  STATUS, idValido, validarNova, criar, listar, listarPorMedico, listarPorPaciente,
  buscarPorId, validarAlteracao, alterar, validarAtendimento,
};
