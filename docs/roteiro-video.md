# Roteiro do vídeo (2ª entrega) — cerca de 8 a 10 minutos

Antes de gravar: rode `banco/schema.sql` e `banco/dados.sql` de novo para começar com os dados limpos.

1. **Apresentação (20 s)** — equipe e o que mudou na 2ª entrega.

2. **Código (2 min)**
   - `dao/Dao.java`: interface genérica `Dao<T>`.
   - `dao/UsuarioDAO.java`: `inserir` com `PreparedStatement`, try-with-resources e
     `SenhaUtil.gerarHash` antes do INSERT; método `criarUsuario` com o `switch` na coluna
     `perfil` criando `Medico`, `Secretaria` ou `Paciente`.
   - `dao/ConsultaDAO.java`: o SELECT com JOIN duplo em `usuarios`.
   - `model/Consulta.java`: `cancelar()` e `registrarAtendimento()` (RN05, RN06).
   - `service/ConsultaService.java`: RN03 e RN04 antes de chamar o DAO.

3. **CRUD de usuários (2 min)** — `mvn compile exec:java`, menu 1:
   - Cadastrar um paciente (ex.: Maria Teste, senha `abc123`).
   - Mostrar no Workbench: `SELECT id, email, senha FROM usuarios;` → senha em `$2a$10$...`.
   - Editar o telefone, buscar por e-mail, listar por perfil, testar login.
   - Excluir o usuário criado; tentar excluir o Dr. Carlos (tem consultas) → mensagem clara.

4. **Consultas (2 min)** — menu 2:
   - Agendar: paciente 4, médico 2, data futura (ex.: 15/03/2027 09:00).
   - Listar por médico (2) e por paciente (4); listar por data.
   - Registrar atendimento da consulta 3 com `carlos.mendes@clinica.com` / `medico123`.

5. **Regras barradas (1 min 30 s)**
   - Agendar em `10/01/2020 10:00` → "só pode ser agendada para data e hora futuras".
   - Agendar de novo médico 2 em 15/03/2027 09:00 → "já tem uma consulta".
   - Cancelar a consulta 3 (realizada) → "já está realizada".
   - Cancelar uma consulta duas vezes → "já está cancelada".
   - Registrar atendimento com a Dra. Fernanda numa consulta do Dr. Carlos → "Só o médico da consulta".
   - Registrar sem observações → "observações são obrigatórias".

6. **Testes (1 min)** — `mvn test` (ou rodar pela IDE) mostrando os 42 testes passando.

7. **(Se a equipe for a mesma do projeto REST)** — entrar no sistema web com o usuário
   cadastrado pelo Java.

8. **Encerramento (10 s)** — link do repositório.
