package com.example.aula4.Security;

import com.example.aula4.Model.Medico;
import com.example.aula4.Model.Paciente;
import com.example.aula4.Model.Pessoa;
import com.example.aula4.Model.Usuario;
import com.example.aula4.Repository.UsuarioRepository;
import com.example.aula4.Service.UsuarioDetailsService;
import com.example.aula4.Service.UsuarioService;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class SegurancaService {

    private static final String ROLE_ADMIN = "ROLE_" + UsuarioService.PERFIL_ADMIN;
    private static final String ROLE_SECRETARIA = "ROLE_" + UsuarioService.PERFIL_SECRETARIA;
    private static final String ROLE_MEDICO = "ROLE_" + UsuarioService.PERFIL_MEDICO;
    private static final String COOKIE_REMEMBER_ME = "remember-me";

    private final UsuarioRepository usuarioRepository;
    private final UsuarioDetailsService usuarioDetailsService;
    private final SecurityContextRepository securityContextRepository = new HttpSessionSecurityContextRepository();

    public SegurancaService(UsuarioRepository usuarioRepository,
                            UsuarioDetailsService usuarioDetailsService) {
        this.usuarioRepository = usuarioRepository;
        this.usuarioDetailsService = usuarioDetailsService;
    }

    public boolean ehAdminOuSecretaria(Authentication authentication) {
        if (authentication == null) {
            return false;
        }
        return authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals(ROLE_ADMIN) || a.getAuthority().equals(ROLE_SECRETARIA));
    }

    public boolean ehMedicoComEscopoRestrito(Authentication authentication) {
        if (authentication == null || ehAdminOuSecretaria(authentication)) {
            return false;
        }
        return authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals(ROLE_MEDICO));
    }

    public Optional<Usuario> obterUsuarioLogado(Authentication authentication) {
        if (authentication == null) {
            return Optional.empty();
        }
        return usuarioRepository.findByLogin(authentication.getName());
    }

    public Optional<Pessoa> obterPessoaLogada(Authentication authentication) {
        return obterUsuarioLogado(authentication).map(Usuario::getPessoa);
    }

    public Optional<Medico> obterMedicoLogado(Authentication authentication) {
        return obterPessoaLogada(authentication, Medico.class);
    }

    public Optional<Paciente> obterPacienteLogado(Authentication authentication) {
        return obterPessoaLogada(authentication, Paciente.class);
    }

    public void atualizarSessaoAutenticada(String novoLogin,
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

    public void invalidarCookieRememberMe(HttpServletRequest request, HttpServletResponse response) {
        Cookie cookie = new Cookie(COOKIE_REMEMBER_ME, "");
        cookie.setMaxAge(0);
        String contextPath = request.getContextPath();
        cookie.setPath(contextPath != null && !contextPath.isEmpty() ? contextPath : "/");
        cookie.setHttpOnly(true);
        cookie.setSecure(request.isSecure());
        response.addCookie(cookie);
    }

    private <T extends Pessoa> Optional<T> obterPessoaLogada(Authentication authentication, Class<T> tipo) {
        return obterPessoaLogada(authentication)
                .filter(tipo::isInstance)
                .map(tipo::cast);
    }
}
