-- Dados iniciais FICTÍCIOS do sistema de atendimento médico.
-- Se o projeto de POO já tiver o próprio dados.sql, substitua este arquivo por ele.
--
-- Senha de todos os usuários abaixo: 123456
-- (hash BCrypt custo 10, formato $2a$ compatível com jBCrypt e bcryptjs)

SET NAMES utf8mb4;
USE atendimento_medico;

INSERT INTO usuarios (nome, email, senha, perfil, crm, especialidade, cpf, telefone) VALUES
  ('Carla Mendes',      'carla.secretaria@clinica.com', '$2a$10$TpBtcr08LDmma/Fh4Oy1AOd27y4caFQTT6KUL.KrBY.SNs2uIqZGm', 'secretaria', NULL,        NULL,          NULL,          NULL),
  ('Dr. Paulo Araújo',  'paulo.araujo@clinica.com',     '$2a$10$TpBtcr08LDmma/Fh4Oy1AOd27y4caFQTT6KUL.KrBY.SNs2uIqZGm', 'medico',     'CRM-PB 1234', 'Cardiologia', NULL,          NULL),
  ('Dra. Lúcia Farias', 'lucia.farias@clinica.com',     '$2a$10$TpBtcr08LDmma/Fh4Oy1AOd27y4caFQTT6KUL.KrBY.SNs2uIqZGm', 'medico',     'CRM-PB 5678', 'Pediatria',   NULL,          NULL),
  ('João Batista',      'joao.batista@email.com',       '$2a$10$TpBtcr08LDmma/Fh4Oy1AOd27y4caFQTT6KUL.KrBY.SNs2uIqZGm', 'paciente',   NULL,        NULL,          '11122233344', '(83) 99999-0001'),
  ('Ana Clara Souza',   'ana.souza@email.com',          '$2a$10$TpBtcr08LDmma/Fh4Oy1AOd27y4caFQTT6KUL.KrBY.SNs2uIqZGm', 'paciente',   NULL,        NULL,          '55566677788', '(83) 99999-0002');

INSERT INTO consultas (paciente_id, medico_id, data_hora, status, observacoes) VALUES
  (4, 2, '2026-11-20 09:00:00', 'agendada',  NULL),
  (5, 3, '2026-11-20 10:30:00', 'agendada',  NULL),
  (4, 3, '2026-11-10 14:00:00', 'realizada', 'Paciente com quadro gripal leve. Repouso e hidratação.');
