package com.example.aula4.Controller;

import com.example.aula4.Model.Secretaria;
import com.example.aula4.Model.Usuario;
import com.example.aula4.Repository.SecretariaRepository;
import com.example.aula4.Service.UsuarioService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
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
@RequestMapping("secretarias")
public class SecretariaController {

    private final SecretariaRepository repository;
    private final UsuarioService usuarioService;

    public SecretariaController(SecretariaRepository repository, UsuarioService usuarioService) {
        this.repository = repository;
        this.usuarioService = usuarioService;
    }

    @GetMapping("/list")
    public ModelAndView list(@RequestParam(name = "busca", required = false) String busca) {
        ModelAndView mv = new ModelAndView("secretaria/list");
        mv.addObject("secretarias", repository.buscar(busca));
        mv.addObject("busca", busca);
        return mv;
    }

    @GetMapping("/form")
    public ModelAndView form(@ModelAttribute("secretaria") Secretaria secretaria) {
        if (secretaria.getUsuario() == null) {
            secretaria.setUsuario(new Usuario());
        }
        ModelAndView mv = new ModelAndView("secretaria/form");
        mv.addObject("secretaria", secretaria);
        return mv;
    }

    @PostMapping("/save")
    public ModelAndView save(@Valid @ModelAttribute("secretaria") Secretaria secretaria,
                             BindingResult result,
                             RedirectAttributes attributes) {
        usuarioService.prepararNovoUsuario(secretaria, UsuarioService.PERFIL_SECRETARIA, result);
        if (result.hasErrors()) {
            return new ModelAndView("secretaria/form");
        }

        repository.save(secretaria);
        attributes.addFlashAttribute("mensagem", "Secretária cadastrada com sucesso.");
        return new ModelAndView("redirect:/secretarias/list");
    }

    @GetMapping("/edit/{id}")
    public ModelAndView edit(@PathVariable("id") Long id) {
        Secretaria secretaria = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Secretária não encontrada."));
        if (secretaria.getUsuario() == null) {
            secretaria.setUsuario(new Usuario());
        }
        ModelAndView mv = new ModelAndView("secretaria/form");
        mv.addObject("secretaria", secretaria);
        return mv;
    }

    @PostMapping("/update")
    public ModelAndView update(@Valid @ModelAttribute("secretaria") Secretaria secretaria,
                               BindingResult result,
                               RedirectAttributes attributes) {
        Secretaria existente = secretaria.getId() != null
                ? repository.findById(secretaria.getId()).orElse(null)
                : null;
        if (existente == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Secretária não encontrada.");
        }

        usuarioService.prepararAtualizacaoUsuario(secretaria, existente, UsuarioService.PERFIL_SECRETARIA, result);
        if (result.hasErrors()) {
            return new ModelAndView("secretaria/form");
        }

        repository.save(secretaria);
        attributes.addFlashAttribute("mensagem", "Secretária atualizada com sucesso.");
        return new ModelAndView("redirect:/secretarias/list");
    }

    @GetMapping("/remove/{id}")
    public ModelAndView remove(@PathVariable("id") Long id, RedirectAttributes attributes) {
        if (repository.existsById(id)) {
            repository.deleteById(id);
            attributes.addFlashAttribute("mensagem", "Secretária removida com sucesso.");
        }
        return new ModelAndView("redirect:/secretarias/list");
    }
}
