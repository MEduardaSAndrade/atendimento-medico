package br.edu.unifacisa.atendimento.service;

import br.edu.unifacisa.atendimento.dao.ConsultaDAO;
import br.edu.unifacisa.atendimento.dao.UsuarioDAO;
import br.edu.unifacisa.atendimento.exception.RegraNegocioException;
import br.edu.unifacisa.atendimento.model.Consulta;
import br.edu.unifacisa.atendimento.model.Medico;
import br.edu.unifacisa.atendimento.model.Paciente;
import br.edu.unifacisa.atendimento.model.StatusConsulta;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Regras RN03 a RN06 no ConsultaService. Usa um ConsultaDAO em memória e um
 * relógio fixo, então não depende do banco nem da data em que roda.
 */
class ConsultaServiceTest {

    private static final ZoneId FUSO = ZoneId.of("America/Fortaleza");
    private static final LocalDateTime AGORA = LocalDateTime.of(2026, 12, 9, 14, 0);

    private ConsultaDAOEmMemoria dao;
    private ConsultaService service;
    private Paciente paciente;
    private Medico medico;
    private Medico outroMedico;

    @BeforeEach
    void preparar() {
        dao = new ConsultaDAOEmMemoria();
        Clock relogio = Clock.fixed(AGORA.atZone(FUSO).toInstant(), FUSO);
        service = new ConsultaService(dao, new UsuarioDAO(), relogio);

        paciente = new Paciente("Paciente", "p@teste.com", "senha123", "12345678909", null);
        paciente.setId(1);
        medico = new Medico("Dr. Um", "m1@teste.com", "senha123", "CRM 1", "Clínica");
        medico.setId(2);
        outroMedico = new Medico("Dra. Dois", "m2@teste.com", "senha123", "CRM 2", "Pediatria");
        outroMedico.setId(3);
    }

    // ------------------------------------------------------------- RN03

    @Test
    @DisplayName("RN03: agenda em data e hora futuras com status agendada")
    void agendaNoFuturo() {
        Consulta c = service.agendar(paciente, medico, AGORA.plusDays(1));
        assertTrue(c.getId() > 0);
        assertEquals(StatusConsulta.AGENDADA, c.getStatus());
        assertEquals(1, dao.consultas.size());
    }

    @Test
    @DisplayName("RN03: recusa horário no passado")
    void recusaPassado() {
        RegraNegocioException e = assertThrows(RegraNegocioException.class,
                () -> service.agendar(paciente, medico, AGORA.minusMinutes(1)));
        assertTrue(e.getMessage().contains("futuras"));
        assertTrue(dao.consultas.isEmpty());
    }

    @Test
    @DisplayName("RN03: recusa exatamente o horário atual")
    void recusaAgora() {
        assertThrows(RegraNegocioException.class, () -> service.agendar(paciente, medico, AGORA));
    }

    @Test
    @DisplayName("RN02: recusa agendamento sem data e hora")
    void recusaSemData() {
        assertThrows(RegraNegocioException.class, () -> service.agendar(paciente, medico, null));
    }

    // ------------------------------------------------------------- RN04

    @Test
    @DisplayName("RN04: mesmo médico não pode ter duas consultas no mesmo horário")
    void recusaConflitoDeHorario() {
        LocalDateTime horario = AGORA.plusDays(2).withHour(9).withMinute(0);
        service.agendar(paciente, medico, horario);
        RegraNegocioException e = assertThrows(RegraNegocioException.class,
                () -> service.agendar(paciente, medico, horario.plusSeconds(30)));
        assertTrue(e.getMessage().contains("já tem uma consulta"));
        assertEquals(1, dao.consultas.size());
    }

    @Test
    @DisplayName("RN04: médicos diferentes podem atender no mesmo horário")
    void medicosDiferentesMesmoHorario() {
        LocalDateTime horario = AGORA.plusDays(2);
        service.agendar(paciente, medico, horario);
        assertDoesNotThrow(() -> service.agendar(paciente, outroMedico, horario));
    }

    @Test
    @DisplayName("RN04: o mesmo médico pode atender em outro horário")
    void mesmoMedicoOutroHorario() {
        service.agendar(paciente, medico, AGORA.plusDays(2));
        assertDoesNotThrow(() -> service.agendar(paciente, medico, AGORA.plusDays(2).plusMinutes(30)));
    }

    // ------------------------------------------------------- RN05 / RN06

    @Test
    @DisplayName("RN05: cancelar grava a consulta como cancelada; não cancela duas vezes")
    void cancelarPeloService() {
        Consulta c = service.agendar(paciente, medico, AGORA.plusDays(1));
        service.cancelar(c.getId());
        assertEquals(StatusConsulta.CANCELADA, dao.consultas.get(0).getStatus());
        assertThrows(RegraNegocioException.class, () -> service.cancelar(c.getId()));
    }

    @Test
    @DisplayName("RN06: só o médico da consulta registra; depois ela fica realizada")
    void registrarAtendimentoPeloService() {
        Consulta c = service.agendar(paciente, medico, AGORA.plusDays(1));
        assertThrows(RegraNegocioException.class,
                () -> service.registrarAtendimento(c.getId(), outroMedico, "Obs."));
        service.registrarAtendimento(c.getId(), medico, "Paciente bem.");
        assertEquals(StatusConsulta.REALIZADA, dao.consultas.get(0).getStatus());
        assertThrows(RegraNegocioException.class, () -> service.cancelar(c.getId()));
    }

    @Test
    @DisplayName("Consulta inexistente gera mensagem clara")
    void consultaInexistente() {
        RegraNegocioException e = assertThrows(RegraNegocioException.class, () -> service.cancelar(999));
        assertTrue(e.getMessage().contains("não encontrada"));
    }

    // ------------------------------------------------------ DAO falso

    /** ConsultaDAO em memória: substitui o banco nos testes das regras. */
    static class ConsultaDAOEmMemoria extends ConsultaDAO {
        final List<Consulta> consultas = new ArrayList<>();
        private int proximoId = 1;

        @Override
        public Consulta inserir(Consulta c) {
            c.setId(proximoId++);
            consultas.add(c);
            return c;
        }

        @Override
        public void atualizar(Consulta c) {
            // os objetos já estão na lista; nada a fazer
        }

        @Override
        public Optional<Consulta> buscarPorId(int id) {
            return consultas.stream().filter(c -> c.getId() == id).findFirst();
        }

        @Override
        public List<Consulta> listarTodos() {
            return List.copyOf(consultas);
        }

        @Override
        public boolean existeConsultaNoHorario(int medicoId, LocalDateTime dataHora) {
            return consultas.stream().anyMatch(c ->
                    c.getMedico().getId() == medicoId && c.getDataHora().equals(dataHora));
        }
    }
}
