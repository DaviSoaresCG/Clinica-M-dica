package com.example.aula4.Repository;

import com.example.aula4.Model.ValorConsultaMedico;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ValorConsultaMedicoRepository extends JpaRepository<ValorConsultaMedico, Long> {

    Optional<ValorConsultaMedico> findFirstByMedicoIdAndDataFimVigenciaIsNullOrderByDataInicioVigenciaDesc(Long medicoId);

    List<ValorConsultaMedico> findByMedicoIdOrderByDataInicioVigenciaDesc(Long medicoId);

    List<ValorConsultaMedico> findAllByOrderByMedicoNomeAscDataInicioVigenciaDesc();

    List<ValorConsultaMedico> findByDataFimVigenciaIsNullOrderByMedicoNomeAsc();
}
