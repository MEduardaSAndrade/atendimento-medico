package br.edu.unifacisa.atendimento;

import br.edu.unifacisa.atendimento.db.ConexaoBD;
import br.edu.unifacisa.atendimento.exception.PersistenciaException;
import br.edu.unifacisa.atendimento.exception.RegraNegocioException;
import br.edu.unifacisa.atendimento.model.Consulta;
import br.edu.unifacisa.atendimento.model.Medico;
import br.edu.unifacisa.atendimento.model.Paciente;
import br.edu.unifacisa.atendimento.model.Perfil;
import br.edu.unifacisa.atendimento.model.Secretaria;
import br.edu.unifacisa.atendimento.model.Usuario;
import br.edu.unifacisa.atendimento.service.ConsultaService;
import br.edu.unifacisa.atendimento.service.UsuarioService;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;

/**
 * Menu de console com todas as operações de usuários e consultas (RF05 a RF08).
 * As exceções de regra, de dados inválidos e de banco são tratadas aqui e
 * mostradas com mensagens claras em português (RN08).
 */
public class Main {

    private static final DateTimeFormatter FORMATO_DATA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final DateTimeFormatter FORMATO_DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final BufferedReader entrada =
            new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8));
    private final UsuarioService usuarios = new UsuarioService();
    private final ConsultaService consultas = new ConsultaService();

    public static void main(String[] args) {
        System.out.println("=== Sistema de Atendimento Médico (Java + JDBC + MySQL) ===");
        if (!testarConexao()) {
            return;
        }
        new Main().menuPrincipal();
        System.out.println("Até logo!");
    }

    /** RF03: mensagem de sucesso ou de erro na conexão. */
    private static boolean testarConexao() {
        try (Connection conn = ConexaoBD.getConnection()) {
            System.out.println("Conexão com o banco realizada com sucesso! ("
                    + conn.getMetaData().getDatabaseProductName() + " "
                    + conn.getMetaData().getDatabaseProductVersion() + ")");
            return true;
        } catch (SQLException e) {
            System.out.println("ERRO ao conectar ao banco: " + ConexaoBD.mensagemDeErro(e));
        } catch (IllegalStateException e) {
            System.out.println("ERRO de configuração: " + e.getMessage());
        }
        return false;
    }

    // ================================================================ menus

    private void menuPrincipal() {
        while (true) {
            System.out.println();
            System.out.println("========= MENU PRINCIPAL =========");
            System.out.println("1. Usuários");
            System.out.println("2. Consultas");
            System.out.println("3. Demonstração de POO (polimorfismo e validações)");
            System.out.println("0. Sair");
            switch (lerOpcao()) {
                case 1 -> menuUsuarios();
                case 2 -> menuConsultas();
                case 3 -> executar(this::demonstracaoPoo);
                case 0 -> { return; }
                default -> System.out.println("Opção inválida.");
            }
        }
    }

    private void menuUsuarios() {
        while (true) {
            System.out.println();
            System.out.println("------------- USUÁRIOS -------------");
            System.out.println("1. Cadastrar        2. Editar          3. Excluir");
            System.out.println("4. Buscar por id    5. Buscar e-mail   6. Listar todos");
            System.out.println("7. Listar perfil    8. Alterar senha   9. Testar login");
            System.out.println("0. Voltar");
            int op = lerOpcao();
            switch (op) {
                case 1 -> executar(this::cadastrarUsuario);
                case 2 -> executar(this::editarUsuario);
                case 3 -> executar(this::excluirUsuario);
                case 4 -> executar(() -> System.out.println(usuarios.buscarObrigatorio(lerInt("Id: "))));
                case 5 -> executar(() -> System.out.println(usuarios.buscarPorEmail(lerTexto("E-mail: "))
                        .map(Object::toString).orElse("Nenhum usuário com esse e-mail.")));
                case 6 -> executar(() -> imprimir(usuarios.listarTodos()));
                case 7 -> executar(() -> imprimir(usuarios.listarPorPerfil(lerPerfil())));
                case 8 -> executar(this::alterarSenha);
                case 9 -> executar(this::testarLogin);
                case 0 -> { return; }
                default -> System.out.println("Opção inválida.");
            }
        }
    }

    private void menuConsultas() {
        while (true) {
            System.out.println();
            System.out.println("------------- CONSULTAS -------------");
            System.out.println("1. Agendar               2. Cancelar");
            System.out.println("3. Registrar atendimento 4. Listar todas");
            System.out.println("5. Listar por médico     6. Listar por paciente");
            System.out.println("7. Listar por data       8. Buscar por id");
            System.out.println("0. Voltar");
            switch (lerOpcao()) {
                case 1 -> executar(this::agendarConsulta);
                case 2 -> executar(this::cancelarConsulta);
                case 3 -> executar(this::registrarAtendimento);
                case 4 -> executar(() -> imprimir(consultas.listarTodas()));
                case 5 -> executar(() -> {
                    imprimir(usuarios.listarPorPerfil(Perfil.MEDICO));
                    imprimir(consultas.listarPorMedico(lerInt("Id do médico: ")));
                });
                case 6 -> executar(() -> {
                    imprimir(usuarios.listarPorPerfil(Perfil.PACIENTE));
                    imprimir(consultas.listarPorPaciente(lerInt("Id do paciente: ")));
                });
                case 7 -> executar(() -> imprimir(consultas.listarPorData(lerData("Data (dd/MM/aaaa): "))));
                case 8 -> executar(() -> System.out.println(consultas.buscarObrigatoria(lerInt("Id da consulta: "))));
                case 0 -> { return; }
                default -> System.out.println("Opção inválida.");
            }
        }
    }

    // ============================================================ usuários

    private void cadastrarUsuario() {
        Perfil perfil = lerPerfil();
        String nome = lerTexto("Nome: ");
        String email = lerTexto("E-mail: ");
        String senha = lerTexto("Senha (mín. 6 caracteres): ");
        Usuario u = switch (perfil) {
            case MEDICO -> new Medico(nome, email, senha, lerTexto("CRM: "), lerTexto("Especialidade: "));
            case PACIENTE -> new Paciente(nome, email, senha, lerTexto("CPF: "), lerTexto("Telefone (opcional): "));
            case SECRETARIA -> new Secretaria(nome, email, senha);
        };
        usuarios.cadastrar(u);
        System.out.println("Usuário cadastrado com sucesso: " + u);
    }

    private void editarUsuario() {
        Usuario u = usuarios.buscarObrigatorio(lerInt("Id do usuário: "));
        System.out.println("Atual: " + u);
        System.out.println("(Enter mantém o valor atual)");
        u.setNome(lerOuManter("Nome", u.getNome()));
        u.setEmail(lerOuManter("E-mail", u.getEmail()));
        if (u instanceof Medico m) {
            m.setCrm(lerOuManter("CRM", m.getCrm()));
            m.setEspecialidade(lerOuManter("Especialidade", m.getEspecialidade()));
        } else if (u instanceof Paciente p) {
            p.setCpf(lerOuManter("CPF", p.getCpf()));
            p.setTelefone(lerOuManter("Telefone", p.getTelefone()));
        }
        usuarios.atualizar(u);
        System.out.println("Usuário atualizado: " + u);
    }

    private void excluirUsuario() {
        Usuario u = usuarios.buscarObrigatorio(lerInt("Id do usuário: "));
        if (lerTexto("Confirma a exclusão de " + u.getNome() + "? (s/n): ").equalsIgnoreCase("s")) {
            usuarios.excluir(u.getId());
            System.out.println("Usuário excluído.");
        } else {
            System.out.println("Exclusão cancelada.");
        }
    }

    private void alterarSenha() {
        int id = lerInt("Id do usuário: ");
        usuarios.alterarSenha(id, lerTexto("Nova senha (mín. 6 caracteres): "));
        System.out.println("Senha alterada (gravada como hash BCrypt).");
    }

    private void testarLogin() {
        Usuario u = usuarios.autenticar(lerTexto("E-mail: "), lerTexto("Senha: "));
        System.out.println("Login válido! Bem-vindo(a), " + u.getNome() + " (" + u.getPerfil() + ").");
    }

    // =========================================================== consultas

    private void agendarConsulta() {
        System.out.println("Pacientes:");
        imprimir(usuarios.listarPorPerfil(Perfil.PACIENTE));
        int pacienteId = lerInt("Id do paciente: ");
        System.out.println("Médicos:");
        imprimir(usuarios.listarPorPerfil(Perfil.MEDICO));
        int medicoId = lerInt("Id do médico: ");
        LocalDateTime dataHora = lerDataHora("Data e hora (dd/MM/aaaa HH:mm): ");
        Consulta c = consultas.agendar(pacienteId, medicoId, dataHora);
        System.out.println("Consulta agendada: " + c);
    }

    private void cancelarConsulta() {
        Consulta c = consultas.cancelar(lerInt("Id da consulta: "));
        System.out.println("Consulta cancelada: " + c);
    }

    /** O médico se identifica com e-mail e senha (BCrypt) antes de registrar (RN06). */
    private void registrarAtendimento() {
        int id = lerInt("Id da consulta: ");
        System.out.println(consultas.buscarObrigatoria(id));
        System.out.println("Identifique-se como o médico da consulta:");
        Usuario u = usuarios.autenticar(lerTexto("E-mail: "), lerTexto("Senha: "));
        if (!(u instanceof Medico medico)) {
            throw new RegraNegocioException("Apenas médicos podem registrar atendimentos.");
        }
        Consulta c = consultas.registrarAtendimento(id, medico, lerTexto("Observações: "));
        System.out.println("Atendimento registrado: " + c);
    }

    // ===================================================== demonstração

    private void demonstracaoPoo() {
        List<Usuario> lista = usuarios.listarTodos();
        System.out.println("List<Usuario> com objetos das três subclasses (polimorfismo):");
        for (Usuario u : lista) {
            System.out.printf("  %-24s classe %-10s getPerfil() = %s%n",
                    u.getNome(), u.getClass().getSimpleName(), u.getPerfil());
        }
        System.out.println("Validações nos setters (encapsulamento):");
        tentar("senha curta", () -> new Secretaria("Teste", "teste@clinica.com", "123"));
        tentar("e-mail inválido", () -> new Secretaria("Teste", "teste.clinica.com", "senha123"));
        tentar("CPF com 10 dígitos", () -> new Paciente("Teste", "t@e.com", "senha123", "1234567890", null));
    }

    private static void tentar(String caso, Runnable acao) {
        try {
            acao.run();
            System.out.println("  " + caso + ": aceito");
        } catch (IllegalArgumentException e) {
            System.out.println("  " + caso + " -> " + e.getMessage());
        }
    }

    // ======================================================= utilitários

    /** Executa uma operação tratando as exceções com mensagens claras (RN08). */
    private void executar(Runnable operacao) {
        try {
            operacao.run();
        } catch (RegraNegocioException e) {
            System.out.println(">> Operação não permitida: " + e.getMessage());
        } catch (IllegalArgumentException e) {
            System.out.println(">> Dado inválido: " + e.getMessage());
        } catch (PersistenciaException e) {
            System.out.println(">> Erro no banco de dados: " + e.getMessage());
        }
    }

    private static void imprimir(List<?> itens) {
        if (itens.isEmpty()) {
            System.out.println("  (nenhum registro)");
        }
        itens.forEach(i -> System.out.println("  " + i));
    }

    private String lerLinha(String prompt) {
        System.out.print(prompt);
        try {
            String linha = entrada.readLine();
            if (linha == null) {               // fim da entrada (Ctrl+D / Ctrl+Z)
                System.out.println();
                System.out.println("Até logo!");
                System.exit(0);
            }
            return linha.trim();
        } catch (IOException e) {
            throw new IllegalStateException("Falha ao ler o teclado.", e);
        }
    }

    private String lerTexto(String prompt) {
        return lerLinha(prompt);
    }

    private String lerOuManter(String campo, String atual) {
        String valor = lerLinha(campo + " [" + (atual == null ? "" : atual) + "]: ");
        return valor.isEmpty() ? atual : valor;
    }

    private int lerOpcao() {
        String s = lerLinha("Opção: ");
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    private int lerInt(String prompt) {
        String s = lerLinha(prompt);
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("'" + s + "' não é um número válido.");
        }
    }

    private Perfil lerPerfil() {
        String s = lerLinha("Perfil (1-médico, 2-secretária, 3-paciente): ");
        return switch (s) {
            case "1" -> Perfil.MEDICO;
            case "2" -> Perfil.SECRETARIA;
            case "3" -> Perfil.PACIENTE;
            default -> Perfil.fromBanco(s);
        };
    }

    private LocalDateTime lerDataHora(String prompt) {
        String s = lerLinha(prompt);
        try {
            return LocalDateTime.parse(s, FORMATO_DATA_HORA);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Data e hora inválidas: use o formato dd/MM/aaaa HH:mm.");
        }
    }

    private LocalDate lerData(String prompt) {
        String s = lerLinha(prompt);
        try {
            return LocalDate.parse(s, FORMATO_DATA);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Data inválida: use o formato dd/MM/aaaa.");
        }
    }
}
