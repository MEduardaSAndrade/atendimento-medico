// Model de usuários: funções de acesso à tabela `usuarios`.
// Todo SQL usa parâmetros (?) — nunca concatenação de texto (RNF02).
const bcrypt = require('bcryptjs');
const pool = require('../db');

const CUSTO_BCRYPT = 10; // RN04

const PERFIS = ['medico', 'secretaria', 'paciente'];
const EMAIL_REGEX = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;

// Colunas devolvidas pela API: a senha NUNCA sai daqui.
const COLUNAS_PUBLICAS =
  'id, nome, email, perfil, crm, especialidade, cpf, telefone, criado_em, atualizado_em';

function texto(valor) {
  return typeof valor === 'string' ? valor.trim() : '';
}

function opcional(valor) {
  const t = texto(valor);
  return t === '' ? null : t;
}

/**
 * RN01 — valida e normaliza os dados de um novo usuário.
 * Devolve { erros: [...], dados: {...} }. Se `erros` estiver vazio, `dados` pode ir para o INSERT.
 */
function validar(entrada = {}) {
  const erros = [];

  const nome = texto(entrada.nome);
  const email = texto(entrada.email).toLowerCase(); // e-mail sempre em minúsculas
  const senha = typeof entrada.senha === 'string' ? entrada.senha : '';
  const perfil = texto(entrada.perfil).toLowerCase();

  if (!nome) erros.push('O nome é obrigatório.');
  if (nome.length > 120) erros.push('O nome deve ter no máximo 120 caracteres.');

  if (!email) erros.push('O e-mail é obrigatório.');
  else if (!EMAIL_REGEX.test(email)) erros.push('O e-mail informado não é válido.');
  else if (email.length > 160) erros.push('O e-mail deve ter no máximo 160 caracteres.');

  if (senha.length < 6) erros.push('A senha deve ter no mínimo 6 caracteres.');

  if (!PERFIS.includes(perfil)) {
    erros.push('Perfil inválido. Use: medico, secretaria ou paciente.');
  }

  // Campos específicos de cada perfil (opcionais na 1ª entrega).
  const dados = { nome, email, senha, perfil, crm: null, especialidade: null, cpf: null, telefone: null };

  if (perfil === 'medico') {
    dados.crm = opcional(entrada.crm);
    dados.especialidade = opcional(entrada.especialidade);
    if (dados.crm && dados.crm.length > 20) erros.push('O CRM deve ter no máximo 20 caracteres.');
    if (dados.especialidade && dados.especialidade.length > 80) {
      erros.push('A especialidade deve ter no máximo 80 caracteres.');
    }
  }

  if (perfil === 'paciente') {
    const cpf = opcional(entrada.cpf);
    dados.cpf = cpf ? cpf.replace(/\D/g, '') : null; // guarda só os dígitos
    dados.telefone = opcional(entrada.telefone);
    if (cpf && dados.cpf.length !== 11) erros.push('O CPF deve ter 11 dígitos.');
    if (dados.telefone && dados.telefone.length > 20) {
      erros.push('O telefone deve ter no máximo 20 caracteres.');
    }
  }

  return { erros, dados };
}

/**
 * Insere o usuário (dados já validados) e devolve o registro criado, sem a senha.
 * RN04: a senha vira hash bcrypt (custo 10) antes do INSERT; o texto puro nunca é gravado.
 */
async function criar(dados) {
  const hash = await bcrypt.hash(dados.senha, CUSTO_BCRYPT);
  const [resultado] = await pool.execute(
    `INSERT INTO usuarios (nome, email, senha, perfil, crm, especialidade, cpf, telefone)
     VALUES (?, ?, ?, ?, ?, ?, ?, ?)`,
    [dados.nome, dados.email, hash, dados.perfil,
      dados.crm, dados.especialidade, dados.cpf, dados.telefone]
  );
  return buscarPorId(resultado.insertId);
}

/** Busca por e-mail. Inclui o hash da senha porque é usado no login — nunca devolver isso na resposta. */
async function buscarPorEmail(email) {
  const [linhas] = await pool.execute(
    'SELECT * FROM usuarios WHERE email = ?',
    [texto(email).toLowerCase()]
  );
  return linhas[0] || null;
}

/** Busca por id, sem a senha. */
async function buscarPorId(id) {
  const [linhas] = await pool.execute(
    `SELECT ${COLUNAS_PUBLICAS} FROM usuarios WHERE id = ?`,
    [id]
  );
  return linhas[0] || null;
}

/**
 * RN05 — confere e-mail e senha. Devolve o usuário SEM a senha, ou null se algo não bater.
 * bcrypt.compare aceita hashes $2a$ (jBCrypt, projeto de POO) e $2b$ (bcryptjs).
 */
async function autenticar(email, senha) {
  const usuario = await buscarPorEmail(email);
  if (!usuario || typeof senha !== 'string') return null;
  let confere = false;
  try {
    confere = await bcrypt.compare(senha, usuario.senha);
  } catch {
    confere = false; // senha gravada fora do formato bcrypt
  }
  if (!confere) return null;
  const { senha: _hash, ...semSenha } = usuario;
  return semSenha;
}

/** Lista usuários de um perfil (sem senha), em ordem alfabética. */
async function listarPorPerfil(perfil) {
  const [linhas] = await pool.execute(
    `SELECT ${COLUNAS_PUBLICAS} FROM usuarios WHERE perfil = ? ORDER BY nome`,
    [perfil]
  );
  return linhas;
}

module.exports = {
  PERFIS, validar, criar, buscarPorEmail, buscarPorId, autenticar, listarPorPerfil,
};
