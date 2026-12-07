package com.example.aula4.Controller;

import com.example.aula4.Model.Medico;
import com.example.aula4.Model.Usuario;
import com.example.aula4.Repository.MedicoRepository;
import com.example.aula4.Security.SegurancaService;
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
@RequestMapping("medicos")
public class MedicoController {

    private final MedicoRepository repository;
    private final FichaService fichaService;
    private final UsuarioService usuarioService;
    private final SegurancaService segurancaService;

    public MedicoController(MedicoRepository repository,
                            FichaService fichaService,
                            UsuarioService usuarioService,
                            SegurancaService segurancaService) {
        this.repository = repository;
        this.fichaService = fichaService;
        this.usuarioService = usuarioService;
        this.segurancaService = segurancaService;
    }

    @GetMapping("/list")
    public ModelAndView list(@RequestParam(name = "busca", required = false) String busca) {
        ModelAndView mv = new ModelAndView("medico/list");
        mv.addObject("medicos", repository.buscar(busca));
        mv.addObject("busca", busca);
        return mv;
    }

    @GetMapping("/form")
    public ModelAndView form(@ModelAttribute("medico") Medico medico) {
        if (medico.getUsuario() == null) {
            medico.setUsuario(new Usuario());
        }
        ModelAndView mv = new ModelAndView("medico/form");
        mv.addObject("medico", medico);
        return mv;
    }

    @PostMapping("/save")
    public ModelAndView save(@Valid @ModelAttribute("medico") Medico medico,
                             BindingResult result,
                             RedirectAttributes attributes) {
        usuarioService.prepararNovoUsuario(medico, UsuarioService.PERFIL_MEDICO, result);
        if (result.hasErrors()) {
            return new ModelAndView("medico/form");
        }

        repository.save(medico);
        attributes.addFlashAttribute("mensagem", "Médico cadastrado com sucesso.");
        return new ModelAndView("redirect:/medicos/list");
    }

    @PostMapping("/update")
    public ModelAndView update(@Valid @ModelAttribute("medico") Medico medico,
                               BindingResult result,
                               RedirectAttributes attributes) {
        Medico existente = medico.getId() != null ? repository.medico(medico.getId()) : null;
        if (existente == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Médico não encontrado.");
        }
        usuarioService.prepararAtualizacaoUsuario(medico, existente, UsuarioService.PERFIL_MEDICO, result);
        if (result.hasErrors()) {
            return new ModelAndView("medico/form");
        }

        repository.update(medico);
        attributes.addFlashAttribute("mensagem", "Médico atualizado com sucesso.");
        return new ModelAndView("redirect:/medicos/list");
    }

    @GetMapping("/edit/{id}")
    public ModelAndView edit(@PathVariable("id") Long id) {
        ModelAndView mv = new ModelAndView("medico/form");
        mv.addObject("medico", repository.medico(id));
        return mv;
    }

    @GetMapping("/remove/{id}")
    public ModelAndView remove(@PathVariable("id") Long id, RedirectAttributes attributes) {
        repository.remove(id);
        attributes.addFlashAttribute("mensagem", "Médico removido com sucesso.");
        return new ModelAndView("redirect:/medicos/list");
    }

    @GetMapping("/meu-historico")
    public String meuHistorico(Authentication authentication) {
        return segurancaService.obterMedicoLogado(authentication)
                .map(medico -> "redirect:/medicos/historico/" + medico.getId())
                .orElse("redirect:/consultas/list");
    }

    @GetMapping("/historico/{id}")
    public ModelAndView historico(@PathVariable("id") Long id, Authentication authentication) {
        if (!segurancaService.ehAdminOuSecretaria(authentication)) {
            Medico medicoLogado = segurancaService.obterMedicoLogado(authentication).orElse(null);
            if (medicoLogado == null || !medicoLogado.getId().equals(id)) {
                throw new AccessDeniedException("Você só pode acessar a sua própria ficha.");
            }
        }

        Medico medico = repository.medico(id);
        if (medico == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Médico não encontrado.");
        }

        FichaService.FichaMedico ficha = fichaService.montarFichaMedico(medico);
        ModelAndView mv = new ModelAndView("medico/historico");
        mv.addObject("ficha", ficha);
        mv.addObject("medico", ficha.medico());
        return mv;
    }
}
