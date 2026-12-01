package com.example.aula4.Service;

import com.example.aula4.Model.Agenda;
import com.example.aula4.Model.Medico;
import com.example.aula4.Model.StatusAgenda;
import com.example.aula4.Repository.AgendaRepository;
import com.example.aula4.Repository.MedicoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

@Service
public class AgendaService {

    private final AgendaRepository agendaRepository;
    private final MedicoRepository medicoRepository;

    public AgendaService(AgendaRepository agendaRepository, MedicoRepository medicoRepository) {
        this.agendaRepository = agendaRepository;
        this.medicoRepository = medicoRepository;
    }

    @Transactional(readOnly = true)
    public List<Agenda> listarDisponiveis() {
        return agendaRepository.findByStatusOrderByDataAscHorarioAsc(StatusAgenda.DISPONIVEL);
    }

    @Transactional(readOnly = true)
    public List<Agenda> listarTodas() {
        return agendaRepository.findAllByOrderByDataAscHorarioAsc();
    }

    @Transactional(readOnly = true)
    public List<Agenda> listarPorMedico(Long medicoId) {
        return agendaRepository.findByMedicoIdOrderByDataAscHorarioAsc(medicoId);
    }

    @Transactional(readOnly = true)
    public List<Agenda> filtrar(Long medicoId, LocalDate data, StatusAgenda status) {
        return agendaRepository.filtrar(medicoId, data, status);
    }

    @Transactional(readOnly = true)
    public Optional<Agenda> buscarPorId(Long id) {
        return agendaRepository.findById(id);
    }

    @Transactional
    public Agenda cadastrarDisponibilidade(Long medicoId, LocalDate data, LocalTime horario) {
        if (medicoId == null) {
            throw new IllegalArgumentException("Selecione um médico.");
        }
        if (data == null) {
            throw new IllegalArgumentException("Informe a data.");
        }
        if (horario == null) {
            throw new IllegalArgumentException("Informe o horário.");
        }

        Medico medico = medicoRepository.medico(medicoId);
        if (medico == null) {
            throw new IllegalArgumentException("Médico não encontrado.");
        }

        if (agendaRepository.existsByMedicoIdAndDataAndHorario(medicoId, data, horario)) {
            throw new IllegalArgumentException("Este médico já possui disponibilidade cadastrada para a data e horário informados.");
        }

        Agenda agenda = new Agenda(medico, data, horario);
        agenda.setStatus(StatusAgenda.DISPONIVEL);
        return agendaRepository.save(agenda);
    }
}
