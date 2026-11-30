package com.example.aula4.Repository;

import com.example.aula4.Model.Agendamento;
import com.example.aula4.Model.StatusAgendamento;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AgendamentoRepository extends JpaRepository<Agendamento, Long> {

    List<Agendamento> findAllByOrderByAgendaDataAscAgendaHorarioAsc();

    List<Agendamento> findByStatusOrderByAgendaDataAscAgendaHorarioAsc(StatusAgendamento status);

    List<Agendamento> findByPacienteIdOrderByAgendaDataAscAgendaHorarioAsc(Long pacienteId);

    List<Agendamento> findByAgendaMedicoIdOrderByAgendaDataAscAgendaHorarioAsc(Long medicoId);

    boolean existsByAgendaIdAndStatus(Long agendaId, StatusAgendamento status);
}
