package com.example.aula4;

import com.example.aula4.Model.Perfil;
import com.example.aula4.Model.Usuario;
import com.example.aula4.Repository.PerfilRepository;
import com.example.aula4.Repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.context.WebApplicationContext;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.logout;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
class Aula4ApplicationTests {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private PerfilRepository perfilRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private TransactionTemplate transactionTemplate;

    private MockMvc mockMvc;

    @BeforeEach
    void setup() {
        this.mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();
    }

    @Test
    void contextLoads() {
    }

    // --- TESTES DE SEGURANÇA, BANCO DE DADOS E PERFIS ---

    @Test
    void testLoginPagePublica() throws Exception {
        mockMvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(view().name("login"));
    }

    @Test
    void testRotaProtegidaSemAutenticacaoRedirecionaParaLogin() throws Exception {
        mockMvc.perform(get("/pacientes/list").accept(MediaType.TEXT_HTML))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
    }

    @Test
    void testHttpBasicComAdminDoBanco() throws Exception {
        mockMvc.perform(get("/pacientes/list").with(httpBasic("admin", "admin")))
                .andExpect(status().isOk())
                .andExpect(view().name("paciente/list"));
    }

    @Test
    void testLoginComUsuarioDoBancoUser() throws Exception {
        mockMvc.perform(formLogin("/login").user("user").password("123"))
                .andExpect(authenticated().withUsername("user").withRoles("USER"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/consultas/list"));
    }

    @Test
    void testLoginComUsuarioDoBancoAdmin() throws Exception {
        mockMvc.perform(formLogin("/login").user("admin").password("admin"))
                .andExpect(authenticated().withUsername("admin").withRoles("ADMIN", "USER"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/consultas/list"));
    }

    @Test
    void testLoginComSenhaInvalida() throws Exception {
        mockMvc.perform(formLogin("/login").user("user").password("errada"))
                .andExpect(unauthenticated())
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?error"));
    }

    @Test
    void testLoginComUsuarioInativoFalha() throws Exception {
        transactionTemplate.executeWithoutResult(status -> {
            if (usuarioRepository.findByLogin("inativo.teste").isEmpty()) {
                Usuario inativo = new Usuario("inativo.teste", passwordEncoder.encode("123456"));
                inativo.setAtivo(false);
                Perfil perfilUser = perfilRepository.findByNome("USER").orElseThrow();
                inativo.adicionarPerfil(perfilUser);
                usuarioRepository.save(inativo);
            }
        });

        mockMvc.perform(formLogin("/login").user("inativo.teste").password("123456"))
                .andExpect(unauthenticated())
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?error"));
    }

    @Test
    @WithMockUser(username = "user", roles = "USER")
    void testLogout() throws Exception {
        mockMvc.perform(logout("/logout"))
                .andExpect(unauthenticated())
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?logout"));
    }

    @Test
    @WithMockUser(username = "user", roles = "USER")
    void testUserNaoAcessaRotasAdmin() throws Exception {
        mockMvc.perform(get("/pacientes/list"))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/medicos/form"))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/consultas/remove/1"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "user", roles = "USER")
    void testHeaderExibeUsuarioAutenticado() throws Exception {
        mockMvc.perform(get("/consultas/list"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Olá,")))
                .andExpect(content().string(containsString("user")));
    }

    @Test
    @WithMockUser(username = "user", roles = "USER")
    void testUsuarioDadosExibeUsuarioEPessoaDoBanco() throws Exception {
        mockMvc.perform(get("/usuario/dados"))
                .andExpect(status().isOk())
                .andExpect(view().name("usuario/dados"))
                .andExpect(model().attributeExists("usuario"))
                .andExpect(content().string(containsString("user")))
                .andExpect(content().string(containsString("davi@email.com")));
    }

    // --- TESTES DE ASSOCIAÇÃO PESSOA + USUARIO + PERFIL ---

    @Test
    void testCadastroPacienteCriaUsuarioComBcryptEAutenticaNoBanco() throws Exception {
        mockMvc.perform(post("/pacientes/save")
                        .with(csrf())
                        .param("nome", "Ana Paula")
                        .param("cpf", "55566677788")
                        .param("email", "ana.paula@email.com")
                        .param("telefone", "63991234567")
                        .param("convenio", "Unimed")
                        .param("usuario.login", "ana.paula")
                        .param("usuario.password", "segredo123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/pacientes/list"))
                .andExpect(flash().attributeExists("mensagem"));

        Usuario criado = usuarioRepository.findByLogin("ana.paula").orElseThrow();
        assertNotEquals("segredo123", criado.getPassword());
        assertTrue(criado.getPassword().startsWith("$2a$"));
        assertTrue(passwordEncoder.matches("segredo123", criado.getPassword()));

        mockMvc.perform(formLogin("/login").user("ana.paula").password("segredo123"))
                .andExpect(authenticated().withUsername("ana.paula").withRoles("USER"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/consultas/list"));
    }

    @Test
    void testCadastroPacienteComLoginDuplicadoRejeita() throws Exception {
        mockMvc.perform(post("/pacientes/save")
                        .with(csrf())
                        .param("nome", "Outro Usuario")
                        .param("cpf", "12312312312")
                        .param("email", "outro@email.com")
                        .param("telefone", "63991112233")
                        .param("usuario.login", "user")
                        .param("usuario.password", "123456"))
                .andExpect(status().isOk())
                .andExpect(view().name("paciente/form"))
                .andExpect(model().hasErrors())
                .andExpect(model().attributeHasFieldErrors("paciente", "usuario.login"));
    }

    @Test
    void testCadastroMedicoCriaUsuarioComBcryptEAutenticaNoBanco() throws Exception {
        mockMvc.perform(post("/medicos/save")
                        .with(user("admin").roles("ADMIN", "USER"))
                        .with(csrf())
                        .param("nome", "Dra. Helena Souza")
                        .param("crm", "445566")
                        .param("cpf", "77788899900")
                        .param("email", "helena@medicina.com")
                        .param("telefone", "63998887766")
                        .param("usuario.login", "dra.helena")
                        .param("usuario.password", "medico123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/medicos/list"))
                .andExpect(flash().attributeExists("mensagem"));

        mockMvc.perform(formLogin("/login").user("dra.helena").password("medico123"))
                .andExpect(authenticated().withUsername("dra.helena").withRoles("USER"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/consultas/list"));
    }

    @Test
    void testEditarPacienteSemNovaSenhaPreservaHashEAtualizaQuandoInformada() throws Exception {
        // Edita paciente id=3 (Davi Soares, vinculado ao usuario 'user' com senha '123') sem trocar senha
        mockMvc.perform(post("/pacientes/update")
                        .with(user("admin").roles("ADMIN", "USER"))
                        .with(csrf())
                        .param("id", "3")
                        .param("nome", "Davi Soares Atualizado")
                        .param("cpf", "33344455566")
                        .param("email", "davi@email.com")
                        .param("telefone", "63992008888")
                        .param("convenio", "Unimed")
                        .param("usuario.login", "user")
                        .param("usuario.password", ""))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/pacientes/list"));

        // Senha antiga continua funcionando normalmente
        mockMvc.perform(formLogin("/login").user("user").password("123"))
                .andExpect(authenticated().withUsername("user").withRoles("USER"));

        // Agora altera a senha na edição de outro paciente (criado para não impactar outros testes com 'user')
        mockMvc.perform(post("/pacientes/save")
                        .with(csrf())
                        .param("nome", "Lucas Mendes")
                        .param("cpf", "44433322211")
                        .param("email", "lucas@email.com")
                        .param("telefone", "63993334455")
                        .param("usuario.login", "lucas.mendes")
                        .param("usuario.password", "senhaAntiga"))
                .andExpect(status().is3xxRedirection());

        Long lucasPessoaId = usuarioRepository.findByLogin("lucas.mendes")
                .orElseThrow()
                .getPessoa()
                .getId();

        mockMvc.perform(post("/pacientes/update")
                        .with(user("admin").roles("ADMIN", "USER"))
                        .with(csrf())
                        .param("id", String.valueOf(lucasPessoaId))
                        .param("nome", "Lucas Mendes")
                        .param("cpf", "44433322211")
                        .param("email", "lucas@email.com")
                        .param("telefone", "63993334455")
                        .param("usuario.login", "lucas.mendes")
                        .param("usuario.password", "senhaNova123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/pacientes/list"));

        mockMvc.perform(formLogin("/login").user("lucas.mendes").password("senhaAntiga"))
                .andExpect(unauthenticated());

        mockMvc.perform(formLogin("/login").user("lucas.mendes").password("senhaNova123"))
                .andExpect(authenticated().withUsername("lucas.mendes").withRoles("USER"));
    }

    @Test
    @WithMockUser(username = "admin", roles = {"ADMIN", "USER"})
    void testTelaEdicaoPacienteNaoVazaHashESuportaPessoaSemUsuario() throws Exception {
        mockMvc.perform(get("/pacientes/edit/3"))
                .andExpect(status().isOk())
                .andExpect(view().name("paciente/form"))
                .andExpect(content().string(containsString("value=\"user\"")))
                .andExpect(content().string(org.hamcrest.Matchers.not(containsString("$2a$"))));

        mockMvc.perform(get("/pacientes/edit/4"))
                .andExpect(status().isOk())
                .andExpect(view().name("paciente/form"));
    }

    // --- TESTES DAS ROTAS EXISTENTES ---

    @Test
    @WithMockUser(username = "admin", roles = {"ADMIN", "USER"})
    void testPacientesList() throws Exception {
        mockMvc.perform(get("/pacientes/list"))
                .andExpect(status().isOk())
                .andExpect(view().name("paciente/list"));
    }

    @Test
    void testPacientesForm() throws Exception {
        mockMvc.perform(get("/pacientes/form"))
                .andExpect(status().isOk())
                .andExpect(view().name("paciente/form"));
    }

    @Test
    @WithMockUser(username = "admin", roles = {"ADMIN", "USER"})
    void testPacientesHistorico() throws Exception {
        mockMvc.perform(get("/pacientes/historico/3"))
                .andExpect(status().isOk())
                .andExpect(view().name("paciente/historico"));
    }

    @Test
    @WithMockUser(username = "user", roles = "USER")
    void testMedicosList() throws Exception {
        mockMvc.perform(get("/medicos/list"))
                .andExpect(status().isOk())
                .andExpect(view().name("medico/list"));
    }

    @Test
    @WithMockUser(username = "admin", roles = {"ADMIN", "USER"})
    void testMedicosForm() throws Exception {
        mockMvc.perform(get("/medicos/form"))
                .andExpect(status().isOk())
                .andExpect(view().name("medico/form"));
    }

    @Test
    @WithMockUser(username = "user", roles = "USER")
    void testMedicosHistorico() throws Exception {
        mockMvc.perform(get("/medicos/historico/1"))
                .andExpect(status().isOk())
                .andExpect(view().name("medico/historico"));
    }

    @Test
    @WithMockUser(username = "user", roles = "USER")
    void testConsultasList() throws Exception {
        mockMvc.perform(get("/consultas/list"))
                .andExpect(status().isOk())
                .andExpect(view().name("consulta/list"));
    }

    @Test
    @WithMockUser(username = "user", roles = "USER")
    void testConsultasForm() throws Exception {
        mockMvc.perform(get("/consultas/form"))
                .andExpect(status().isOk())
                .andExpect(view().name("consulta/form"));
    }

    // --- TESTES DE VALIDAÇÃO ---

    @Test
    void testPacienteSaveInvalido() throws Exception {
        mockMvc.perform(post("/pacientes/save")
                        .with(csrf())
                        .param("nome", "")
                        .param("cpf", "123")
                        .param("email", "email-invalido")
                        .param("telefone", "")
                        .param("usuario.login", "")
                        .param("usuario.password", ""))
                .andExpect(status().isOk())
                .andExpect(view().name("paciente/form"))
                .andExpect(model().hasErrors())
                .andExpect(model().attributeHasFieldErrors("paciente",
                        "nome", "cpf", "email", "telefone", "usuario.login", "usuario.password"));
    }

    @Test
    void testPacienteSaveValido() throws Exception {
        mockMvc.perform(post("/pacientes/save")
                        .with(csrf())
                        .param("nome", "Carlos Silva")
                        .param("cpf", "99988877766")
                        .param("email", "carlos.silva@email.com")
                        .param("telefone", "63984112233")
                        .param("convenio", "Unimed")
                        .param("usuario.login", "carlos.silva")
                        .param("usuario.password", "123456"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/pacientes/list"))
                .andExpect(flash().attributeExists("mensagem"));
    }

    @Test
    @WithMockUser(username = "admin", roles = {"ADMIN", "USER"})
    void testMedicoSaveInvalido() throws Exception {
        mockMvc.perform(post("/medicos/save")
                        .with(csrf())
                        .param("nome", "A")
                        .param("crm", "")
                        .param("cpf", "abc")
                        .param("email", "nao-eh-email")
                        .param("telefone", "123")
                        .param("usuario.login", "")
                        .param("usuario.password", ""))
                .andExpect(status().isOk())
                .andExpect(view().name("medico/form"))
                .andExpect(model().hasErrors())
                .andExpect(model().attributeHasFieldErrors("medico",
                        "nome", "crm", "cpf", "email", "telefone", "usuario.login", "usuario.password"));
    }

    @Test
    @WithMockUser(username = "admin", roles = {"ADMIN", "USER"})
    void testMedicoSaveValido() throws Exception {
        mockMvc.perform(post("/medicos/save")
                        .with(csrf())
                        .param("nome", "Dr. Roberto Santos")
                        .param("crm", "789101")
                        .param("cpf", "88877766655")
                        .param("email", "roberto@medicina.com")
                        .param("telefone", "63999887766")
                        .param("usuario.login", "dr.roberto")
                        .param("usuario.password", "123456"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/medicos/list"))
                .andExpect(flash().attributeExists("mensagem"));
    }

    @Test
    @WithMockUser(username = "user", roles = "USER")
    void testConsultaSaveInvalido() throws Exception {
        mockMvc.perform(post("/consultas/save")
                        .with(csrf())
                        .param("value", "-50.00")
                        .param("observation", "Teste"))
                .andExpect(status().isOk())
                .andExpect(view().name("consulta/form"))
                .andExpect(model().hasErrors())
                .andExpect(model().attributeHasFieldErrors("consulta", "date", "value", "medico", "paciente"));
    }

    @Test
    void testPacienteNomeMuitoLongo() throws Exception {
        String nomeLongo = "A".repeat(101);
        mockMvc.perform(post("/pacientes/save")
                        .with(csrf())
                        .param("nome", nomeLongo)
                        .param("cpf", "11122233344")
                        .param("email", "teste@email.com")
                        .param("telefone", "63999998888")
                        .param("usuario.login", "nome.longo")
                        .param("usuario.password", "123456"))
                .andExpect(status().isOk())
                .andExpect(view().name("paciente/form"))
                .andExpect(model().hasErrors())
                .andExpect(model().attributeHasFieldErrors("paciente", "nome"));
    }

    @Test
    @WithMockUser(username = "admin", roles = {"ADMIN", "USER"})
    void testConsultaRemove() throws Exception {
        mockMvc.perform(get("/consultas/remove/2"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/consultas/list"))
                .andExpect(flash().attributeExists("mensagem"));
    }
}
