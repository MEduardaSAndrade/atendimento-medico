package br.edu.unifacisa.atendimento.model;

import br.edu.unifacisa.atendimento.exception.RegraNegocioException;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Consulta médica. Associação: guarda os objetos Paciente e Medico,
 * não apenas os ids.
 *
 * Regra RN02: o paciente tem perfil paciente e o médico tem perfil médico
 * (garantido pelos tipos Paciente e Medico); data e hora obrigatórias;
 * status inicial agendada.
 *
 * Regras RN05 e RN06 (métodos cancelar e registrarAtendimento): a consulta só
 * sai de AGENDADA para REALIZADA ou CANCELADA; realizada e cancelada são
 * estados finais. Só o médico da consulta registra o atendimento, com
 * observações obrigatórias.
 */
public class Consulta {

    private static final DateTimeFormatter FORMATO =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private int id;
    private Paciente paciente;
    private Medico medico;
    private LocalDateTime dataHora;
    private StatusConsulta status = StatusConsulta.AGENDADA;
    private String observacoes;

    public Consulta() {
    }

    /** Nova consulta: sempre começa com status AGENDADA (RN02). */
    public Consulta(Paciente paciente, Medico medico, LocalDateTime dataHora) {
        setPaciente(paciente);
        setMedico(medico);
        setDataHora(dataHora);
        this.status = StatusConsulta.AGENDADA;
    }

    // ================================================== regras de negócio

    /** RN05: agendada -> cancelada. */
    public void cancelar() {
        verificarSeEstaAgendada("cancelada");
        this.status = StatusConsulta.CANCELADA;
    }

    /**
     * RN05 e RN06: agendada -> realizada, apenas pelo médico da consulta e com
     * observações preenchidas.
     */
    public void registrarAtendimento(Medico medicoQueAtendeu, String observacoes) {
        verificarSeEstaAgendada("marcada como realizada");
        if (medicoQueAtendeu == null || this.medico == null
                || medicoQueAtendeu.getId() != this.medico.getId()) {
            throw new RegraNegocioException(
                    "Só o médico da consulta (" + (medico != null ? medico.getNome() : "-")
                    + ") pode registrar o atendimento.");
        }
        if (observacoes == null || observacoes.isBlank()) {
            throw new RegraNegocioException(
                    "As observações são obrigatórias para marcar a consulta como realizada.");
        }
        this.observacoes = observacoes.trim();
        this.status = StatusConsulta.REALIZADA;
    }

    /** Realizada e cancelada são estados finais (RN05). */
    public boolean isFinalizada() {
        return status != StatusConsulta.AGENDADA;
    }

    private void verificarSeEstaAgendada(String acao) {
        if (isFinalizada()) {
            throw new RegraNegocioException("A consulta #" + id + " já está "
                    + status.getValorBanco() + " e não pode mais ser " + acao + ".");
        }
    }

    // ================================================== getters e setters

    public int getId() {
        return id;
    }

    public void setId(int id) {
        if (id < 0) {
            throw new IllegalArgumentException("O id não pode ser negativo.");
        }
        this.id = id;
    }

    public Paciente getPaciente() {
        return paciente;
    }

    public void setPaciente(Paciente paciente) {
        if (paciente == null) {
            throw new IllegalArgumentException("A consulta precisa de um paciente.");
        }
        this.paciente = paciente;
    }

    public Medico getMedico() {
        return medico;
    }

    public void setMedico(Medico medico) {
        if (medico == null) {
            throw new IllegalArgumentException("A consulta precisa de um médico.");
        }
        this.medico = medico;
    }

    public LocalDateTime getDataHora() {
        return dataHora;
    }

    public void setDataHora(LocalDateTime dataHora) {
        if (dataHora == null) {
            throw new IllegalArgumentException("A data e a hora da consulta são obrigatórias.");
        }
        this.dataHora = dataHora;
    }

    public StatusConsulta getStatus() {
        return status;
    }

    public void setStatus(StatusConsulta status) {
        if (status == null) {
            throw new IllegalArgumentException("O status da consulta é obrigatório.");
        }
        this.status = status;
    }

    public String getObservacoes() {
        return observacoes;
    }

    public void setObservacoes(String observacoes) {
        this.observacoes = (observacoes == null || observacoes.isBlank()) ? null : observacoes.trim();
    }

    @Override
    public String toString() {
        return String.format("Consulta #%d | %s | %s | Paciente: %s | Médico: %s (%s)%s",
                id,
                dataHora != null ? dataHora.format(FORMATO) : "-",
                status.getValorBanco().toUpperCase(),
                paciente != null ? paciente.getNome() : "-",
                medico != null ? medico.getNome() : "-",
                medico != null ? medico.getEspecialidade() : "-",
                observacoes != null ? " | Obs.: " + observacoes : "");
    }
}
