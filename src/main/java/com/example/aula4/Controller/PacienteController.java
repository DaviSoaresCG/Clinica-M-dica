package com.example.aula4.Controller;

import com.example.aula4.Model.Consulta;
import com.example.aula4.Model.Medico;
import com.example.aula4.Model.Paciente;
import com.example.aula4.Model.Pessoa;
import com.example.aula4.Model.Usuario;
import com.example.aula4.Repository.PacienteRepository;
import com.example.aula4.Security.SegurancaService;
import com.example.aula4.Service.AgendamentoService;
import com.example.aula4.Service.UsuarioService;
import jakarta.validation.Valid;
import org.springframework.security.access.AccessDeniedException;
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

import java.util.Collections;
import java.util.List;

@Transactional
@Controller
@RequestMapping("pacientes")
public class PacienteController {

    private final PacienteRepository repository;
    private final AgendamentoService agendamentoService;
    private final UsuarioService usuarioService;
    private final SegurancaService segurancaService;

    public PacienteController(PacienteRepository repository,
                              AgendamentoService agendamentoService,
                              UsuarioService usuarioService,
                              SegurancaService segurancaService) {
        this.repository = repository;
        this.agendamentoService = agendamentoService;
        this.usuarioService = usuarioService;
        this.segurancaService = segurancaService;
    }

    @GetMapping("/list")
    public ModelAndView list(@RequestParam(name = "busca", required = false) String busca) {
        ModelAndView mv = new ModelAndView("paciente/list");
        mv.addObject("pacientes", repository.buscar(busca));
        mv.addObject("busca", busca);
        return mv;
    }

    @GetMapping("/form")
    public ModelAndView form(@ModelAttribute("paciente") Paciente paciente) {
        if (paciente.getUsuario() == null) {
            paciente.setUsuario(new Usuario());
        }
        ModelAndView mv = new ModelAndView("paciente/form");
        mv.addObject("paciente", paciente);
        return mv;
    }

    @PostMapping("/save")
    public ModelAndView save(@Valid @ModelAttribute("paciente") Paciente paciente,
                             BindingResult result,
                             RedirectAttributes attributes) {
        usuarioService.prepararNovoUsuario(paciente, UsuarioService.PERFIL_PACIENTE, result);
        if (result.hasErrors()) {
            return new ModelAndView("paciente/form");
        }

        repository.save(paciente);
        attributes.addFlashAttribute("mensagem", "Paciente cadastrado com sucesso.");
        return new ModelAndView("redirect:/pacientes/list");
    }

    @PostMapping("/update")
    public ModelAndView update(@Valid @ModelAttribute("paciente") Paciente paciente,
                               BindingResult result,
                               RedirectAttributes attributes) {
        Paciente existente = paciente.getId() != null ? repository.paciente(paciente.getId()) : null;
        usuarioService.prepararAtualizacaoUsuario(paciente, existente, UsuarioService.PERFIL_PACIENTE, result);
        if (result.hasErrors()) {
            return new ModelAndView("paciente/form");
        }

        repository.update(paciente);
        attributes.addFlashAttribute("mensagem", "Paciente atualizado com sucesso.");
        return new ModelAndView("redirect:/pacientes/list");
    }

    @GetMapping("/edit/{id}")
    public ModelAndView edit(@PathVariable("id") Long id) {
        ModelAndView mv = new ModelAndView("paciente/form");
        mv.addObject("paciente", repository.paciente(id));
        return mv;
    }

    @GetMapping("/remove/{id}")
    public ModelAndView remove(@PathVariable("id") Long id, RedirectAttributes attributes) {
        repository.remove(id);
        attributes.addFlashAttribute("mensagem", "Paciente removido com sucesso.");
        return new ModelAndView("redirect:/pacientes/list");
    }

    @GetMapping("/meu-historico")
    public String meuHistorico(Authentication authentication) {
        return segurancaService.obterPacienteLogado(authentication)
                .map(paciente -> "redirect:/pacientes/historico/" + paciente.getId())
                .orElse("redirect:/consultas/list");
    }

    @GetMapping("/historico/{id}")
    public ModelAndView historico(@PathVariable("id") Long id, Authentication authentication) {
        Paciente paciente = repository.paciente(id);
        List<Consulta> consultas = paciente != null && paciente.getConsultas() != null
                ? paciente.getConsultas()
                : Collections.emptyList();

        if (!segurancaService.ehAdminOuSecretaria(authentication)) {
            Pessoa pessoaLogada = segurancaService.obterPessoaLogada(authentication).orElse(null);
            if (pessoaLogada instanceof Medico medicoLogado) {
                List<Consulta> consultasDoMedico = consultas.stream()
                        .filter(c -> c.getMedico() != null && medicoLogado.getId().equals(c.getMedico().getId()))
                        .toList();
                boolean possuiVinculo = !consultasDoMedico.isEmpty()
                        || agendamentoService.medicoPossuiAgendamentoAtivoComPaciente(medicoLogado.getId(), id);
                if (!possuiVinculo) {
                    throw new AccessDeniedException(
                            "Você só pode acessar o histórico de pacientes com consultas ou agendamentos ativos com você.");
                }
                consultas = consultasDoMedico;
            } else if (pessoaLogada instanceof Paciente pacienteLogado && pacienteLogado.getId().equals(id)) {
                // Paciente autenticado acessando seu próprio histórico
            } else {
                throw new AccessDeniedException("Você só pode acessar o seu próprio histórico de consultas.");
            }
        }

        ModelAndView mv = new ModelAndView("paciente/historico");
        mv.addObject("paciente", paciente);
        mv.addObject("consultas", consultas);
        return mv;
    }
}
