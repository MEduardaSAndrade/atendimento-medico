package br.edu.unifacisa.atendimento.dao;

import br.edu.unifacisa.atendimento.db.ConexaoBD;
import br.edu.unifacisa.atendimento.exception.PersistenciaException;
import br.edu.unifacisa.atendimento.model.Consulta;
import br.edu.unifacisa.atendimento.model.Medico;
import br.edu.unifacisa.atendimento.model.Paciente;
import br.edu.unifacisa.atendimento.model.StatusConsulta;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * DAO da tabela consultas. Usa JOIN com usuarios (duas vezes: paciente e
 * médico) para montar os objetos Paciente e Medico de cada consulta.
 */
public class ConsultaDAO implements Dao<Consulta> {

    private static final String SELECT_COM_JOIN =
            "SELECT c.id, c.data_hora, c.status, c.observacoes, "
            + "p.id AS p_id, p.nome AS p_nome, p.email AS p_email, p.senha AS p_senha, "
            + "p.perfil AS p_perfil, p.crm AS p_crm, p.especialidade AS p_especialidade, "
            + "p.cpf AS p_cpf, p.telefone AS p_telefone, p.criado_em AS p_criado_em, "
            + "m.id AS m_id, m.nome AS m_nome, m.email AS m_email, m.senha AS m_senha, "
            + "m.perfil AS m_perfil, m.crm AS m_crm, m.especialidade AS m_especialidade, "
            + "m.cpf AS m_cpf, m.telefone AS m_telefone, m.criado_em AS m_criado_em "
            + "FROM consultas c "
            + "JOIN usuarios p ON p.id = c.paciente_id "
            + "JOIN usuarios m ON m.id = c.medico_id ";

    private static final String SQL_INSERIR =
            "INSERT INTO consultas (paciente_id, medico_id, data_hora, status, observacoes) "
            + "VALUES (?, ?, ?, ?, ?)";
    private static final String SQL_ATUALIZAR =
            "UPDATE consultas SET paciente_id = ?, medico_id = ?, data_hora = ?, status = ?, "
            + "observacoes = ? WHERE id = ?";
    private static final String SQL_EXCLUIR = "DELETE FROM consultas WHERE id = ?";
    private static final String SQL_POR_ID = SELECT_COM_JOIN + "WHERE c.id = ?";
    private static final String SQL_TODAS = SELECT_COM_JOIN + "ORDER BY c.data_hora";
    private static final String SQL_POR_MEDICO =
            SELECT_COM_JOIN + "WHERE c.medico_id = ? ORDER BY c.data_hora";
    private static final String SQL_POR_PACIENTE =
            SELECT_COM_JOIN + "WHERE c.paciente_id = ? ORDER BY c.data_hora";
    private static final String SQL_POR_DATA =
            SELECT_COM_JOIN + "WHERE c.data_hora >= ? AND c.data_hora < ? ORDER BY c.data_hora";
    private static final String SQL_HORARIO_OCUPADO =
            "SELECT COUNT(*) FROM consultas WHERE medico_id = ? AND data_hora = ?";
    private static final String SQL_CONTAR_POR_USUARIO =
            "SELECT COUNT(*) FROM consultas WHERE paciente_id = ? OR medico_id = ?";

    // ============================================================== CRUD

