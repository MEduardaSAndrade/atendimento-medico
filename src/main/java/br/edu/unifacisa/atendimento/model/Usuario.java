package br.edu.unifacisa.atendimento.model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.regex.Pattern;

/**
 * Superclasse abstrata dos três perfis do sistema (herança mapeada em
 * tabela única: a coluna perfil indica a subclasse).
 *
 * Regra RN01: nome obrigatório; e-mail obrigatório, válido e guardado em
 * minúsculas; senha com no mínimo 6 caracteres. A unicidade do e-mail é
 * garantida pelo UNIQUE da tabela usuarios.
 */
public abstract class Usuario {

    public static final int TAMANHO_MINIMO_SENHA = 6;
    private static final Pattern EMAIL_VALIDO =
            Pattern.compile("^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+$");
    protected static final DateTimeFormatter FORMATO_DATA =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private int id;
    private String nome;
    private String email;
    private String senha;
    private LocalDateTime criadoEm;

    protected Usuario() {
    }

    protected Usuario(String nome, String email, String senha) {
        setNome(nome);
        setEmail(email);
        setSenha(senha);
    }

    /** Cada subclasse informa o seu perfil (polimorfismo). */
    public abstract Perfil getPerfil();

    // ----------------------------------------------------------- getters/setters

    public int getId() {
        return id;
    }

    public void setId(int id) {
        if (id < 0) {
            throw new IllegalArgumentException("O id não pode ser negativo.");
        }
        this.id = id;
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        if (nome == null || nome.isBlank()) {
            throw new IllegalArgumentException("O nome é obrigatório.");
        }
        if (nome.trim().length() > 120) {
            throw new IllegalArgumentException("O nome deve ter no máximo 120 caracteres.");
        }
        this.nome = nome.trim();
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException("O e-mail é obrigatório.");
        }
        String normalizado = email.trim().toLowerCase();
        if (normalizado.length() > 160 || !EMAIL_VALIDO.matcher(normalizado).matches()) {
            throw new IllegalArgumentException("E-mail inválido: " + email);
        }
        this.email = normalizado;
    }

    public String getSenha() {
        return senha;
    }

    public void setSenha(String senha) {
        if (senha == null || senha.length() < TAMANHO_MINIMO_SENHA) {
            throw new IllegalArgumentException(
                    "A senha deve ter no mínimo " + TAMANHO_MINIMO_SENHA + " caracteres.");
        }
        this.senha = senha;
    }

    public LocalDateTime getCriadoEm() {
        return criadoEm;
    }

    public void setCriadoEm(LocalDateTime criadoEm) {
        this.criadoEm = criadoEm;
    }

    @Override
    public String toString() {
        // A senha nunca é exibida.
        return String.format("[%s] #%d %s <%s>%s",
                getPerfil().getValorBanco().toUpperCase(), id, nome, email,
                criadoEm != null ? " | criado em " + criadoEm.format(FORMATO_DATA) : "");
    }
}
