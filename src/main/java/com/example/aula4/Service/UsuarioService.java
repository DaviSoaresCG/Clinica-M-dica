package com.example.aula4.Service;

import com.example.aula4.Model.Medico;
import com.example.aula4.Model.Paciente;
import com.example.aula4.Model.Perfil;
import com.example.aula4.Model.PerfilUsuarioForm;
import com.example.aula4.Model.Pessoa;
import com.example.aula4.Model.PessoaFisica;
import com.example.aula4.Model.Usuario;
import com.example.aula4.Repository.PerfilRepository;
import com.example.aula4.Repository.UsuarioRepository;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.BindingResult;

import java.util.Optional;
import java.util.Set;

@Service
public class UsuarioService {

    public static final String PERFIL_ADMIN = "ADMIN";
    public static final String PERFIL_SECRETARIA = "SECRETARIA";
    public static final String PERFIL_MEDICO = "MEDICO";
    public static final String PERFIL_PACIENTE = "PACIENTE";

    private final UsuarioRepository usuarioRepository;
    private final PerfilRepository perfilRepository;
    private final PasswordEncoder passwordEncoder;
    private final Validator validator;

    public UsuarioService(UsuarioRepository usuarioRepository,
                          PerfilRepository perfilRepository,
                          PasswordEncoder passwordEncoder,
                          Validator validator) {
        this.usuarioRepository = usuarioRepository;
        this.perfilRepository = perfilRepository;
        this.passwordEncoder = passwordEncoder;
        this.validator = validator;
    }

    public void prepararNovoUsuario(Pessoa pessoa, String nomePerfilInicial, BindingResult result) {
        Usuario usuario = pessoa.getUsuario();
        if (usuario == null) {
            usuario = new Usuario();
            pessoa.setUsuario(usuario);
        }

        String login = usuario.getLogin() != null ? usuario.getLogin().trim() : "";
        String senha = usuario.getPassword() != null ? usuario.getPassword() : "";

        validarLogin(login, null, "usuario.login", result);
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
            validarLogin(loginInformado, usuarioExistente.getId(), "usuario.login", result);
            validarSenhaOpcional(senhaInformada, "usuario.password", result);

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

        validarLogin(loginInformado, null, "usuario.login", result);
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

    @Transactional
    public ResultadoAtualizacaoPerfil atualizarProprioPerfil(Usuario usuario,
                                                             PerfilUsuarioForm form,
                                                             BindingResult result) {
        form.normalizar();

        validarLogin(form.getLogin(), usuario.getId(), "login", result);
        validarSenhaOpcional(form.getNovaSenha(), "novaSenha", result);

        Pessoa pessoa = usuario.getPessoa();
        if (pessoa != null) {
            validarCampoEntidade(Pessoa.class, "email", form.getEmail(), "email", result);
            validarCampoEntidade(Pessoa.class, "telefone", form.getTelefone(), "telefone", result);
        }
        if (pessoa instanceof PessoaFisica) {
            validarCampoEntidade(PessoaFisica.class, "nome", form.getNome(), "nome", result);
            validarCampoEntidade(PessoaFisica.class, "cpf", form.getCpf(), "cpf", result);
        }
        if (pessoa instanceof Paciente) {
            validarCampoEntidade(Paciente.class, "convenio", form.getConvenio(), "convenio", result);
        }
        if (pessoa instanceof Medico) {
            validarCampoEntidade(Medico.class, "crm", form.getCrm(), "crm", result);
        }

        if (result.hasErrors()) {
            form.setNovaSenha("");
            return new ResultadoAtualizacaoPerfil(false, false, false);
        }

        boolean loginAlterado = !form.getLogin().equals(usuario.getLogin());
        boolean senhaAlterada = !form.getNovaSenha().isBlank();
        usuario.setLogin(form.getLogin());
        if (senhaAlterada) {
            usuario.setPassword(passwordEncoder.encode(form.getNovaSenha()));
        }

        if (pessoa != null) {
            pessoa.setEmail(form.getEmail());
            pessoa.setTelefone(form.getTelefone());
        }
        if (pessoa instanceof PessoaFisica pf) {
            pf.setNome(form.getNome());
            pf.setCpf(form.getCpf());
        }
        if (pessoa instanceof Paciente paciente) {
            paciente.setConvenio(form.getConvenio());
        }
        if (pessoa instanceof Medico medico) {
            medico.setCrm(form.getCrm());
        }

        usuarioRepository.saveAndFlush(usuario);
        return new ResultadoAtualizacaoPerfil(true, loginAlterado, senhaAlterada);
    }

    public record ResultadoAtualizacaoPerfil(boolean sucesso, boolean loginAlterado, boolean senhaAlterada) {
    }

    private <T> void validarCampoEntidade(Class<T> beanType,
                                          String propertyName,
                                          Object value,
                                          String formField,
                                          BindingResult result) {
        Set<ConstraintViolation<T>> violations = validator.validateValue(beanType, propertyName, value);
        for (ConstraintViolation<T> violation : violations) {
            result.rejectValue(formField, "Invalid", violation.getMessage());
        }
    }

    private void validarLogin(String login, Long usuarioAtualId, String fieldName, BindingResult result) {
        if (login.isBlank()) {
            result.rejectValue(fieldName, "NotBlank", "Informe o login de acesso.");
            return;
        }
        if (login.length() > 50) {
            result.rejectValue(fieldName, "Size", "O login deve ter no máximo 50 caracteres.");
            return;
        }
        Optional<Usuario> existente = usuarioRepository.findByLogin(login);
        if (existente.isPresent() && (usuarioAtualId == null || !existente.get().getId().equals(usuarioAtualId))) {
            result.rejectValue(fieldName, "Duplicate", "Este login já está em uso.");
        }
    }

    private void validarSenhaOpcional(String senha, String fieldName, BindingResult result) {
        if (!senha.isBlank() && senha.length() < 3) {
            result.rejectValue(fieldName, "Size", "A senha deve ter no mínimo 3 caracteres.");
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
