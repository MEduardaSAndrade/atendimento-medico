package br.edu.unifacisa.atendimento.model;

import br.edu.unifacisa.atendimento.exception.RegraNegocioException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

/** Regras RN02, RN05 e RN06 aplicadas pela própria classe Consulta. */
class ConsultaTest {

    private Medico medico;
    private Medico outroMedico;
    private Consulta consulta;

    @BeforeEach
    void preparar() {
        Paciente paciente = new Paciente("Paciente Teste", "paciente@teste.com", "senha123", "12345678909", null);
        paciente.setId(10);
        medico = new Medico("Dr. Teste", "medico@teste.com", "senha123", "CRM-PB 1", "Clínica");
        medico.setId(20);
        outroMedico = new Medico("Dra. Outra", "outra@teste.com", "senha123", "CRM-PB 2", "Pediatria");
        outroMedico.setId(21);
        consulta = new Consulta(paciente, medico, LocalDateTime.of(2030, 1, 10, 9, 0));
        consulta.setId(1);
    }

    @Test
    @DisplayName("RN02: consulta nova começa agendada")
    void consultaNovaComecaAgendada() {
        assertEquals(StatusConsulta.AGENDADA, consulta.getStatus());
    }

    @Test
    @DisplayName("RN02: data e hora são obrigatórias")
    void dataHoraObrigatoria() {
        assertThrows(IllegalArgumentException.class, () -> consulta.setDataHora(null));
    }

    @Test
    @DisplayName("RN05: agendada -> cancelada")
    void cancelaConsultaAgendada() {
        consulta.cancelar();
        assertEquals(StatusConsulta.CANCELADA, consulta.getStatus());
    }

    @Test
    @DisplayName("RN05: consulta cancelada não pode ser cancelada de novo")
    void naoCancelaConsultaCancelada() {
        consulta.cancelar();
        RegraNegocioException e = assertThrows(RegraNegocioException.class, consulta::cancelar);
        assertTrue(e.getMessage().contains("cancelada"));
    }

    @Test
    @DisplayName("RN05: consulta realizada não pode ser cancelada")
    void naoCancelaConsultaRealizada() {
        consulta.registrarAtendimento(medico, "Tudo bem.");
        assertThrows(RegraNegocioException.class, consulta::cancelar);
        assertEquals(StatusConsulta.REALIZADA, consulta.getStatus());
    }

    @Test
    @DisplayName("RN05: consulta cancelada não pode ser marcada como realizada")
    void naoRegistraAtendimentoDeConsultaCancelada() {
        consulta.cancelar();
        assertThrows(RegraNegocioException.class, () -> consulta.registrarAtendimento(medico, "Obs."));
        assertEquals(StatusConsulta.CANCELADA, consulta.getStatus());
        assertNull(consulta.getObservacoes());
    }

    @Test
    @DisplayName("RN05: consulta realizada não pode ser registrada de novo")
    void naoRegistraDuasVezes() {
        consulta.registrarAtendimento(medico, "Primeira.");
        assertThrows(RegraNegocioException.class, () -> consulta.registrarAtendimento(medico, "Segunda."));
        assertEquals("Primeira.", consulta.getObservacoes());
    }

    @Test
    @DisplayName("RN06: o médico da consulta registra o atendimento com observações")
    void medicoDaConsultaRegistraAtendimento() {
        consulta.registrarAtendimento(medico, "  Pressão normal.  ");
        assertEquals(StatusConsulta.REALIZADA, consulta.getStatus());
        assertEquals("Pressão normal.", consulta.getObservacoes());
    }

    @Test
    @DisplayName("RN06: outro médico não pode registrar o atendimento")
    void outroMedicoNaoRegistra() {
        RegraNegocioException e = assertThrows(RegraNegocioException.class,
                () -> consulta.registrarAtendimento(outroMedico, "Obs."));
        assertTrue(e.getMessage().contains("Só o médico da consulta"));
        assertEquals(StatusConsulta.AGENDADA, consulta.getStatus());
    }

    @Test
    @DisplayName("RN06: observações são obrigatórias para marcar como realizada")
    void observacoesObrigatorias() {
        assertThrows(RegraNegocioException.class, () -> consulta.registrarAtendimento(medico, "   "));
        assertThrows(RegraNegocioException.class, () -> consulta.registrarAtendimento(medico, null));
        assertEquals(StatusConsulta.AGENDADA, consulta.getStatus());
    }
}
