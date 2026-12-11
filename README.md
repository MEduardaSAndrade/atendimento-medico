# Sistema de Atendimento Médico — POO 2026.2

Banco de dados MySQL do sistema de atendimento médico conectado a uma aplicação
Java orientada a objetos: classes de domínio, JDBC, padrão DAO, regras de negócio,
senhas em BCrypt, menu de console e testes JUnit 5.

**Equipe**
- Antônio Leite Rolim Filho — Matrícula 2515050102
- Maria Eduarda Silva Andrade Rolim — Matrícula 2515050096

Prof. Bruno Rafael Araújo Vasconcelos — Programação Orientada a Objetos

## Tecnologias
- MySQL 8 (MySQL Workbench ou DBeaver)
- Java 17+ e Maven
- MySQL Connector/J · jBCrypt 0.4 · JUnit 5

## Estrutura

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

## Como executar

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

### Usuários de teste (dados fictícios)
| Perfil | E-mail | Senha |
|---|---|---|
| Secretária | juliana.costa@clinica.com | secret123 |
| Médico | carlos.mendes@clinica.com | medico123 |
| Médica | fernanda.lima@clinica.com | medico456 |
| Paciente | joao.pereira@email.com | paciente1 |
| Paciente | ana.souza@email.com | paciente2 |
| Paciente | pedro.oliveira@email.com | paciente3 |

No banco as senhas estão gravadas como hash `$2a$10$...` (jBCrypt, custo 10).

## Menu
- **Usuários (RF05):** cadastrar, editar, excluir, buscar por id, buscar por e-mail,
  listar todos, listar por perfil, alterar senha e testar login (BCrypt).
- **Consultas (RF06, RF07):** agendar, cancelar, registrar atendimento, listar todas,
  listar por médico, por paciente e por data, buscar por id.
- **Demonstração de POO:** lista polimórfica e validações dos setters (1ª entrega).

Para registrar um atendimento, o médico se identifica com e-mail e senha; só o médico
da consulta consegue registrar (RN06).

## Regras de negócio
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

## Testes (RNF05)
42 testes JUnit 5:
- `ConsultaTest` — RN02, RN05 e RN06 na classe de domínio;
- `ConsultaServiceTest` — RN03 a RN06 com um DAO em memória e relógio fixo (não dependem do banco);
- `UsuarioTest`, `SenhaUtilTest` — RN01, polimorfismo, enums e BCrypt;
- `UsuarioDAOTest`, `ConsultaDAOTest` — testes de integração contra o MySQL. Cada teste cria
  os próprios dados (e-mails únicos) e os apaga no final. Se o banco não estiver acessível,
  esses testes são pulados (não falham).

## Interpretações adotadas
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
