# Sistema de Atendimento Médico

Repositório com os dois projetos da equipe, que usam o **mesmo banco MySQL** (`banco/`):

| Projeto | Disciplina | Onde fica |
|---|---|---|
| Aplicação Java (JDBC, DAO, regras, testes) | Programação Orientada a Objetos | `pom.xml`, `src/` |
| API REST + interface web | Criar serviços Web com REST | `backend/`, `frontend/` |

**Equipe**
- Antônio Leite Rolim Filho — Matrícula 2515050102
- Maria Eduarda Silva Andrade Rolim — Matrícula 2515050096

Prof. Bruno Rafael Araújo Vasconcelos

```
atendimento-medico/
├── banco/       schema.sql e dados.sql (compartilhados)
├── backend/     API REST: Node.js + Express + mysql2 + JWT
├── frontend/    React + Vite
├── src/, pom.xml  aplicação Java (POO)
└── docs/        diagrama de classes (POO)
```

## Banco de dados (os dois projetos)

```bash
mysql -u root -p < banco/schema.sql
mysql -u root -p atendimento_medico < banco/dados.sql
```

### Usuários de teste (dados fictícios)
| Perfil | E-mail | Senha |
|---|---|---|
| Secretária | juliana.costa@clinica.com | secret123 |
| Médico | carlos.mendes@clinica.com | medico123 |
| Médica | fernanda.lima@clinica.com | medico456 |
| Paciente | joao.pereira@email.com | paciente1 |
| Paciente | ana.souza@email.com | paciente2 |
| Paciente | pedro.oliveira@email.com | paciente3 |

As senhas ficam no banco como hash BCrypt. Os dois projetos leem os hashes um do outro:
o Java gera `$2a$` (jBCrypt) e o Node gera `$2b$` (bcryptjs).

---

## Projeto REST — API + interface web (2ª entrega)

### Como executar

```bash
# Terminal 1 — API em http://localhost:5000/api
cd backend
cp .env.example .env        # preencha DB_PASSWORD e troque o JWT_SECRET
npm install
npm run dev

# Terminal 2 — interface em http://localhost:5173
cd frontend
cp .env.example .env        # VITE_API_URL=http://localhost:5000/api
npm install
npm run dev
```

O `.env` do backend e do frontend **não** vão para o Git (`.gitignore`).

### Rotas da API

| Método | Rota | Quem pode |
|---|---|---|
| POST | /api/auth/login | Qualquer pessoa |
| GET | /api/auth/me | Qualquer usuário logado |
| POST | /api/auth/register | Secretária (cadastra pacientes) |
| GET | /api/usuarios?perfil=paciente\|medico | Secretária (listas para agendar) |
| POST | /api/consultas | Secretária |
| GET | /api/consultas | Secretária (todas) |
| PATCH | /api/consultas/:id | Secretária (remarcar `data_hora` ou cancelar `status`) |
| GET | /api/consultas/medico | Médico (a própria agenda) |
| PATCH | /api/consultas/:id/atendimento | Médico da consulta (`observacoes`) |
| GET | /api/consultas/minhas | Paciente |

Todas as rotas, menos o login, passam pelo middleware `auth` (token JWT no cabeçalho
`Authorization: Bearer <token>`; sem token, inválido ou expirado → **401**) e pelo
`permitir(...perfis)` (perfil fora da lista → **403**). Exemplos:

```js
router.post('/', permitir('secretaria'), ...);          // depois de router.use(auth)
router.get('/minhas', permitir('paciente'), ...);
```

### Segurança e regras
- **RN04:** `bcrypt.hash(senha, 10)` em `models/Usuario.js` antes do INSERT; a senha e o hash
  nunca saem nas respostas. O login aceita os hashes `$2a$` do projeto de POO.
- **RN05/RN06:** e-mail ou senha errados → 401 "E-mail ou senha inválidos";
  token `jwt.sign({ id, perfil }, JWT_SECRET, { expiresIn: '1d' })`.
