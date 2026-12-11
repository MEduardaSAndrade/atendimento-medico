package br.edu.unifacisa.atendimento.exception;

/**
 * Lançada quando uma regra de negócio é violada (RN08).
 * A mensagem é sempre em português e pode ser mostrada diretamente ao usuário.
 */
public class RegraNegocioException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public RegraNegocioException(String mensagem) {
        super(mensagem);
    }
}
