// Model de usuários: funções de acesso à tabela `usuarios`.
// Todo SQL usa parâmetros (?) — nunca concatenação de texto (RNF02).
const pool = require('../db');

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

/** Insere o usuário (dados já validados) e devolve o registro criado, sem a senha. */
async function criar(dados) {
  // 1ª entrega: a senha é gravada como recebida.
  // 2ª entrega (RN04): gerar o hash com bcrypt.hash(senha, 10) antes do INSERT.
  const [resultado] = await pool.execute(
    `INSERT INTO usuarios (nome, email, senha, perfil, crm, especialidade, cpf, telefone)
     VALUES (?, ?, ?, ?, ?, ?, ?, ?)`,
    [dados.nome, dados.email, dados.senha, dados.perfil,
      dados.crm, dados.especialidade, dados.cpf, dados.telefone]
  );
  return buscarPorId(resultado.insertId);
}

/** Busca por e-mail. Inclui a senha porque será usada no login (2ª entrega). */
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

module.exports = { PERFIS, validar, criar, buscarPorEmail, buscarPorId };
