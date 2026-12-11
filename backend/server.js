// Ponto de entrada da API REST do Sistema de Atendimento Médico.
require('dotenv').config({ quiet: true });

const express = require('express');
const cors = require('cors');
const pool = require('./db');
const authRoutes = require('./routes/auth');
const consultaRoutes = require('./routes/consultas');
const usuarioRoutes = require('./routes/usuarios');

const app = express();
const PORT = process.env.PORT || 5000;

// CORS liberado apenas para o frontend React (RNF03).
app.use(cors({ origin: 'http://localhost:5173' }));
app.use(express.json());

// Rotas
app.get('/api', (req, res) => {
  res.status(200).json({ mensagem: 'API do Sistema de Atendimento Médico no ar.' });
});
app.use('/api/auth', authRoutes);
app.use('/api/consultas', consultaRoutes);
app.use('/api/usuarios', usuarioRoutes);

// Rota inexistente → 404 em JSON (RNF01)
app.use((req, res) => {
  res.status(404).json({ mensagem: 'Rota não encontrada.' });
});

// Tratamento central de erros: nunca expõe stack trace nem SQL (RNF02).
// eslint-disable-next-line no-unused-vars
app.use((err, req, res, next) => {
  if (err.type === 'entity.parse.failed') {
    return res.status(400).json({ mensagem: 'O corpo da requisição não é um JSON válido.' });
  }
  console.error('Erro interno:', err.code || '', err.message); // detalhes só no console do servidor
  return res.status(500).json({ mensagem: 'Erro interno no servidor. Tente novamente mais tarde.' });
});

// RN03: testa a conexão com o MySQL e só então começa a ouvir.
async function iniciar() {
  if (!process.env.JWT_SECRET) {
    console.error('Defina JWT_SECRET no arquivo .env antes de iniciar a API.');
    process.exit(1);
  }
  try {
    await pool.query('SELECT 1');
    console.log('MySQL conectado');
    app.listen(PORT, () => console.log(`API na porta ${PORT}`));
  } catch (err) {
    console.error('Erro ao conectar no MySQL:', err.code || '', err.message);
    process.exit(1);
  }
}

iniciar();
