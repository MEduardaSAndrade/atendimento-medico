package br.edu.unifacisa.atendimento.model;

/** Paciente: acompanha as próprias consultas. */
public class Paciente extends Usuario {

    private String cpf;
    private String telefone;

    public Paciente() {
    }

    public Paciente(String nome, String email, String senha, String cpf, String telefone) {
        super(nome, email, senha);
        setCpf(cpf);
        setTelefone(telefone);
    }

    @Override
    public Perfil getPerfil() {
        return Perfil.PACIENTE;
    }

    public String getCpf() {
        return cpf;
    }

    /**
     * Aceita o CPF com ou sem pontuação e guarda só os 11 dígitos
     * (a coluna é CHAR(11)). Rejeita sequências repetidas (ex.: 00000000000).
     */
    public void setCpf(String cpf) {
        if (cpf == null || cpf.isBlank()) {
            throw new IllegalArgumentException("O CPF do paciente é obrigatório.");
        }
        String digitos = cpf.replaceAll("[.\\-\\s]", "");
        if (!digitos.matches("\\d{11}")) {
            throw new IllegalArgumentException("CPF inválido: deve ter 11 dígitos numéricos.");
        }
        if (digitos.chars().distinct().count() == 1) {
            throw new IllegalArgumentException("CPF inválido: dígitos todos iguais.");
        }
        this.cpf = digitos;
    }

    public String getTelefone() {
        return telefone;
    }

    /** Telefone é opcional; se informado, deve ter no máximo 20 caracteres. */
    public void setTelefone(String telefone) {
        if (telefone != null && telefone.trim().length() > 20) {
            throw new IllegalArgumentException("O telefone deve ter no máximo 20 caracteres.");
        }
        this.telefone = (telefone == null || telefone.isBlank()) ? null : telefone.trim();
    }

    /** CPF formatado como 000.000.000-00. */
    public String getCpfFormatado() {
        if (cpf == null) {
            return "";
        }
        return cpf.substring(0, 3) + "." + cpf.substring(3, 6) + "."
                + cpf.substring(6, 9) + "-" + cpf.substring(9);
    }

    @Override
    public String toString() {
        return super.toString() + " | CPF: " + getCpfFormatado()
                + (telefone != null ? " | Tel: " + telefone : "");
    }
}
