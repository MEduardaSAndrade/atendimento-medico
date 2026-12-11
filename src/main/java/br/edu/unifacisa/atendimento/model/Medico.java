package br.edu.unifacisa.atendimento.model;

/** Médico: atende e registra as observações das suas consultas. */
public class Medico extends Usuario {

    private String crm;
    private String especialidade;

    public Medico() {
    }

    public Medico(String nome, String email, String senha, String crm, String especialidade) {
        super(nome, email, senha);
        setCrm(crm);
        setEspecialidade(especialidade);
    }

    @Override
    public Perfil getPerfil() {
        return Perfil.MEDICO;
    }

    public String getCrm() {
        return crm;
    }

    public void setCrm(String crm) {
        if (crm == null || crm.isBlank()) {
            throw new IllegalArgumentException("O CRM do médico é obrigatório.");
        }
        if (crm.trim().length() > 20) {
            throw new IllegalArgumentException("O CRM deve ter no máximo 20 caracteres.");
        }
        this.crm = crm.trim();
    }

    public String getEspecialidade() {
        return especialidade;
    }

    public void setEspecialidade(String especialidade) {
        if (especialidade == null || especialidade.isBlank()) {
            throw new IllegalArgumentException("A especialidade do médico é obrigatória.");
        }
        if (especialidade.trim().length() > 80) {
            throw new IllegalArgumentException("A especialidade deve ter no máximo 80 caracteres.");
        }
        this.especialidade = especialidade.trim();
    }

    @Override
    public String toString() {
        return super.toString() + " | CRM: " + (crm != null ? crm : "-")
                + " | " + (especialidade != null ? especialidade : "-");
    }
}
