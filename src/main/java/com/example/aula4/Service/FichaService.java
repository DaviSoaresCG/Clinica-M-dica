package com.example.aula4.Service;

import com.example.aula4.Model.Agenda;
import com.example.aula4.Model.Agendamento;
import com.example.aula4.Model.Consulta;
import com.example.aula4.Model.Medico;
import com.example.aula4.Model.Paciente;
import com.example.aula4.Model.StatusAgenda;
import com.example.aula4.Model.StatusAgendamento;
import com.example.aula4.Repository.AgendaRepository;
import com.example.aula4.Repository.AgendamentoRepository;
import com.example.aula4.Repository.ConsultaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

@Service
public class FichaService {

    private final ConsultaRepository consultaRepository;
    private final AgendamentoRepository agendamentoRepository;
    private final AgendaRepository agendaRepository;
    private final ValorConsultaMedicoService valorConsultaMedicoService;

    public FichaService(ConsultaRepository consultaRepository,
                        AgendamentoRepository agendamentoRepository,
                        AgendaRepository agendaRepository,
                        ValorConsultaMedicoService valorConsultaMedicoService) {
        this.consultaRepository = consultaRepository;
        this.agendamentoRepository = agendamentoRepository;
        this.agendaRepository = agendaRepository;
        this.valorConsultaMedicoService = valorConsultaMedicoService;
    }

    @Transactional(readOnly = true)
    public FichaPaciente montarFichaPaciente(Paciente paciente, Long medicoEscopoId) {
        List<Consulta> consultas = consultaRepository.filtrar(medicoEscopoId, paciente.getId(), null, null);
        List<Agendamento> proximosAgendamentos = agendamentoRepository.filtrar(
                medicoEscopoId, paciente.getId(), null, StatusAgendamento.AGENDADO);

        BigDecimal valorTotal = somarValores(consultas);
        LocalDateTime ultimaConsulta = consultas.stream()
                .map(Consulta::getDate)
                .filter(Objects::nonNull)
                .findFirst()
                .orElse(null);
        LocalDateTime proximoAgendamento = proximosAgendamentos.stream()
                .map(Agendamento::getAgenda)
                .filter(Objects::nonNull)
                .map(Agenda::getDataHora)
                .filter(Objects::nonNull)
                .findFirst()
                .orElse(null);

        return new FichaPaciente(
                paciente,
                medicoEscopoId != null,
                consultas.size(),
                valorTotal,
                proximosAgendamentos.size(),
                ultimaConsulta,
                proximoAgendamento,
                List.copyOf(proximosAgendamentos),
                List.copyOf(consultas)
        );
    }

    @Transactional(readOnly = true)
    public FichaMedico montarFichaMedico(Medico medico) {
        List<Consulta> consultas = consultaRepository.filtrar(medico.getId(), null, null, null);
        List<Agendamento> proximosAgendamentos = agendamentoRepository.filtrar(
                medico.getId(), null, null, StatusAgendamento.AGENDADO);

        BigDecimal valorVigente = valorConsultaMedicoService.obterValorVigente(medico.getId())
                .setScale(2, RoundingMode.HALF_UP);
        BigDecimal faturamentoTotal = somarValores(consultas);
        long horariosDisponiveis = agendaRepository.countByMedicoIdAndStatus(medico.getId(), StatusAgenda.DISPONIVEL);
        long pacientesUnicos = consultas.stream()
                .map(Consulta::getPaciente)
                .filter(Objects::nonNull)
                .map(Paciente::getId)
                .filter(Objects::nonNull)
                .distinct()
                .count();

        return new FichaMedico(
                medico,
                valorVigente,
                consultas.size(),
                faturamentoTotal,
                proximosAgendamentos.size(),
                horariosDisponiveis,
                pacientesUnicos,
                List.copyOf(proximosAgendamentos),
                List.copyOf(consultas)
        );
    }

    private BigDecimal somarValores(List<Consulta> consultas) {
        return consultas.stream()
                .map(Consulta::getValue)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
    }

    public record FichaPaciente(
            Paciente paciente,
            boolean escopoRestritoMedico,
            int totalConsultas,
            BigDecimal valorTotalConsultas,
            int totalAgendamentosPendentes,
            LocalDateTime ultimaConsulta,
            LocalDateTime proximoAgendamento,
            List<Agendamento> proximosAgendamentos,
            List<Consulta> consultas
    ) {
    }

    public record FichaMedico(
            Medico medico,
            BigDecimal valorVigenteConsulta,
            int totalConsultas,
            BigDecimal faturamentoTotal,
            int totalAgendamentosPendentes,
            long horariosDisponiveis,
            long pacientesUnicosAtendidos,
            List<Agendamento> proximosAgendamentos,
            List<Consulta> consultas
    ) {
    }
}
