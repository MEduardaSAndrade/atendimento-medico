package br.edu.unifacisa.atendimento.model;

/**
 * Situações possíveis de uma consulta. Os valores no banco (coluna
 * consultas.status) são exatamente: 'agendada', 'realizada', 'cancelada'.
 */
public enum StatusConsulta {
    AGENDADA("agendada"),
    REALIZADA("realizada"),
    CANCELADA("cancelada");

    private final String valorBanco;

    StatusConsulta(String valorBanco) {
        this.valorBanco = valorBanco;
    }

    /** Texto gravado na coluna status do banco. */
    public String getValorBanco() {
        return valorBanco;
    }

    /** Converte o texto da coluna status para o enum. */
    public static StatusConsulta fromBanco(String valor) {
        if (valor == null) {
            throw new IllegalArgumentException("Status não pode ser nulo.");
        }
        for (StatusConsulta s : values()) {
            if (s.valorBanco.equalsIgnoreCase(valor.trim())) {
                return s;
            }
        }
        throw new IllegalArgumentException("Status inválido: " + valor
                + ". Use agendada, realizada ou cancelada.");
    }
}
