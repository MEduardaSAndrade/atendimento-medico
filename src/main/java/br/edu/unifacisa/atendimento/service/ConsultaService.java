package br.edu.unifacisa.atendimento.service;

import br.edu.unifacisa.atendimento.dao.ConsultaDAO;
import br.edu.unifacisa.atendimento.dao.UsuarioDAO;
import br.edu.unifacisa.atendimento.exception.RegraNegocioException;
import br.edu.unifacisa.atendimento.model.Consulta;
import br.edu.unifacisa.atendimento.model.Medico;
import br.edu.unifacisa.atendimento.model.Paciente;
import br.edu.unifacisa.atendimento.model.Usuario;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * Casos de uso das consultas. Valida as regras de negócio (RN02 a RN06)
 * antes de chamar o DAO (RF06, RF07).
 */
public class ConsultaService {

    private static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final ConsultaDAO consultaDAO;
    private final UsuarioDAO usuarioDAO;
    private final Clock relogio;

    public ConsultaService() {
        this(new ConsultaDAO(), new UsuarioDAO(), Clock.systemDefaultZone());
    }

    /** Construtor usado nos testes: permite trocar os DAOs e fixar o "agora". */
    public ConsultaService(ConsultaDAO consultaDAO, UsuarioDAO usuarioDAO, Clock relogio) {
        this.consultaDAO = consultaDAO;
        this.usuarioDAO = usuarioDAO;
        this.relogio = relogio;
    }

    // ============================================================ agendar

    /** Agenda a partir dos ids (usado pelo menu). */
    public Consulta agendar(int pacienteId, int medicoId, LocalDateTime dataHora) {
        Usuario p = usuarioDAO.buscarPorId(pacienteId)
                .orElseThrow(() -> new RegraNegocioException("Paciente #" + pacienteId + " não encontrado."));
        Usuario m = usuarioDAO.buscarPorId(medicoId)
                .orElseThrow(() -> new RegraNegocioException("Médico #" + medicoId + " não encontrado."));
        // RN02: os papéis precisam bater com o perfil gravado no banco
        if (!(p instanceof Paciente paciente)) {
            throw new RegraNegocioException(p.getNome() + " não tem perfil de paciente.");
        }
        if (!(m instanceof Medico medico)) {
            throw new RegraNegocioException(m.getNome() + " não tem perfil de médico.");
        }
        return agendar(paciente, medico, dataHora);
    }

    /** RN02, RN03 e RN04. A consulta nasce com status AGENDADA. */
    public Consulta agendar(Paciente paciente, Medico medico, LocalDateTime dataHora) {
        if (paciente == null || medico == null) {
            throw new RegraNegocioException("Informe o paciente e o médico da consulta.");
        }
        if (dataHora == null) {
            throw new RegraNegocioException("A data e a hora da consulta são obrigatórias.");
        }
        LocalDateTime horario = dataHora.truncatedTo(ChronoUnit.MINUTES);
        // RN03
        if (!horario.isAfter(LocalDateTime.now(relogio))) {
            throw new RegraNegocioException("A consulta só pode ser agendada para data e hora futuras ("
                    + horario.format(FORMATO) + " já passou).");
        }
        // RN04 (o UNIQUE do banco é a segunda barreira)
        if (consultaDAO.existeConsultaNoHorario(medico.getId(), horario)) {
            throw new RegraNegocioException(medico.getNome() + " já tem uma consulta em "
                    + horario.format(FORMATO) + ". Escolha outro horário.");
        }
        return consultaDAO.inserir(new Consulta(paciente, medico, horario));
    }

    // ============================================ mudanças de situação

    /** RN05: só consultas agendadas podem ser canceladas. */
    public Consulta cancelar(int consultaId) {
        Consulta c = buscarObrigatoria(consultaId);
        c.cancelar();
        consultaDAO.atualizar(c);
        return c;
    }

    /** RN05 e RN06: só o médico da consulta registra, com observações. */
    public Consulta registrarAtendimento(int consultaId, Medico medico, String observacoes) {
        Consulta c = buscarObrigatoria(consultaId);
        c.registrarAtendimento(medico, observacoes);
        consultaDAO.atualizar(c);
        return c;
    }

    // ============================================================ consultas

    public Consulta buscarObrigatoria(int consultaId) {
        return consultaDAO.buscarPorId(consultaId)
                .orElseThrow(() -> new RegraNegocioException("Consulta #" + consultaId + " não encontrada."));
    }

    public List<Consulta> listarTodas() {
        return consultaDAO.listarTodos();
    }

    public List<Consulta> listarPorMedico(int medicoId) {
        return consultaDAO.listarPorMedico(medicoId);
    }

    public List<Consulta> listarPorPaciente(int pacienteId) {
        return consultaDAO.listarPorPaciente(pacienteId);
    }

    public List<Consulta> listarPorData(LocalDate data) {
        if (data == null) {
            throw new RegraNegocioException("Informe a data.");
        }
        return consultaDAO.listarPorData(data);
    }
}
