package com.example.aula4.Service;

import com.example.aula4.Model.Perfil;
import com.example.aula4.Model.Pessoa;
import com.example.aula4.Model.Usuario;
import com.example.aula4.Repository.PerfilRepository;
import com.example.aula4.Repository.UsuarioRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.validation.BindingResult;

import java.util.Optional;

@Service
public class UsuarioService {

    public static final String PERFIL_ADMIN = "ADMIN";
    public static final String PERFIL_SECRETARIA = "SECRETARIA";
    public static final String PERFIL_MEDICO = "MEDICO";
    public static final String PERFIL_PACIENTE = "PACIENTE";

    private final UsuarioRepository usuarioRepository;
    private final PerfilRepository perfilRepository;
    private final PasswordEncoder passwordEncoder;

    public UsuarioService(UsuarioRepository usuarioRepository,
                          PerfilRepository perfilRepository,
                          PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.perfilRepository = perfilRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public void prepararNovoUsuario(Pessoa pessoa, String nomePerfilInicial, BindingResult result) {
        Usuario usuario = pessoa.getUsuario();
        if (usuario == null) {
            usuario = new Usuario();
            pessoa.setUsuario(usuario);
        }

        String login = usuario.getLogin() != null ? usuario.getLogin().trim() : "";
        String senha = usuario.getPassword() != null ? usuario.getPassword() : "";

        validarLogin(login, null, result);
        validarSenhaObrigatoria(senha, result);

        if (result.hasErrors()) {
            usuario.setLogin(login);
            usuario.setPassword("");
            return;
        }

        usuario.setLogin(login);
        usuario.setPassword(passwordEncoder.encode(senha));
        usuario.setAtivo(true);
        usuario.adicionarPerfil(obterOuCriarPerfil(nomePerfilInicial));
        usuario.setPessoa(pessoa);
    }

    public void prepararAtualizacaoUsuario(Pessoa pessoaAtualizada,
                                           Pessoa pessoaExistente,
                                           String nomePerfilInicial,
                                           BindingResult result) {
        Usuario formUsuario = pessoaAtualizada.getUsuario();
        String loginInformado = (formUsuario != null && formUsuario.getLogin() != null)
                ? formUsuario.getLogin().trim() : "";
        String senhaInformada = (formUsuario != null && formUsuario.getPassword() != null)
                ? formUsuario.getPassword() : "";

        Usuario usuarioExistente = pessoaExistente != null ? pessoaExistente.getUsuario() : null;

        if (usuarioExistente != null) {
            validarLogin(loginInformado, usuarioExistente.getId(), result);
            if (!senhaInformada.isBlank() && senhaInformada.length() < 3) {
                result.rejectValue("usuario.password", "Size", "A senha deve ter no mínimo 3 caracteres.");
            }

            if (result.hasErrors()) {
                if (formUsuario != null) {
                    formUsuario.setLogin(loginInformado);
                    formUsuario.setPassword("");
                }
                return;
            }

            usuarioExistente.setLogin(loginInformado);
            if (!senhaInformada.isBlank()) {
                usuarioExistente.setPassword(passwordEncoder.encode(senhaInformada));
            }
            pessoaAtualizada.setUsuario(usuarioExistente);
            return;
        }

        if (loginInformado.isBlank() && senhaInformada.isBlank()) {
            pessoaAtualizada.setUsuario(null);
            return;
        }

        validarLogin(loginInformado, null, result);
        validarSenhaObrigatoria(senhaInformada, result);

        if (result.hasErrors()) {
            if (formUsuario != null) {
                formUsuario.setLogin(loginInformado);
                formUsuario.setPassword("");
            }
            return;
        }

        Usuario novoUsuario = new Usuario(loginInformado, passwordEncoder.encode(senhaInformada));
        novoUsuario.setAtivo(true);
        novoUsuario.adicionarPerfil(obterOuCriarPerfil(nomePerfilInicial));
        novoUsuario.setPessoa(pessoaAtualizada);
        pessoaAtualizada.setUsuario(novoUsuario);
    }

    private void validarLogin(String login, Long usuarioAtualId, BindingResult result) {
        if (login.isBlank()) {
            result.rejectValue("usuario.login", "NotBlank", "Informe o login de acesso.");
            return;
        }
        if (login.length() > 50) {
            result.rejectValue("usuario.login", "Size", "O login deve ter no máximo 50 caracteres.");
            return;
        }
        Optional<Usuario> existente = usuarioRepository.findByLogin(login);
        if (existente.isPresent() && (usuarioAtualId == null || !existente.get().getId().equals(usuarioAtualId))) {
            result.rejectValue("usuario.login", "Duplicate", "Este login já está em uso.");
        }
    }

    private void validarSenhaObrigatoria(String senha, BindingResult result) {
        if (senha.isBlank()) {
            result.rejectValue("usuario.password", "NotBlank", "Informe a senha de acesso.");
        } else if (senha.length() < 3) {
            result.rejectValue("usuario.password", "Size", "A senha deve ter no mínimo 3 caracteres.");
        }
    }

    private Perfil obterOuCriarPerfil(String nomePerfil) {
        return perfilRepository.findByNome(nomePerfil)
                .orElseGet(() -> perfilRepository.save(new Perfil(nomePerfil)));
    }
}
