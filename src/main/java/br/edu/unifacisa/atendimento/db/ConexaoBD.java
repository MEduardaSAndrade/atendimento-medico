package br.edu.unifacisa.atendimento.db;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Fornece conexões JDBC com o MySQL. As credenciais ficam apenas no arquivo
 * src/main/resources/db.properties, que não vai para o Git (RNF03).
 */
public final class ConexaoBD {

    private static final String ARQUIVO = "db.properties";
    private static Properties props;

    private ConexaoBD() {
        // classe utilitária: não deve ser instanciada
    }

    /**
     * Abre uma nova Connection. Quem chama deve fechá-la com
     * try-with-resources (RNF02).
     */
    public static Connection getConnection() throws SQLException {
        Properties p = carregarPropriedades();
        return DriverManager.getConnection(
                p.getProperty("db.url"),
                p.getProperty("db.usuario"),
                p.getProperty("db.senha", ""));
    }

    private static synchronized Properties carregarPropriedades() {
        if (props == null) {
            Properties p = new Properties();
            try (InputStream in = ConexaoBD.class.getClassLoader().getResourceAsStream(ARQUIVO)) {
                if (in == null) {
                    throw new IllegalStateException("Arquivo " + ARQUIVO + " não encontrado em "
                            + "src/main/resources. Copie o db.properties.example e preencha.");
                }
                p.load(in);
            } catch (IOException e) {
                throw new IllegalStateException("Não foi possível ler o " + ARQUIVO + ".", e);
            }
            for (String chave : new String[]{"db.url", "db.usuario"}) {
                if (p.getProperty(chave) == null || p.getProperty(chave).isBlank()) {
                    throw new IllegalStateException("Propriedade " + chave
                            + " ausente no " + ARQUIVO + ".");
                }
            }
            props = p;
        }
        return props;
    }

    /** Traduz os erros mais comuns de conexão para uma mensagem em português. */
    public static String mensagemDeErro(SQLException e) {
        int codigo = e.getErrorCode();
        String estado = e.getSQLState() == null ? "" : e.getSQLState();
        if (codigo == 1045) {
            return "Acesso negado: usuário ou senha do banco incorretos (verifique o db.properties).";
        }
        if (codigo == 1049) {
            return "O banco atendimento_medico não existe. Execute o banco/schema.sql primeiro.";
        }
        if (estado.startsWith("08")) {
            return "Não foi possível alcançar o servidor MySQL. Ele está rodando em localhost:3306?";
        }
        return "Falha no banco de dados (código " + codigo + ").";
    }
}
