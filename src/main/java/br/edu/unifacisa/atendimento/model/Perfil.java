package br.edu.unifacisa.atendimento.model;

/**
 * Perfis de usuário do sistema. Os valores no banco (coluna usuarios.perfil)
 * são exatamente: 'medico', 'secretaria', 'paciente'.
 */
public enum Perfil {
    MEDICO("medico"),
    SECRETARIA("secretaria"),
    PACIENTE("paciente");

    private final String valorBanco;

    Perfil(String valorBanco) {
        this.valorBanco = valorBanco;
    }

    /** Texto gravado na coluna perfil do banco. */
    public String getValorBanco() {
        return valorBanco;
    }

    /** Converte o texto da coluna perfil para o enum. */
    public static Perfil fromBanco(String valor) {
        if (valor == null) {
            throw new IllegalArgumentException("Perfil não pode ser nulo.");
        }
        for (Perfil p : values()) {
            if (p.valorBanco.equalsIgnoreCase(valor.trim())) {
                return p;
            }
        }
        throw new IllegalArgumentException("Perfil inválido: " + valor
                + ". Use medico, secretaria ou paciente.");
    }
}
