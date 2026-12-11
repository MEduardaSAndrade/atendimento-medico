package br.edu.unifacisa.atendimento.model;

/** Secretária: cadastra pacientes e agenda consultas. Sem atributos próprios. */
public class Secretaria extends Usuario {

    public Secretaria() {
    }

    public Secretaria(String nome, String email, String senha) {
        super(nome, email, senha);
    }

    @Override
    public Perfil getPerfil() {
        return Perfil.SECRETARIA;
    }

    @Override
    public String toString() {
        return super.toString() + " | Secretaria";
    }
}
