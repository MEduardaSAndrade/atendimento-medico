// Pool de conexões com o MySQL (mysql2 com suporte a Promises).
// As credenciais vêm SEMPRE do .env (RNF02).
const mysql = require('mysql2/promise');

module.exports = mysql.createPool({
  host: process.env.DB_HOST,
  port: process.env.DB_PORT,
  user: process.env.DB_USER,
  password: process.env.DB_PASSWORD,
  database: process.env.DB_NAME,
  connectionLimit: 10,
  // Devolve DATETIME como texto ("2026-11-20 09:00:00"), sem conversão de fuso horário.
  dateStrings: true,
});
