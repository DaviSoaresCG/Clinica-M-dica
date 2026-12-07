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
    public boolean atualizarProprioPerfil(Usuario usuario, PerfilUsuarioForm form, BindingResult result) {
        String loginInformado = form.getLogin() != null ? form.getLogin().trim() : "";
        String novaSenha = form.getNovaSenha() != null ? form.getNovaSenha() : "";
        String nome = form.getNome() != null ? form.getNome().trim() : "";
        String cpf = form.getCpf() != null ? form.getCpf().trim() : "";
        String email = form.getEmail() != null ? form.getEmail().trim() : "";
        String telefone = form.getTelefone() != null ? form.getTelefone().trim() : "";
        String convenio = form.getConvenio() != null ? form.getConvenio().trim() : "";
        String crm = form.getCrm() != null ? form.getCrm().trim() : "";

        validarLogin(loginInformado, usuario.getId(), "login", result);
        validarSenhaOpcional(novaSenha, "novaSenha", result);

        Pessoa pessoa = usuario.getPessoa();
        if (pessoa != null) {
            validarCampoEntidade(Pessoa.class, "email", email, "email", result);
            validarCampoEntidade(Pessoa.class, "telefone", telefone, "telefone", result);
        }
        if (pessoa instanceof PessoaFisica) {
            validarCampoEntidade(PessoaFisica.class, "nome", nome, "nome", result);
            validarCampoEntidade(PessoaFisica.class, "cpf", cpf, "cpf", result);
        }
        if (pessoa instanceof Paciente) {
            validarCampoEntidade(Paciente.class, "convenio", convenio, "convenio", result);
        }
        if (pessoa instanceof Medico) {
            validarCampoEntidade(Medico.class, "crm", crm, "crm", result);
        }

        if (result.hasErrors()) {
            form.setLogin(loginInformado);
            form.setNovaSenha("");
            return false;
        }

        boolean loginAlterado = !loginInformado.equals(usuario.getLogin());
        usuario.setLogin(loginInformado);
        if (!novaSenha.isBlank()) {
            usuario.setPassword(passwordEncoder.encode(novaSenha));
        }

        if (pessoa != null) {
            pessoa.setEmail(email);
            pessoa.setTelefone(telefone);
        }
        if (pessoa instanceof PessoaFisica pf) {
            pf.setNome(nome);
            pf.setCpf(cpf);
        }
        if (pessoa instanceof Paciente paciente) {
            paciente.setConvenio(convenio);
        }
        if (pessoa instanceof Medico medico) {
            medico.setCrm(crm);
        }

        usuarioRepository.saveAndFlush(usuario);
        return loginAlterado;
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
