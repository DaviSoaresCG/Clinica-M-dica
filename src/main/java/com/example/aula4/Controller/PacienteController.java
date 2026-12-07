package com.example.aula4.Controller;

import com.example.aula4.Model.Medico;
import com.example.aula4.Model.Paciente;
import com.example.aula4.Model.Pessoa;
import com.example.aula4.Model.Usuario;
import com.example.aula4.Repository.PacienteRepository;
import com.example.aula4.Security.SegurancaService;
import com.example.aula4.Service.AgendamentoService;
import com.example.aula4.Service.FichaService;
import com.example.aula4.Service.UsuarioService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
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
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Transactional
@Controller
@RequestMapping("pacientes")
public class PacienteController {

    private static final String MSG_ACESSO_NEGADO_MEDICO_FICHA =
            "Você só pode acessar a ficha de pacientes com consultas ou agendamentos ativos com você.";

    private final PacienteRepository repository;
    private final AgendamentoService agendamentoService;
    private final FichaService fichaService;
    private final UsuarioService usuarioService;
    private final SegurancaService segurancaService;

    public PacienteController(PacienteRepository repository,
                              AgendamentoService agendamentoService,
                              FichaService fichaService,
                              UsuarioService usuarioService,
                              SegurancaService segurancaService) {
        this.repository = repository;
        this.agendamentoService = agendamentoService;
        this.fichaService = fichaService;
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
        if (existente == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Paciente não encontrado.");
        }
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
        FichaService.FichaPaciente ficha;

        if (segurancaService.ehAdminOuSecretaria(authentication)) {
            ficha = fichaService.montarFichaPaciente(carregarPacienteOu404(id), null);
        } else {
            Pessoa pessoaLogada = segurancaService.obterPessoaLogada(authentication).orElse(null);
            if (pessoaLogada instanceof Medico medicoLogado) {
                Paciente paciente = repository.paciente(id);
                if (paciente == null) {
                    throw new AccessDeniedException(MSG_ACESSO_NEGADO_MEDICO_FICHA);
                }
                FichaService.FichaPaciente fichaMedico = fichaService.montarFichaPaciente(paciente, medicoLogado.getId());
                boolean possuiVinculo = fichaMedico.totalConsultas() > 0
                        || agendamentoService.medicoPossuiAgendamentoAtivoComPaciente(medicoLogado.getId(), id);
                if (!possuiVinculo) {
                    throw new AccessDeniedException(MSG_ACESSO_NEGADO_MEDICO_FICHA);
                }
                ficha = fichaMedico;
            } else if (pessoaLogada instanceof Paciente pacienteLogado && pacienteLogado.getId().equals(id)) {
                ficha = fichaService.montarFichaPaciente(carregarPacienteOu404(id), null);
            } else {
                throw new AccessDeniedException("Você só pode acessar a sua própria ficha.");
            }
        }

        ModelAndView mv = new ModelAndView("paciente/historico");
        mv.addObject("ficha", ficha);
        mv.addObject("paciente", ficha.paciente());
        return mv;
    }

    private Paciente carregarPacienteOu404(Long id) {
        Paciente paciente = repository.paciente(id);
        if (paciente == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Paciente não encontrado.");
        }
        return paciente;
    }
}
