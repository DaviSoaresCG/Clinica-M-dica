package com.example.aula4.Repository;

import com.example.aula4.Model.Agenda;
import com.example.aula4.Model.StatusAgenda;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public interface AgendaRepository extends JpaRepository<Agenda, Long> {

    boolean existsByMedicoIdAndDataAndHorario(Long medicoId, LocalDate data, LocalTime horario);

    List<Agenda> findByStatusOrderByDataAscHorarioAsc(StatusAgenda status);

    List<Agenda> findAllByOrderByDataAscHorarioAsc();

    List<Agenda> findByMedicoIdOrderByDataAscHorarioAsc(Long medicoId);
}