- **RN09:** o médico só registra atendimento nas próprias consultas (senão 403);
  o paciente só recebe as próprias consultas (o id vem do token, não da URL).
- Consultas só para datas futuras; consultas realizadas ou canceladas não são remarcadas
  nem canceladas de novo; só a rota do médico marca uma consulta como realizada.
- Todo SQL usa parâmetros (`?`); erros internos não mostram stack trace nem SQL.

### Interface (React)
- **Login** com avatar, e-mail, senha, *Remember me*, *Forgot Password?* e LOGIN.
  *Remember me* marcado guarda o token no `localStorage`; desmarcado, no `sessionStorage`.
- **axios** com interceptor: envia o token em toda requisição e, se a API responder 401,
  apaga a sessão e volta ao login.
- **Rotas protegidas** (`RotaProtegida`): sem login → `/login`; perfil errado → o próprio painel.
- **Secretária:** lista de consultas (filtros, remarcar, cancelar), agendar consulta, cadastrar paciente.
- **Médico:** agenda própria e registro do atendimento com observações.
- **Paciente:** lista das próprias consultas.
- Botão **Sair** em todos os painéis (apaga o token e volta ao login).

### Testando o middleware pelo Postman
1. `POST http://localhost:5000/api/auth/login` com
   `{"email":"joao.pereira@email.com","senha":"paciente1"}` → copie o `token`.
2. `GET http://localhost:5000/api/consultas` **sem** cabeçalho → **401**.
3. O mesmo `GET` com `Authorization: Bearer <token do paciente>` → **403**.
4. `GET http://localhost:5000/api/consultas/minhas` com o mesmo token → **200**, só as consultas do João.

### Interpretações adotadas
- **Cadastro:** não há autocadastro público; só a secretária cadastra pacientes
  (`/api/auth/register` com qualquer outro perfil → 403). Secretária e médicos vêm do `dados.sql`.
- **Forgot Password?:** mostra a orientação de procurar a secretária (não há envio de e-mail).
- **Rota extra** `GET /api/usuarios`: a secretária precisa da lista de pacientes e médicos
  para agendar; `GET /api/auth/me` confere o token.
- **Horário cancelado continua ocupado:** o `UNIQUE (medico_id, data_hora)` do schema vale para
  qualquer situação, então não é possível marcar outra consulta no horário de uma cancelada.

---

## Projeto POO — aplicação Java

Banco de dados MySQL do sistema de atendimento médico conectado a uma aplicação
Java orientada a objetos: classes de domínio, JDBC, padrão DAO, regras de negócio,
senhas em BCrypt, menu de console e testes JUnit 5.


### Tecnologias
- MySQL 8 (MySQL Workbench ou DBeaver)
- Java 17+ e Maven
- MySQL Connector/J · jBCrypt 0.4 · JUnit 5

### Estrutura

```
poo-atendimento/
├── banco/
│   ├── schema.sql        # cria o banco e as tabelas (contrato com o projeto REST)
│   └── dados.sql         # dados fictícios, senhas em hash BCrypt
├── docs/                 # diagrama-classes.png/.pdf e roteiro do vídeo
├── pom.xml
└── src/
    ├── main/resources/db.properties.example
    ├── main/java/br/edu/unifacisa/atendimento/
    │   ├── model/      Usuario, Medico, Secretaria, Paciente, Consulta, Perfil, StatusConsulta
    │   ├── db/         ConexaoBD
    │   ├── dao/        Dao<T>, UsuarioDAO, ConsultaDAO
    │   ├── service/    ConsultaService, UsuarioService
    │   ├── exception/  RegraNegocioException, PersistenciaException
    │   ├── util/       SenhaUtil (BCrypt)
    │   └── Main.java   (menu de console)
    └── test/java/...   testes JUnit 5
```

### Como executar

