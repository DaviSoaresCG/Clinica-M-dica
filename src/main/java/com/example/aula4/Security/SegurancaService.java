package com.example.aula4.Security;

import com.example.aula4.Model.Medico;
import com.example.aula4.Model.Paciente;
import com.example.aula4.Model.Pessoa;
import com.example.aula4.Model.Secretaria;
import com.example.aula4.Model.Usuario;
import com.example.aula4.Repository.UsuarioRepository;
import com.example.aula4.Service.UsuarioService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class SegurancaService {

    private static final String ROLE_ADMIN = "ROLE_" + UsuarioService.PERFIL_ADMIN;
    private static final String ROLE_SECRETARIA = "ROLE_" + UsuarioService.PERFIL_SECRETARIA;
    private static final String ROLE_MEDICO = "ROLE_" + UsuarioService.PERFIL_MEDICO;

    private final UsuarioRepository usuarioRepository;

    public SegurancaService(UsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }

    public boolean ehAdmin(Authentication authentication) {
        if (authentication == null) {
            return false;
        }
        return authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals(ROLE_ADMIN));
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

    public Optional<Secretaria> obterSecretariaLogada(Authentication authentication) {
        return obterPessoaLogada(authentication, Secretaria.class);
    }

    private <T extends Pessoa> Optional<T> obterPessoaLogada(Authentication authentication, Class<T> tipo) {
        return obterPessoaLogada(authentication)
                .filter(tipo::isInstance)
                .map(tipo::cast);
    }
}