    @Override
    public Consulta inserir(Consulta c) {
        try (Connection conn = ConexaoBD.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_INSERIR, Statement.RETURN_GENERATED_KEYS)) {
            preencher(ps, c);
            ps.executeUpdate();
            try (ResultSet chaves = ps.getGeneratedKeys()) {
                if (chaves.next()) {
                    c.setId(chaves.getInt(1));
                }
            }
            return c;
        } catch (SQLException e) {
            throw erro("agendar a consulta", e);
        }
    }

    @Override
    public void atualizar(Consulta c) {
        try (Connection conn = ConexaoBD.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_ATUALIZAR)) {
            preencher(ps, c);
            ps.setInt(6, c.getId());
            if (ps.executeUpdate() == 0) {
                throw new PersistenciaException("Consulta #" + c.getId() + " não encontrada.");
            }
        } catch (SQLException e) {
            throw erro("atualizar a consulta", e);
        }
    }

    @Override
    public void excluir(int id) {
        try (Connection conn = ConexaoBD.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_EXCLUIR)) {
            ps.setInt(1, id);
            if (ps.executeUpdate() == 0) {
                throw new PersistenciaException("Consulta #" + id + " não encontrada.");
            }
        } catch (SQLException e) {
            throw erro("excluir a consulta", e);
        }
    }

    @Override
    public Optional<Consulta> buscarPorId(int id) {
        List<Consulta> r = consultar(SQL_POR_ID, id);
        return r.isEmpty() ? Optional.empty() : Optional.of(r.get(0));
    }

    @Override
    public List<Consulta> listarTodos() {
        return consultar(SQL_TODAS);
    }

    // ================================================= buscas específicas

    public List<Consulta> listarPorMedico(int medicoId) {
        return consultar(SQL_POR_MEDICO, medicoId);
    }

    public List<Consulta> listarPorPaciente(int pacienteId) {
        return consultar(SQL_POR_PACIENTE, pacienteId);
    }

    /** Consultas de um dia inteiro (00:00 até 23:59:59). */
    public List<Consulta> listarPorData(LocalDate data) {
        return consultar(SQL_POR_DATA,
                Timestamp.valueOf(data.atStartOfDay()),
                Timestamp.valueOf(data.plusDays(1).atStartOfDay()));
    }

    /**
     * RN04: indica se o médico já tem consulta nesse horário. Considera também
     * as canceladas, porque o UNIQUE (medico_id, data_hora) do banco vale para
     * qualquer status.
     */
    public boolean existeConsultaNoHorario(int medicoId, LocalDateTime dataHora) {
        return contar(SQL_HORARIO_OCUPADO, medicoId, Timestamp.valueOf(dataHora)) > 0;
    }

    /** Quantidade de consultas em que o usuário é paciente ou médico. */
    public int contarPorUsuario(int usuarioId) {
        return contar(SQL_CONTAR_POR_USUARIO, usuarioId, usuarioId);
    }

    // ===================================================== auxiliares

    private static void preencher(PreparedStatement ps, Consulta c) throws SQLException {
        ps.setInt(1, c.getPaciente().getId());
        ps.setInt(2, c.getMedico().getId());
        ps.setTimestamp(3, Timestamp.valueOf(c.getDataHora()));
        ps.setString(4, c.getStatus().getValorBanco());
        if (c.getObservacoes() == null) {
            ps.setNull(5, Types.LONGVARCHAR);
        } else {
            ps.setString(5, c.getObservacoes());
        }
    }

    private List<Consulta> consultar(String sql, Object... parametros) {
        List<Consulta> lista = new ArrayList<>();
        try (Connection conn = ConexaoBD.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            for (int i = 0; i < parametros.length; i++) {
                ps.setObject(i + 1, parametros[i]);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(criarConsulta(rs));
                }
            }
        } catch (SQLException e) {
            throw erro("listar as consultas", e);
        }
        return lista;
    }

    private int contar(String sql, Object... parametros) {
        try (Connection conn = ConexaoBD.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            for (int i = 0; i < parametros.length; i++) {
                ps.setObject(i + 1, parametros[i]);
            }
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            throw erro("consultar a agenda", e);
        }
    }

    /** Monta a consulta com os objetos Paciente e Medico vindos do JOIN. */
    private static Consulta criarConsulta(ResultSet rs) throws SQLException {
        Consulta c = new Consulta();
        c.setId(rs.getInt("id"));
        if (!(UsuarioDAO.criarUsuario(rs, "p_") instanceof Paciente paciente)
                || !(UsuarioDAO.criarUsuario(rs, "m_") instanceof Medico medico)) {
            throw new PersistenciaException("Consulta #" + c.getId()
                    + " com dados inconsistentes: paciente ou médico com perfil incorreto.");
        }
        c.setPaciente(paciente);
        c.setMedico(medico);
        c.setDataHora(rs.getTimestamp("data_hora").toLocalDateTime());
        c.setStatus(StatusConsulta.fromBanco(rs.getString("status")));
        c.setObservacoes(rs.getString("observacoes"));
        return c;
    }

    private static PersistenciaException erro(String acao, SQLException e) {
        if (e.getErrorCode() == 1062) {
            return new PersistenciaException("Não foi possível " + acao
                    + ": o médico já tem consulta nesse horário.", e);
        }
        if (e.getErrorCode() == 1452) {
            return new PersistenciaException("Não foi possível " + acao
                    + ": paciente ou médico inexistente.", e);
        }
        return new PersistenciaException("Não foi possível " + acao + ". "
                + ConexaoBD.mensagemDeErro(e), e);
    }
}
