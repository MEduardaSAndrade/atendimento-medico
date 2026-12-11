package br.edu.unifacisa.atendimento.dao;

import br.edu.unifacisa.atendimento.db.ConexaoBD;
import br.edu.unifacisa.atendimento.exception.PersistenciaException;
import br.edu.unifacisa.atendimento.model.Medico;
import br.edu.unifacisa.atendimento.model.Paciente;
import br.edu.unifacisa.atendimento.model.Perfil;
import br.edu.unifacisa.atendimento.model.Secretaria;
import br.edu.unifacisa.atendimento.model.Usuario;
import br.edu.unifacisa.atendimento.util.SenhaUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * DAO da tabela usuarios. Herança mapeada em tabela única: a coluna perfil
 * decide se a linha vira um Medico, uma Secretaria ou um Paciente.
 * Todo SQL usa PreparedStatement (RNF01) e try-with-resources (RNF02).
 */
public class UsuarioDAO implements Dao<Usuario> {

    private static final String COLUNAS =
            "id, nome, email, senha, perfil, crm, especialidade, cpf, telefone, criado_em";

    private static final String SQL_INSERIR =
            "INSERT INTO usuarios (nome, email, senha, perfil, crm, especialidade, cpf, telefone) "
            + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
    private static final String SQL_ATUALIZAR =
            "UPDATE usuarios SET nome = ?, email = ?, perfil = ?, crm = ?, especialidade = ?, "
            + "cpf = ?, telefone = ? WHERE id = ?";
    private static final String SQL_ALTERAR_SENHA =
            "UPDATE usuarios SET senha = ? WHERE id = ?";
    private static final String SQL_EXCLUIR = "DELETE FROM usuarios WHERE id = ?";
    private static final String SQL_POR_ID = "SELECT " + COLUNAS + " FROM usuarios WHERE id = ?";
    private static final String SQL_POR_EMAIL = "SELECT " + COLUNAS + " FROM usuarios WHERE email = ?";
    private static final String SQL_POR_CPF = "SELECT " + COLUNAS + " FROM usuarios WHERE cpf = ?";
    private static final String SQL_TODOS = "SELECT " + COLUNAS + " FROM usuarios ORDER BY nome";
    private static final String SQL_POR_PERFIL =
            "SELECT " + COLUNAS + " FROM usuarios WHERE perfil = ? ORDER BY nome";

    // ============================================================== CRUD

