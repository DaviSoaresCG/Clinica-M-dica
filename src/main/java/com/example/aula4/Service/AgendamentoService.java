package com.example.aula4.Service;

import com.example.aula4.Model.Agenda;
import com.example.aula4.Model.Agendamento;
import com.example.aula4.Model.Consulta;
import com.example.aula4.Model.FormaPagamento;
import com.example.aula4.Model.Paciente;
import com.example.aula4.Model.Pessoa;
import com.example.aula4.Model.StatusAgenda;
import com.example.aula4.Model.StatusAgendamento;
import com.example.aula4.Model.Usuario;
import com.example.aula4.Repository.AgendaRepository;
import com.example.aula4.Repository.AgendamentoRepository;
import com.example.aula4.Repository.ConsultaRepository;
import com.example.aula4.Repository.PacienteRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;

@Service
public class AgendamentoService {

    public static final BigDecimal VALOR_PADRAO_CONSULTA = ValorConsultaMedicoService.VALOR_PADRAO_FALLBACK;
    private static final DateTimeFormatter FORMATO_DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final AgendamentoRepository agendamentoRepository;
    private final AgendaRepository agendaRepository;
    private final PacienteRepository pacienteRepository;
    private final ConsultaRepository consultaRepository;
    private final ValorConsultaMedicoService valorConsultaMedicoService;

    public AgendamentoService(AgendamentoRepository agendamentoRepository,
                              AgendaRepository agendaRepository,
                              PacienteRepository pacienteRepository,
                              ConsultaRepository consultaRepository,
                              ValorConsultaMedicoService valorConsultaMedicoService) {
        this.agendamentoRepository = agendamentoRepository;
        this.agendaRepository = agendaRepository;
        this.pacienteRepository = pacienteRepository;
        this.consultaRepository = consultaRepository;
        this.valorConsultaMedicoService = valorConsultaMedicoService;
    }

    @Transactional(readOnly = true)
    public List<Agendamento> listarTodos() {
        return agendamentoRepository.findAllByOrderByAgendaDataAscAgendaHorarioAsc();
    }

    @Transactional(readOnly = true)
    public List<Agendamento> filtrar(Long medicoId, Long pacienteId, LocalDate data, StatusAgendamento status) {
        return agendamentoRepository.filtrar(medicoId, pacienteId, data, status);
    }

    @Transactional(readOnly = true)
    public List<Agendamento> listarAguardandoConfirmacao() {
        return agendamentoRepository.findByStatusOrderByAgendaDataAscAgendaHorarioAsc(StatusAgendamento.AGENDADO);
    }

    @Transactional(readOnly = true)
    public List<Agendamento> listarAguardandoConfirmacaoHoje() {
        return agendamentoRepository.findByStatusAndAgendaDataOrderByAgendaHorarioAsc(
                StatusAgendamento.AGENDADO, LocalDate.now());
    }

    @Transactional(readOnly = true)
    public java.util.Set<Long> listarIdsAgendasRealizadas() {
        return agendamentoRepository.findByStatusOrderByAgendaDataAscAgendaHorarioAsc(StatusAgendamento.REALIZADO)
                .stream()
                .map(ag -> ag.getAgenda().getId())
                .collect(java.util.stream.Collectors.toSet());
    }

    @Transactional(readOnly = true)
    public List<Agendamento> listarPorPaciente(Long pacienteId) {
        return agendamentoRepository.findByPacienteIdOrderByAgendaDataAscAgendaHorarioAsc(pacienteId);
    }

    @Transactional(readOnly = true)
    public List<Agendamento> listarPorMedico(Long medicoId) {
        return agendamentoRepository.findByAgendaMedicoIdOrderByAgendaDataAscAgendaHorarioAsc(medicoId);
    }

    @Transactional(readOnly = true)
    public Optional<Agendamento> buscarPorId(Long id) {
        return agendamentoRepository.findById(id);
    }

    @Transactional(readOnly = true)
    public boolean medicoPossuiAgendamentoAtivoComPaciente(Long medicoId, Long pacienteId) {
        return agendamentoRepository.existsByAgendaMedicoIdAndPacienteIdAndStatusNot(
                medicoId, pacienteId, StatusAgendamento.CANCELADO);
    }

