package com.example.aula4.Repository;

import com.example.aula4.Model.Agendamento;
import com.example.aula4.Model.StatusAgendamento;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface AgendamentoRepository extends JpaRepository<Agendamento, Long> {

    List<Agendamento> findAllByOrderByAgendaDataAscAgendaHorarioAsc();

    List<Agendamento> findByStatusOrderByAgendaDataAscAgendaHorarioAsc(StatusAgendamento status);

    List<Agendamento> findByStatusAndAgendaDataOrderByAgendaHorarioAsc(StatusAgendamento status, LocalDate data);

    List<Agendamento> findByPacienteIdOrderByAgendaDataAscAgendaHorarioAsc(Long pacienteId);

    List<Agendamento> findByAgendaMedicoIdOrderByAgendaDataAscAgendaHorarioAsc(Long medicoId);

    boolean existsByAgendaIdAndStatus(Long agendaId, StatusAgendamento status);

    boolean existsByAgendaMedicoIdAndPacienteIdAndStatusNot(Long medicoId, Long pacienteId, StatusAgendamento status);

    @Query("""
            select ag from Agendamento ag
            where (:medicoId is null or ag.agenda.medico.id = :medicoId)
              and (:pacienteId is null or ag.paciente.id = :pacienteId)
              and (:data is null or ag.agenda.data = :data)
              and (:status is null or ag.status = :status)
            order by ag.agenda.data asc, ag.agenda.horario asc
            """)
    List<Agendamento> filtrar(@Param("medicoId") Long medicoId,
                              @Param("pacienteId") Long pacienteId,
                              @Param("data") LocalDate data,
                              @Param("status") StatusAgendamento status);
}
