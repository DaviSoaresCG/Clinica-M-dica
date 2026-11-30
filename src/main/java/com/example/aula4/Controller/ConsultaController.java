package com.example.aula4.Controller;

import com.example.aula4.Model.Consulta;
import com.example.aula4.Repository.ConsultaRepository;
import com.example.aula4.Repository.MedicoRepository;
import com.example.aula4.Repository.PacienteRepository;
import com.example.aula4.Service.AgendamentoService;
import jakarta.validation.Valid;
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

@Transactional
@Controller
@RequestMapping("consultas")
public class ConsultaController {

    private final ConsultaRepository repository;
    private final MedicoRepository medicoRepository;
    private final PacienteRepository pacienteRepository;
    private final AgendamentoService agendamentoService;

    public ConsultaController(ConsultaRepository repository,
                              MedicoRepository medicoRepository,
                              PacienteRepository pacienteRepository,
                              AgendamentoService agendamentoService) {
        this.repository = repository;
        this.medicoRepository = medicoRepository;
        this.pacienteRepository = pacienteRepository;
        this.agendamentoService = agendamentoService;
    }

    @GetMapping("/list")
    public ModelAndView list() {
        ModelAndView mv = new ModelAndView("consulta/list");
        mv.addObject("consultas", repository.consultaList());
        return mv;
    }

    @GetMapping("/form")
    public ModelAndView form(@ModelAttribute("consulta") Consulta consulta) {
        ModelAndView mv = new ModelAndView("consulta/form");
        mv.addObject("consulta", consulta);
        mv.addObject("agendamentosPendentes", agendamentoService.listarAguardandoConfirmacao());
        mv.addObject("valorPadrao", AgendamentoService.VALOR_PADRAO_CONSULTA);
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
        if (value == null || value.compareTo(BigDecimal.ZERO) <= 0) {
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
        mv.addObject("agendamentosPendentes", agendamentoService.listarAguardandoConfirmacao());
        mv.addObject("agendamentoSelecionadoId", agendamentoId);
        mv.addObject("valorPadrao", value != null ? value : AgendamentoService.VALOR_PADRAO_CONSULTA);
        mv.addObject("observacaoInformada", observation);
        return mv;
    }
}
