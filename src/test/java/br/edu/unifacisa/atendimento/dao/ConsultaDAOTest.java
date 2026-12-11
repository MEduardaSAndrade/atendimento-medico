package br.edu.unifacisa.atendimento.dao;

import br.edu.unifacisa.atendimento.exception.PersistenciaException;
import br.edu.unifacisa.atendimento.model.Consulta;
import br.edu.unifacisa.atendimento.model.Medico;
import br.edu.unifacisa.atendimento.model.Paciente;
import br.edu.unifacisa.atendimento.model.StatusConsulta;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/** Teste de integração do ConsultaDAO (JOIN e buscas específicas). */
class ConsultaDAOTest {

    private final UsuarioDAO usuarioDAO = new UsuarioDAO();
    private final ConsultaDAO dao = new ConsultaDAO();
    private Paciente paciente;
    private Medico medico;
    private Consulta consulta;
    private LocalDateTime horario;

    @BeforeEach
    void preparar() {
        BancoDeTeste.exigirBanco();
        String s = UUID.randomUUID().toString().substring(0, 8);
        String cpf = String.format("%011d", Math.abs(UUID.randomUUID().getMostSignificantBits()) % 100_000_000_000L);
        paciente = (Paciente) usuarioDAO.inserir(
                new Paciente("Paciente DAO", "pac." + s + "@teste.com", "senha123", cpf, null));
        medico = (Medico) usuarioDAO.inserir(
                new Medico("Dr. DAO", "med." + s + "@teste.com", "senha123", "CRM " + s, "Clínica"));
        // horário distante e único para não colidir com outros dados
        horario = LocalDateTime.of(2099, 1 + (int) (Math.random() * 12), 1 + (int) (Math.random() * 28), 8, 0);
        consulta = dao.inserir(new Consulta(paciente, medico, horario));
    }

    @AfterEach
    void limpar() {
        if (consulta != null && consulta.getId() > 0) {
            dao.listarPorMedico(medico.getId()).forEach(c -> dao.excluir(c.getId()));
        }
        if (paciente != null) usuarioDAO.excluir(paciente.getId());
        if (medico != null) usuarioDAO.excluir(medico.getId());
    }

    @Test
    @DisplayName("buscarPorId monta Paciente e Medico com JOIN")
    void buscarComJoin() {
        Consulta lida = dao.buscarPorId(consulta.getId()).orElseThrow();
        assertEquals("Paciente DAO", lida.getPaciente().getNome());
        assertEquals("Dr. DAO", lida.getMedico().getNome());
        assertEquals("Clínica", lida.getMedico().getEspecialidade());
        assertEquals(horario, lida.getDataHora());
        assertEquals(StatusConsulta.AGENDADA, lida.getStatus());
    }

    @Test
    @DisplayName("listar por médico, por paciente e por data")
    void listagens() {
        assertEquals(1, dao.listarPorMedico(medico.getId()).size());
        assertEquals(1, dao.listarPorPaciente(paciente.getId()).size());
        assertTrue(dao.listarPorData(horario.toLocalDate()).stream()
                .anyMatch(c -> c.getId() == consulta.getId()));
        assertTrue(dao.listarPorData(horario.toLocalDate().plusDays(1)).stream()
                .noneMatch(c -> c.getId() == consulta.getId()));
    }

    @Test
    @DisplayName("atualizar grava status e observações")
    void atualizar() {
        consulta.registrarAtendimento(medico, "Tudo certo.");
        dao.atualizar(consulta);
        Consulta lida = dao.buscarPorId(consulta.getId()).orElseThrow();
        assertEquals(StatusConsulta.REALIZADA, lida.getStatus());
        assertEquals("Tudo certo.", lida.getObservacoes());
    }

    @Test
    @DisplayName("RN04 no banco: horário ocupado é detectado e o UNIQUE barra a duplicata")
    void horarioOcupado() {
        assertTrue(dao.existeConsultaNoHorario(medico.getId(), horario));
        assertFalse(dao.existeConsultaNoHorario(medico.getId(), horario.plusHours(1)));
        PersistenciaException e = assertThrows(PersistenciaException.class,
                () -> dao.inserir(new Consulta(paciente, medico, horario)));
        assertTrue(e.getMessage().contains("já tem consulta"));
    }

    @Test
    @DisplayName("contarPorUsuario conta consultas como paciente ou médico")
    void contarPorUsuario() {
        assertEquals(1, dao.contarPorUsuario(paciente.getId()));
        assertEquals(1, dao.contarPorUsuario(medico.getId()));
    }
}
