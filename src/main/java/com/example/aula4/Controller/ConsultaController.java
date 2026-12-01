package com.example.aula4.Controller;

import com.example.aula4.Model.Consulta;
import com.example.aula4.Model.Medico;
import com.example.aula4.Model.Paciente;
import com.example.aula4.Model.Usuario;
import com.example.aula4.Repository.ConsultaRepository;
import com.example.aula4.Repository.MedicoRepository;
import com.example.aula4.Repository.PacienteRepository;
import com.example.aula4.Repository.UsuarioRepository;
import com.example.aula4.Service.AgendamentoService;
import com.example.aula4.Service.ValorConsultaMedicoService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Collections;
import java.util.List;

@Controller
@RequestMapping("consultas")
public class ConsultaController {

    private final ConsultaRepository repository;
    private final MedicoRepository medicoRepository;
    private final PacienteRepository pacienteRepository;
    private final UsuarioRepository usuarioRepository;
    private final AgendamentoService agendamentoService;
    private final ValorConsultaMedicoService valorConsultaMedicoService;

    public ConsultaController(ConsultaRepository repository,
                              MedicoRepository medicoRepository,
                              PacienteRepository pacienteRepository,
                              UsuarioRepository usuarioRepository,
                              AgendamentoService agendamentoService,
                              ValorConsultaMedicoService valorConsultaMedicoService) {
        this.repository = repository;
        this.medicoRepository = medicoRepository;
        this.pacienteRepository = pacienteRepository;
        this.usuarioRepository = usuarioRepository;
        this.agendamentoService = agendamentoService;
        this.valorConsultaMedicoService = valorConsultaMedicoService;
    }

    @GetMapping("/list")
    public ModelAndView list(@RequestParam(name = "medicoId", required = false) Long medicoId,
                             @RequestParam(name = "pacienteId", required = false) Long pacienteId,
                             @RequestParam(name = "dataInicio", required = false)
                             @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataInicio,
                             @RequestParam(name = "dataFim", required = false)
                             @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataFim,
                             Authentication authentication) {
        ModelAndView mv = new ModelAndView("consulta/list");
        LocalDateTime inicio = dataInicio != null ? dataInicio.atStartOfDay() : null;
        LocalDateTime fim = dataFim != null ? dataFim.atTime(LocalTime.MAX) : null;

        boolean ehGestao = ehAdminOuSecretaria(authentication);
        boolean podeFiltrarMedico = true;
        List<Consulta> consultas;

        if (ehGestao) {
            consultas = repository.filtrar(medicoId, pacienteId, inicio, fim);
            mv.addObject("pacientes", pacienteRepository.pacienteList());
        } else {
            Usuario usuario = buscarUsuarioLogado(authentication);
            if (usuario != null && usuario.getPessoa() instanceof Paciente paciente) {
                consultas = repository.filtrar(medicoId, paciente.getId(), inicio, fim);
            } else if (usuario != null && usuario.getPessoa() instanceof Medico medico) {
                podeFiltrarMedico = false;
                consultas = repository.filtrar(medico.getId(), null, inicio, fim);
            } else {
                consultas = Collections.emptyList();
            }
        }

        mv.addObject("consultas", consultas);
        mv.addObject("medicos", medicoRepository.medicoList());
        mv.addObject("medicoFiltroId", medicoId);
        mv.addObject("pacienteFiltroId", pacienteId);
        mv.addObject("dataInicioFiltro", dataInicio);
        mv.addObject("dataFimFiltro", dataFim);
        mv.addObject("podeFiltrarPaciente", ehGestao);
        mv.addObject("podeFiltrarMedico", podeFiltrarMedico);
        return mv;
    }

    @GetMapping("/form")
    public ModelAndView form(@ModelAttribute("consulta") Consulta consulta) {
        ModelAndView mv = new ModelAndView("consulta/form");
        mv.addObject("consulta", consulta);
        mv.addObject("agendamentosPendentes", agendamentoService.listarAguardandoConfirmacaoHoje());
        mv.addObject("valoresVigentes", valorConsultaMedicoService.mapearValoresVigentesPorMedico());
        mv.addObject("valorPadrao", ValorConsultaMedicoService.VALOR_PADRAO_FALLBACK);
        return mv;
    }

