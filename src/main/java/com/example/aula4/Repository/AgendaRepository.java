package com.example.aula4.Repository;

import com.example.aula4.Model.Agenda;
import com.example.aula4.Model.StatusAgenda;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public interface AgendaRepository extends JpaRepository<Agenda, Long> {

    boolean existsByMedicoIdAndDataAndHorario(Long medicoId, LocalDate data, LocalTime horario);

    long countByMedicoIdAndStatus(Long medicoId, StatusAgenda status);

    List<Agenda> findByStatusOrderByDataAscHorarioAsc(StatusAgenda status);

    List<Agenda> findAllByOrderByDataAscHorarioAsc();

    List<Agenda> findByMedicoIdOrderByDataAscHorarioAsc(Long medicoId);

    @Query("""
            select a from Agenda a
            where (:medicoId is null or a.medico.id = :medicoId)
              and (:data is null or a.data = :data)
              and (:status is null or a.status = :status)
            order by a.data asc, a.horario asc
            """)
    List<Agenda> filtrar(@Param("medicoId") Long medicoId,
                         @Param("data") LocalDate data,
                         @Param("status") StatusAgenda status);
}
