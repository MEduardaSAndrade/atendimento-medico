package br.edu.unifacisa.atendimento.exception;

import java.sql.SQLException;

/**
 * Falha de acesso ao banco de dados (RN08). Embrulha a SQLException original
 * (disponível em getCause() para quem for depurar), mas a mensagem é um texto
 * em português que não expõe o SQL ao usuário.
 */
public class PersistenciaException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public PersistenciaException(String mensagem, SQLException causa) {
        super(mensagem, causa);
    }

    public PersistenciaException(String mensagem) {
        super(mensagem);
    }
}
