package com.example.aula4.Controller;

import com.example.aula4.Model.Medico;
import com.example.aula4.Model.Paciente;
import com.example.aula4.Model.PerfilUsuarioForm;
import com.example.aula4.Model.PessoaFisica;
import com.example.aula4.Model.Usuario;
import com.example.aula4.Repository.UsuarioRepository;
import com.example.aula4.Service.UsuarioDetailsService;
import com.example.aula4.Service.UsuarioService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/usuario")
public class UsuarioController {

    private final UsuarioRepository repository;
    private final UsuarioService usuarioService;
    private final UsuarioDetailsService usuarioDetailsService;
    private final SecurityContextRepository securityContextRepository = new HttpSessionSecurityContextRepository();

    public UsuarioController(UsuarioRepository repository,
                             UsuarioService usuarioService,
                             UsuarioDetailsService usuarioDetailsService) {
        this.repository = repository;
        this.usuarioService = usuarioService;
        this.usuarioDetailsService = usuarioDetailsService;
    }

    @GetMapping("/dados")
    @Transactional(readOnly = true)
    public String dados(Authentication authentication, Model model) {
        Usuario usuario = carregarUsuarioLogado(authentication);
        preencherAtributosPerfil(usuario, PerfilUsuarioForm.aPartirDe(usuario), model);
        return "usuario/dados";
    }

    @PostMapping("/dados")
    @Transactional
    public String atualizarDados(@ModelAttribute("perfilForm") PerfilUsuarioForm perfilForm,
                                 BindingResult result,
                                 Authentication authentication,
                                 HttpServletRequest request,
                                 HttpServletResponse response,
                                 Model model,
                                 RedirectAttributes attributes) {
        Usuario usuario = carregarUsuarioLogado(authentication);
        if (!(usuario.getPessoa() instanceof PessoaFisica)) {
            throw new AccessDeniedException("Este usuário não possui perfil pessoal editável nesta tela.");
        }

        boolean loginAlterado = usuarioService.atualizarProprioPerfil(usuario, perfilForm, result);
        if (result.hasErrors()) {
            preencherAtributosPerfil(usuario, perfilForm, model);
            return "usuario/dados";
        }

        if (loginAlterado) {
            atualizarSessaoAutenticada(usuario.getLogin(), authentication, request, response);
        }

        attributes.addFlashAttribute("mensagem", "Perfil atualizado com sucesso.");
        return "redirect:/usuario/dados";
    }

    private Usuario carregarUsuarioLogado(Authentication authentication) {
        Usuario usuario = repository.findByLogin(authentication.getName()).orElseThrow();
        usuario.getPerfis().size();
        return usuario;
    }

    private void preencherAtributosPerfil(Usuario usuario, PerfilUsuarioForm form, Model model) {
        model.addAttribute("usuario", usuario);
        model.addAttribute("perfilForm", form);
        model.addAttribute("podeEditarPerfil", usuario.getPessoa() instanceof PessoaFisica);
        model.addAttribute("ehPaciente", usuario.getPessoa() instanceof Paciente);
        model.addAttribute("ehMedico", usuario.getPessoa() instanceof Medico);
    }

    private void atualizarSessaoAutenticada(String novoLogin,
                                            Authentication autenticacaoAtual,
                                            HttpServletRequest request,
                                            HttpServletResponse response) {
        UserDetails novosDetalhes = usuarioDetailsService.loadUserByUsername(novoLogin);
        UsernamePasswordAuthenticationToken novaAutenticacao = new UsernamePasswordAuthenticationToken(
                novosDetalhes,
                autenticacaoAtual.getCredentials(),
                novosDetalhes.getAuthorities()
        );
        novaAutenticacao.setDetails(autenticacaoAtual.getDetails());

        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(novaAutenticacao);
        SecurityContextHolder.setContext(context);
        securityContextRepository.saveContext(context, request, response);
    }
}
