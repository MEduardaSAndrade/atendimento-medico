-- =====================================================================
-- Sistema de Atendimento Médico - dados.sql (dados FICTÍCIOS)
-- Executar com: mysql -u root -p atendimento_medico < banco/dados.sql
--
-- 2ª entrega: senhas gravadas como hash BCrypt ($2a$, custo 10 - RN07),
-- geradas com jBCrypt e compatíveis com o bcryptjs da API REST.
-- Senhas em texto (apenas para testes em sala):
--   juliana.costa@clinica.com  -> secret123
--   carlos.mendes@clinica.com  -> medico123
--   fernanda.lima@clinica.com  -> medico456
--   joao.pereira@email.com     -> paciente1
--   ana.souza@email.com        -> paciente2
--   pedro.oliveira@email.com   -> paciente3
-- =====================================================================

USE atendimento_medico;
SET NAMES utf8mb4;

-- 1 secretária (id 1)
INSERT INTO usuarios (nome, email, senha, perfil) VALUES
  ('Juliana Costa', 'juliana.costa@clinica.com',
   '$2a$10$1l4QUUsxp0apNkG..vMOpe4lxFIZGCM2AXTOKgHOg7EJRlCa1Kipa', 'secretaria');

-- 2 médicos (ids 2 e 3)
INSERT INTO usuarios (nome, email, senha, perfil, crm, especialidade) VALUES
  ('Dr. Carlos Mendes', 'carlos.mendes@clinica.com',
   '$2a$10$G8LjsMxHR9q9ajsw5lFeguH8dM51lSOLSXU6ae1WhuHWmVNx1da1W', 'medico', 'CRM-PB 12345', 'Cardiologia'),
  ('Dra. Fernanda Lima', 'fernanda.lima@clinica.com',
   '$2a$10$TAi42mzR1e4Y1IvYmB2s.OWpWZ2f7fUvN0DnvlMIJtloHOeKaPvia', 'medico', 'CRM-PB 67890', 'Pediatria');

-- 3 pacientes (ids 4, 5 e 6)
INSERT INTO usuarios (nome, email, senha, perfil, cpf, telefone) VALUES
  ('João Pereira', 'joao.pereira@email.com',
   '$2a$10$m6iD29FSNFY6rjEK8AR4H.QyeUYvl25QFtCTd8Rv3jwuruJX.BgYO', 'paciente', '11122233344', '(83) 99111-2222'),
  ('Ana Souza', 'ana.souza@email.com',
   '$2a$10$n1ubpn70Ry/2eYWO3elGKuZA6EFiox3pPVb9KfPbtwW8tHa5py6M2', 'paciente', '55566677788', '(83) 99333-4444'),
  ('Pedro Oliveira', 'pedro.oliveira@email.com',
   '$2a$10$nmmNFffvu11bCLVePSn3Ie9SJvZGeU9NTCGgOf3kaEqwDuE/klc/q', 'paciente', '99988877766', '(83) 99555-6666');

-- 5 consultas: uma realizada, uma cancelada e três agendadas no futuro
INSERT INTO consultas (paciente_id, medico_id, data_hora, status, observacoes) VALUES
  (4, 2, '2026-11-10 09:00:00', 'realizada', 'Pressão arterial controlada. Retorno em 3 meses.'),
  (5, 3, '2026-11-12 14:30:00', 'cancelada', NULL),
  (6, 2, '2027-01-20 10:00:00', 'agendada',  NULL),
  (4, 3, '2027-01-25 15:00:00', 'agendada',  NULL),
  (5, 2, '2027-02-03 08:30:00', 'agendada',  NULL);