```bash
# 1. Criar o banco e carregar os dados
mysql -u root -p < banco/schema.sql
mysql -u root -p atendimento_medico < banco/dados.sql

# 2. Configurar a conexão
cp src/main/resources/db.properties.example src/main/resources/db.properties
# edite db.senha com a senha do seu MySQL

# 3. Rodar o menu
mvn compile exec:java -Dexec.mainClass=br.edu.unifacisa.atendimento.Main

# 4. Rodar os testes (os testes de DAO usam o banco configurado no db.properties)
mvn test
```

> O `db.properties` com a senha real está no `.gitignore` e **não** vai para o repositório.


### Menu
- **Usuários (RF05):** cadastrar, editar, excluir, buscar por id, buscar por e-mail,
  listar todos, listar por perfil, alterar senha e testar login (BCrypt).
- **Consultas (RF06, RF07):** agendar, cancelar, registrar atendimento, listar todas,
  listar por médico, por paciente e por data, buscar por id.
- **Demonstração de POO:** lista polimórfica e validações dos setters (1ª entrega).

Para registrar um atendimento, o médico se identifica com e-mail e senha; só o médico
da consulta consegue registrar (RN06).

### Regras de negócio
| Regra | Onde |
|---|---|
| RN01 dados do usuário | setters de `Usuario`/subclasses; e-mail e CPF únicos em `UsuarioService` |
| RN02 papéis e status inicial | tipos `Paciente`/`Medico` em `Consulta`; `ConsultaService.agendar` confere o perfil |
| RN03 só horários futuros | `ConsultaService.agendar` (relógio injetável para os testes) |
| RN04 conflito de horário | `ConsultaService` + `ConsultaDAO.existeConsultaNoHorario`; o UNIQUE do banco é a 2ª barreira |
| RN05 situação da consulta | `Consulta.cancelar()` e `Consulta.registrarAtendimento()` |
| RN06 médico da consulta + observações | `Consulta.registrarAtendimento()` |
| RN07 BCrypt | `SenhaUtil`, usado por `UsuarioDAO.inserir` e `alterarSenha` |
| RN08 exceções | `RegraNegocioException` e `PersistenciaException` (embrulha a `SQLException`), tratadas no menu |

### Testes (RNF05)
42 testes JUnit 5:
- `ConsultaTest` — RN02, RN05 e RN06 na classe de domínio;
- `ConsultaServiceTest` — RN03 a RN06 com um DAO em memória e relógio fixo (não dependem do banco);
- `UsuarioTest`, `SenhaUtilTest` — RN01, polimorfismo, enums e BCrypt;
- `UsuarioDAOTest`, `ConsultaDAOTest` — testes de integração contra o MySQL. Cada teste cria
  os próprios dados (e-mails únicos) e os apaga no final. Se o banco não estiver acessível,
  esses testes são pulados (não falham).

### Interpretações adotadas
- **Horário de consulta cancelada:** o `UNIQUE (medico_id, data_hora)` do schema vale para
  qualquer status, então um horário com consulta cancelada continua ocupado. A aplicação
  segue o banco e avisa antes de tentar o INSERT (o schema não pode ser alterado — RNF04).
- **Exclusão de usuário:** não é permitida para quem tem consultas, para preservar o histórico
  (a FK também impediria).
- **Senha na edição:** "Editar" não mexe na senha; a troca é pela opção "Alterar senha",
  que grava um novo hash.
- **CPF:** validamos 11 dígitos (pontuação é removida) e rejeitamos sequências repetidas;
  não calculamos os dígitos verificadores porque os dados são fictícios.
- **Compatibilidade com a API REST:** o Java gera hashes `$2a$`; na verificação também aceita
  `$2b$` (gerado por versões novas do bcryptjs). Usuários criados pela API sem CPF/CRM são
  lidos normalmente.
- `SET NAMES utf8mb4` nos scripts garante que os acentos sejam gravados corretamente.
