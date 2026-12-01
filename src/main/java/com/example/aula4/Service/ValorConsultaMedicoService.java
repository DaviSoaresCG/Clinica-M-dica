package com.example.aula4.Service;

import com.example.aula4.Model.Medico;
import com.example.aula4.Model.ValorConsultaMedico;
import com.example.aula4.Repository.MedicoRepository;
import com.example.aula4.Repository.ValorConsultaMedicoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class ValorConsultaMedicoService {

    public static final BigDecimal VALOR_PADRAO_FALLBACK = new BigDecimal("250.00");

    private final ValorConsultaMedicoRepository repository;
    private final MedicoRepository medicoRepository;

    public ValorConsultaMedicoService(ValorConsultaMedicoRepository repository,
                                      MedicoRepository medicoRepository) {
        this.repository = repository;
        this.medicoRepository = medicoRepository;
    }

    @Transactional(readOnly = true)
    public BigDecimal obterValorVigente(Long medicoId) {
        if (medicoId == null) {
            return VALOR_PADRAO_FALLBACK;
        }
        return repository.findFirstByMedicoIdAndDataFimVigenciaIsNullOrderByDataInicioVigenciaDesc(medicoId)
                .map(ValorConsultaMedico::getValor)
                .orElse(VALOR_PADRAO_FALLBACK);
    }

    @Transactional(readOnly = true)
    public Optional<ValorConsultaMedico> obterRegistroVigente(Long medicoId) {
        if (medicoId == null) {
            return Optional.empty();
        }
        return repository.findFirstByMedicoIdAndDataFimVigenciaIsNullOrderByDataInicioVigenciaDesc(medicoId);
    }

    @Transactional(readOnly = true)
    public List<ValorConsultaMedico> listarVigentes() {
        return repository.findByDataFimVigenciaIsNullOrderByMedicoNomeAsc();
    }

    @Transactional(readOnly = true)
    public Map<Long, BigDecimal> mapearValoresVigentesPorMedico() {
        return repository.findByDataFimVigenciaIsNullOrderByMedicoNomeAsc().stream()
                .collect(Collectors.toMap(
                        v -> v.getMedico().getId(),
                        ValorConsultaMedico::getValor,
                        (a, b) -> a
                ));
    }

    @Transactional(readOnly = true)
    public List<ValorConsultaMedico> listarHistorico(Long medicoId) {
        if (medicoId != null) {
            return repository.findByMedicoIdOrderByDataInicioVigenciaDesc(medicoId);
        }
        return repository.findAllByOrderByMedicoNomeAscDataInicioVigenciaDesc();
    }

    @Transactional
    public ValorConsultaMedico cadastrarNovoValor(Long medicoId, BigDecimal novoValor) {
        if (medicoId == null) {
            throw new IllegalArgumentException("Selecione um médico.");
        }
        if (novoValor == null || novoValor.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Informe um valor de consulta maior que zero.");
        }

        Medico medico = medicoRepository.medico(medicoId);
        if (medico == null) {
            throw new IllegalArgumentException("Médico não encontrado.");
        }

        LocalDateTime agora = LocalDateTime.now();

        repository.findFirstByMedicoIdAndDataFimVigenciaIsNullOrderByDataInicioVigenciaDesc(medicoId)
                .ifPresent(atual -> {
                    atual.setDataFimVigencia(agora);
                    repository.save(atual);
                });

        ValorConsultaMedico novoRegistro = new ValorConsultaMedico(medico, novoValor, agora);
        return repository.save(novoRegistro);
    }
}