    /**
     * Insere o usuário. A senha é convertida em hash BCrypt antes do INSERT
     * (RN07); o objeto passa a guardar o hash e o id gerado.
     */
    @Override
    public Usuario inserir(Usuario u) {
        String senha = SenhaUtil.ehHash(u.getSenha()) ? u.getSenha() : SenhaUtil.gerarHash(u.getSenha());
        try (Connection conn = ConexaoBD.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_INSERIR, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, u.getNome());
            ps.setString(2, u.getEmail());
            ps.setString(3, senha);
            ps.setString(4, u.getPerfil().getValorBanco());
            preencherColunasDoPerfil(ps, 5, u);
            ps.executeUpdate();
            try (ResultSet chaves = ps.getGeneratedKeys()) {
                if (chaves.next()) {
                    u.setId(chaves.getInt(1));
                }
            }
            u.setSenha(senha);
            return u;
        } catch (SQLException e) {
            throw erro("cadastrar o usuário", e);
        }
    }

    /** Atualiza os dados cadastrais (a senha é trocada só por alterarSenha). */
    @Override
    public void atualizar(Usuario u) {
        try (Connection conn = ConexaoBD.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_ATUALIZAR)) {
            ps.setString(1, u.getNome());
            ps.setString(2, u.getEmail());
            ps.setString(3, u.getPerfil().getValorBanco());
            preencherColunasDoPerfil(ps, 4, u);
            ps.setInt(8, u.getId());
            if (ps.executeUpdate() == 0) {
                throw new PersistenciaException("Usuário #" + u.getId() + " não encontrado.");
            }
        } catch (SQLException e) {
            throw erro("atualizar o usuário", e);
        }
    }

    /** Troca a senha, gravando o novo hash BCrypt (RN07). */
    public void alterarSenha(int id, String novaSenha) {
        String hash = SenhaUtil.gerarHash(novaSenha);
        try (Connection conn = ConexaoBD.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_ALTERAR_SENHA)) {
            ps.setString(1, hash);
            ps.setInt(2, id);
            if (ps.executeUpdate() == 0) {
                throw new PersistenciaException("Usuário #" + id + " não encontrado.");
            }
        } catch (SQLException e) {
            throw erro("alterar a senha", e);
        }
    }

    @Override
    public void excluir(int id) {
        try (Connection conn = ConexaoBD.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_EXCLUIR)) {
            ps.setInt(1, id);
            if (ps.executeUpdate() == 0) {
                throw new PersistenciaException("Usuário #" + id + " não encontrado.");
            }
        } catch (SQLException e) {
            throw erro("excluir o usuário", e);
        }
    }

    @Override
    public Optional<Usuario> buscarPorId(int id) {
        return buscarUm(SQL_POR_ID, id);
    }

    /** Busca pelo e-mail (comparado em minúsculas, como é gravado - RN01). */
    public Optional<Usuario> buscarPorEmail(String email) {
        if (email == null || email.isBlank()) {
            return Optional.empty();
        }
        return buscarUm(SQL_POR_EMAIL, email.trim().toLowerCase());
    }

    public Optional<Usuario> buscarPorCpf(String cpf) {
        if (cpf == null || cpf.isBlank()) {
            return Optional.empty();
        }
        return buscarUm(SQL_POR_CPF, cpf.replaceAll("\\D", ""));
    }

    @Override
    public List<Usuario> listarTodos() {
        return buscarVarios(SQL_TODOS, null);
    }

    public List<Usuario> listarPorPerfil(Perfil perfil) {
        return buscarVarios(SQL_POR_PERFIL, perfil.getValorBanco());
    }

    // ============================================== mapeamento O-R

    /**
     * Cria a subclasse certa a partir da coluna perfil (polimorfismo).
     * O prefixo permite reaproveitar o método nos JOINs do ConsultaDAO
     * (ex.: "p_" para as colunas do paciente, "m_" para as do médico).
     * Colunas NULL (ex.: usuário cadastrado pela API REST sem CPF) são ignoradas.
     */
    static Usuario criarUsuario(ResultSet rs, String prefixo) throws SQLException {
        Perfil perfil = Perfil.fromBanco(rs.getString(prefixo + "perfil"));
        Usuario u = switch (perfil) {
            case MEDICO -> {
                Medico m = new Medico();
                String crm = rs.getString(prefixo + "crm");
                String esp = rs.getString(prefixo + "especialidade");
                if (crm != null) m.setCrm(crm);
                if (esp != null) m.setEspecialidade(esp);
                yield m;
            }
            case PACIENTE -> {
                Paciente p = new Paciente();
                String cpf = rs.getString(prefixo + "cpf");
                if (cpf != null) p.setCpf(cpf);
                p.setTelefone(rs.getString(prefixo + "telefone"));
                yield p;
            }
            case SECRETARIA -> new Secretaria();
        };
        u.setId(rs.getInt(prefixo + "id"));
        u.setNome(rs.getString(prefixo + "nome"));
        u.setEmail(rs.getString(prefixo + "email"));
        u.setSenha(rs.getString(prefixo + "senha"));
        Timestamp criado = rs.getTimestamp(prefixo + "criado_em");
        if (criado != null) {
            u.setCriadoEm(criado.toLocalDateTime());
        }
        return u;
    }

    /** Preenche crm, especialidade, cpf e telefone (NULL quando não se aplicam ao perfil). */
    private static void preencherColunasDoPerfil(PreparedStatement ps, int inicio, Usuario u)
            throws SQLException {
        String crm = null, especialidade = null, cpf = null, telefone = null;
        if (u instanceof Medico m) {
            crm = m.getCrm();
            especialidade = m.getEspecialidade();
        } else if (u instanceof Paciente p) {
            cpf = p.getCpf();
            telefone = p.getTelefone();
        }
        definirTexto(ps, inicio, crm);
        definirTexto(ps, inicio + 1, especialidade);
        definirTexto(ps, inicio + 2, cpf);
        definirTexto(ps, inicio + 3, telefone);
    }

    private static void definirTexto(PreparedStatement ps, int indice, String valor) throws SQLException {
        if (valor == null) {
            ps.setNull(indice, Types.VARCHAR);
        } else {
            ps.setString(indice, valor);
        }
    }

    private Optional<Usuario> buscarUm(String sql, Object parametro) {
        try (Connection conn = ConexaoBD.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setObject(1, parametro);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(criarUsuario(rs, "")) : Optional.empty();
            }
        } catch (SQLException e) {
            throw erro("buscar o usuário", e);
        }
    }

    private List<Usuario> buscarVarios(String sql, String parametro) {
        List<Usuario> lista = new ArrayList<>();
        try (Connection conn = ConexaoBD.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (parametro != null) {
                ps.setString(1, parametro);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(criarUsuario(rs, ""));
                }
            }
        } catch (SQLException e) {
            throw erro("listar os usuários", e);
        }
        return lista;
    }

    /** Converte a SQLException em PersistenciaException sem expor o SQL (RN08). */
    private static PersistenciaException erro(String acao, SQLException e) {
        if (e.getErrorCode() == 1062) {
            return new PersistenciaException("Não foi possível " + acao
                    + ": já existe um usuário com esse e-mail ou CPF.", e);
        }
        if (e.getErrorCode() == 1451) {
            return new PersistenciaException("Não foi possível " + acao
                    + ": o usuário possui consultas vinculadas.", e);
        }
        return new PersistenciaException("Não foi possível " + acao + ". "
                + ConexaoBD.mensagemDeErro(e), e);
    }
}