    @Transactional
    public Agendamento agendar(Long agendaId, Long pacienteId, FormaPagamento formaPagamento, BigDecimal valorPago) {
        if (agendaId == null) {
            throw new IllegalArgumentException("Selecione um horário da agenda.");
        }
        if (pacienteId == null) {
            throw new IllegalArgumentException("Selecione um paciente.");
        }

        Agenda agenda = agendaRepository.findById(agendaId)
                .orElseThrow(() -> new IllegalArgumentException("Horário de agenda não encontrado."));
        Paciente paciente = pacienteRepository.paciente(pacienteId);
        if (paciente == null) {
            throw new IllegalArgumentException("Paciente não encontrado.");
        }

        if (agenda.getStatus() != StatusAgenda.DISPONIVEL
                || agendamentoRepository.existsByAgendaIdAndStatus(agendaId, StatusAgendamento.AGENDADO)) {
            throw new IllegalStateException("Este horário não está disponível para agendamento.");
        }

        if (formaPagamento == null) {
            throw new IllegalArgumentException("Informe a forma de pagamento para concluir o agendamento.");
        }
        if (valorPago == null || valorPago.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Informe o valor total pago para concluir o agendamento.");
        }

        BigDecimal valorConsulta = valorConsultaMedicoService.obterValorVigente(agenda.getMedico().getId())
                .setScale(2, RoundingMode.HALF_UP);
        BigDecimal valorPagoNormalizado = valorPago.setScale(2, RoundingMode.HALF_UP);
        if (valorPagoNormalizado.compareTo(valorConsulta) != 0) {
            throw new IllegalArgumentException(
                    "O valor pago (R$ " + valorPagoNormalizado + ") não corresponde ao valor da consulta (R$ "
                            + valorConsulta + "). O agendamento não pode ser concluído.");
        }

        agenda.setStatus(StatusAgenda.AGENDADO);
        agendaRepository.save(agenda);

        Agendamento agendamento = new Agendamento(agenda, paciente);
        agendamento.setStatus(StatusAgendamento.AGENDADO);
        agendamento.setFormaPagamento(formaPagamento);
        agendamento.setValorPago(valorPagoNormalizado);
        return agendamentoRepository.save(agendamento);
    }

    @Transactional
    public Consulta confirmarPresenca(Long agendamentoId, BigDecimal valor, String observacao) {
        Agendamento agendamento = agendamentoRepository.findById(agendamentoId)
                .orElseThrow(() -> new IllegalArgumentException("Agendamento não encontrado."));

        if (agendamento.getStatus() == StatusAgendamento.REALIZADO) {
            throw new IllegalStateException("A presença para este agendamento já foi confirmada.");
        }
        if (agendamento.getStatus() == StatusAgendamento.CANCELADO) {
            throw new IllegalStateException("Não é possível confirmar presença de um agendamento cancelado.");
        }
        if (!agendamento.isDiaDoAgendamento()) {
            String dataAgendada = agendamento.getAgenda().getData().format(FORMATO_DATA);
            throw new IllegalStateException(
                    "A confirmação de presença só pode ser realizada no dia do agendamento (" + dataAgendada + ").");
        }

        BigDecimal valorPadrao = agendamento.getValorPago() != null
                ? agendamento.getValorPago()
                : valorConsultaMedicoService.obterValorVigente(agendamento.getAgenda().getMedico().getId());
        BigDecimal valorConsulta = valor != null ? valor : valorPadrao;
        if (valorConsulta.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("O valor da consulta deve ser maior que zero.");
        }

        if (observacao != null && observacao.length() > 255) {
            throw new IllegalArgumentException("A observação deve ter no máximo 255 caracteres.");
        }

        Consulta consulta = new Consulta();
        consulta.setAgendamento(agendamento);
        consulta.setMedico(agendamento.getAgenda().getMedico());
        consulta.setPaciente(agendamento.getPaciente());
        consulta.setDate(agendamento.getAgenda().getDataHora());
        consulta.setValue(valorConsulta);
        consulta.setObservation(observacao != null ? observacao.trim() : null);

        consultaRepository.save(consulta);

        agendamento.setStatus(StatusAgendamento.REALIZADO);
        agendamento.setConsulta(consulta);
        agendamentoRepository.save(agendamento);

        return consulta;
    }

    @Transactional
    public Agendamento cancelar(Long agendamentoId, Usuario usuarioLogado, boolean podeCancelarQualquer) {
        Agendamento agendamento = agendamentoRepository.findById(agendamentoId)
                .orElseThrow(() -> new IllegalArgumentException("Agendamento não encontrado."));

        if (!podeCancelarQualquer) {
            Pessoa pessoaLogada = usuarioLogado != null ? usuarioLogado.getPessoa() : null;
            if (pessoaLogada == null || !pessoaLogada.getId().equals(agendamento.getPaciente().getId())) {
                throw new AccessDeniedException("Você só pode cancelar os seus próprios agendamentos.");
            }
        }

        if (agendamento.getStatus() == StatusAgendamento.REALIZADO) {
            throw new IllegalStateException("Não é possível cancelar um agendamento já realizado.");
        }
        if (agendamento.getStatus() == StatusAgendamento.CANCELADO) {
            throw new IllegalStateException("Este agendamento já está cancelado.");
        }

        agendamento.setStatus(StatusAgendamento.CANCELADO);
        Agenda agenda = agendamento.getAgenda();
        agenda.setStatus(StatusAgenda.DISPONIVEL);

        agendaRepository.save(agenda);
        return agendamentoRepository.save(agendamento);
    }
}
