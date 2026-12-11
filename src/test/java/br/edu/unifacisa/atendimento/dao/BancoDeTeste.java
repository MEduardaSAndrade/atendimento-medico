package br.edu.unifacisa.atendimento.dao;

import br.edu.unifacisa.atendimento.db.ConexaoBD;

import java.sql.Connection;

import static org.junit.jupiter.api.Assumptions.assumeTrue;

/** Pula os testes de DAO (em vez de falhar) quando o MySQL não está acessível. */
final class BancoDeTeste {

    private BancoDeTeste() {
    }

    static void exigirBanco() {
        boolean disponivel;
        try (Connection c = ConexaoBD.getConnection()) {
            disponivel = c.isValid(2);
        } catch (Exception e) {
            disponivel = false;
        }
        assumeTrue(disponivel, "Banco atendimento_medico indisponível: configure o db.properties "
                + "e rode o schema.sql para executar os testes de DAO.");
    }
}