    @PostMapping("/save")
    public ModelAndView save(@RequestParam(name = "agendamentoId", required = false) Long agendamentoId,
                             @RequestParam(name = "value", required = false) BigDecimal value,
                             @RequestParam(name = "observation", required = false) String observation,
                             RedirectAttributes attributes) {
        if (agendamentoId == null) {
            return erroCadastroConsulta("Selecione um agendamento pendente para confirmar presença e registrar a consulta.",
                    agendamentoId, value, observation);
        }
        if (value != null && value.compareTo(BigDecimal.ZERO) <= 0) {
            return erroCadastroConsulta("Informe um valor válido maior que zero para a consulta.",
                    agendamentoId, value, observation);
        }

        try {
            agendamentoService.confirmarPresenca(agendamentoId, value, observation);
            attributes.addFlashAttribute("mensagem", "Presença confirmada e consulta registrada com sucesso.");
            return new ModelAndView("redirect:/consultas/list");
        } catch (IllegalArgumentException | IllegalStateException ex) {
            return erroCadastroConsulta(ex.getMessage(), agendamentoId, value, observation);
        }
    }

    @Transactional
    @PostMapping("/update")
    public ModelAndView update(@Valid @ModelAttribute("consulta") Consulta consulta,
                               BindingResult result,
                               RedirectAttributes attributes) {
        if (result.hasErrors()) {
            ModelAndView mv = new ModelAndView("consulta/form");
            mv.addObject("medicos", medicoRepository.medicoList());
            mv.addObject("pacientes", pacienteRepository.pacienteList());
            return mv;
        }

        if (consulta.getId() != null) {
            Consulta existente = repository.consulta(consulta.getId());
            if (existente != null) {
                consulta.setAgendamento(existente.getAgendamento());
            }
        }

        repository.update(consulta);
        attributes.addFlashAttribute("mensagem", "Consulta atualizada com sucesso.");
        return new ModelAndView("redirect:/consultas/list");
    }

    @GetMapping("/edit/{id}")
    public ModelAndView edit(@PathVariable("id") Long id) {
        ModelAndView mv = new ModelAndView("consulta/form");
        mv.addObject("consulta", repository.consulta(id));
        mv.addObject("medicos", medicoRepository.medicoList());
        mv.addObject("pacientes", pacienteRepository.pacienteList());
        return mv;
    }

    @Transactional
    @GetMapping("/remove/{id}")
    public ModelAndView remove(@PathVariable("id") Long id, RedirectAttributes attributes) {
        repository.remove(id);
        attributes.addFlashAttribute("mensagem", "Consulta removida com sucesso.");
        return new ModelAndView("redirect:/consultas/list");
    }

    private ModelAndView erroCadastroConsulta(String mensagemErro,
                                              Long agendamentoId,
                                              BigDecimal value,
                                              String observation) {
        ModelAndView mv = new ModelAndView("consulta/form");
        mv.addObject("consulta", new Consulta());
        mv.addObject("erro", mensagemErro);
        mv.addObject("agendamentosPendentes", agendamentoService.listarAguardandoConfirmacaoHoje());
        mv.addObject("valoresVigentes", valorConsultaMedicoService.mapearValoresVigentesPorMedico());
        mv.addObject("agendamentoSelecionadoId", agendamentoId);
        mv.addObject("valorPadrao", value != null ? value : ValorConsultaMedicoService.VALOR_PADRAO_FALLBACK);
        mv.addObject("observacaoInformada", observation);
        return mv;
    }

    private boolean ehAdminOuSecretaria(Authentication authentication) {
        if (authentication == null) {
            return false;
        }
        return authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN") || a.getAuthority().equals("ROLE_SECRETARIA"));
    }

    private Usuario buscarUsuarioLogado(Authentication authentication) {
        if (authentication == null) {
            return null;
        }
        return usuarioRepository.findByLogin(authentication.getName()).orElse(null);
    }
}
