package com.example.aula4.Model;

public class PerfilUsuarioForm {

    private String nome;
    private String cpf;
    private String email;
    private String telefone;
    private String convenio;
    private String crm;
    private String login;
    private String novaSenha;

    public static PerfilUsuarioForm aPartirDe(Usuario usuario) {
        PerfilUsuarioForm form = new PerfilUsuarioForm();
        if (usuario == null) {
            return form;
        }
        form.setLogin(usuario.getLogin());
        Pessoa pessoa = usuario.getPessoa();
        if (pessoa != null) {
            form.setEmail(pessoa.getEmail());
            form.setTelefone(pessoa.getTelefone());
        }
        if (pessoa instanceof PessoaFisica pf) {
            form.setNome(pf.getNome());
            form.setCpf(pf.getCpf());
        }
        if (pessoa instanceof Paciente paciente) {
            form.setConvenio(paciente.getConvenio());
        }
        if (pessoa instanceof Medico medico) {
            form.setCrm(medico.getCrm());
        }
        return form;
    }

    public void normalizar() {
        this.nome = trimOuVazio(this.nome);
        this.cpf = trimOuVazio(this.cpf);
        this.email = trimOuVazio(this.email);
        this.telefone = trimOuVazio(this.telefone);
        this.convenio = trimOuVazio(this.convenio);
        this.crm = trimOuVazio(this.crm);
        this.login = trimOuVazio(this.login);
        this.novaSenha = this.novaSenha != null ? this.novaSenha : "";
    }

    private static String trimOuVazio(String valor) {
        return valor != null ? valor.trim() : "";
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public String getCpf() {
        return cpf;
    }

    public void setCpf(String cpf) {
        this.cpf = cpf;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getTelefone() {
        return telefone;
    }

    public void setTelefone(String telefone) {
        this.telefone = telefone;
    }

    public String getConvenio() {
        return convenio;
    }

    public void setConvenio(String convenio) {
        this.convenio = convenio;
    }

    public String getCrm() {
        return crm;
    }

    public void setCrm(String crm) {
        this.crm = crm;
    }

    public String getLogin() {
        return login;
    }

    public void setLogin(String login) {
        this.login = login;
    }

    public String getNovaSenha() {
        return novaSenha;
    }

    public void setNovaSenha(String novaSenha) {
        this.novaSenha = novaSenha;
    }
}
