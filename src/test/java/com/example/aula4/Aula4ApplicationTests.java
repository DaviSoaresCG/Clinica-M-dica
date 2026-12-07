package com.example.aula4;

import com.example.aula4.Model.Agenda;
import com.example.aula4.Model.Agendamento;
import com.example.aula4.Model.Consulta;
import com.example.aula4.Model.FormaPagamento;
import com.example.aula4.Model.Medico;
import com.example.aula4.Model.Paciente;
import com.example.aula4.Model.Perfil;
import com.example.aula4.Model.Secretaria;
import com.example.aula4.Model.StatusAgenda;
import com.example.aula4.Model.StatusAgendamento;
import com.example.aula4.Model.Usuario;
import com.example.aula4.Model.ValorConsultaMedico;
import com.example.aula4.Repository.AgendaRepository;
import com.example.aula4.Repository.AgendamentoRepository;
import com.example.aula4.Repository.ConsultaRepository;
import com.example.aula4.Repository.MedicoRepository;
import com.example.aula4.Repository.PacienteRepository;
import com.example.aula4.Repository.PerfilRepository;
import com.example.aula4.Repository.SecretariaRepository;
import com.example.aula4.Repository.UsuarioRepository;
import com.example.aula4.Repository.ValorConsultaMedicoRepository;
import com.example.aula4.Service.FichaService;
import com.example.aula4.Service.ValorConsultaMedicoService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.context.WebApplicationContext;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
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
    private AgendaRepository agendaRepository;

    @Autowired
    private AgendamentoRepository agendamentoRepository;

    @Autowired
    private ConsultaRepository consultaRepository;

    @Autowired
    private ValorConsultaMedicoRepository valorConsultaMedicoRepository;

    @Autowired
    private ValorConsultaMedicoService valorConsultaMedicoService;

    @Autowired
    private PacienteRepository pacienteRepository;

    @Autowired
    private MedicoRepository medicoRepository;

    @Autowired
    private SecretariaRepository secretariaRepository;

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

    // --- TESTES DE AUTENTICAÇÃO E PERFIS NO BANCO ---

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
        mockMvc.perform(get("/pacientes/list").with(httpBasic("admin", "123")))
                .andExpect(status().isOk())
                .andExpect(view().name("paciente/list"));
    }

    @Test
    void testLoginDosQuatroPerfisDoBanco() throws Exception {
        mockMvc.perform(formLogin("/login").user("admin").password("123"))
                .andExpect(authenticated().withUsername("admin").withRoles("ADMIN"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/consultas/list"));

        mockMvc.perform(formLogin("/login").user("secretaria").password("123"))
                .andExpect(authenticated().withUsername("secretaria").withRoles("SECRETARIA"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/consultas/list"));

        mockMvc.perform(formLogin("/login").user("medico1").password("123"))
                .andExpect(authenticated().withUsername("medico1").withRoles("MEDICO"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/consultas/list"));

        mockMvc.perform(formLogin("/login").user("medico2").password("123"))
                .andExpect(authenticated().withUsername("medico2").withRoles("MEDICO"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/consultas/list"));

        mockMvc.perform(formLogin("/login").user("paciente1").password("123"))
                .andExpect(authenticated().withUsername("paciente1").withRoles("PACIENTE"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/consultas/list"));

        mockMvc.perform(formLogin("/login").user("paciente2").password("123"))
                .andExpect(authenticated().withUsername("paciente2").withRoles("PACIENTE"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/consultas/list"));
    }

    @Test
    void testLoginComSenhaInvalida() throws Exception {
        mockMvc.perform(formLogin("/login").user("paciente1").password("errada"))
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
                Perfil perfilPaciente = perfilRepository.findByNome("PACIENTE").orElseThrow();
                inativo.adicionarPerfil(perfilPaciente);
                usuarioRepository.save(inativo);
            }
        });

        mockMvc.perform(formLogin("/login").user("inativo.teste").password("123456"))
                .andExpect(unauthenticated())
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?error"));
    }

    @Test
    @WithMockUser(username = "paciente1", roles = "PACIENTE")
    void testLogout() throws Exception {
        mockMvc.perform(logout("/logout"))
                .andExpect(unauthenticated())
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?logout"));
    }

    // --- TESTES DE AUTORIZAÇÃO POR PERFIL (ADMIN, SECRETARIA, MEDICO, PACIENTE) ---

    @Test
    @WithMockUser(username = "paciente1", roles = "PACIENTE")
    void testPermissoesPaciente() throws Exception {
        // Pode listar apenas suas próprias consultas (sem acesso à lista geral de médicos)
        mockMvc.perform(get("/consultas/list"))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("Registrar Consulta"))));
        mockMvc.perform(get("/medicos/list"))
                .andExpect(status().isForbidden());

        // NÃO pode agendar, editar ou remover consultas
        mockMvc.perform(get("/consultas/form"))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/consultas/save").with(csrf()))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/consultas/edit/1"))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/consultas/remove/1"))
                .andExpect(status().isForbidden());

        // Pode ver seu próprio histórico (id=3) mas NÃO o de outro paciente (id=4)
        mockMvc.perform(get("/pacientes/historico/3"))
                .andExpect(status().isOk())
                .andExpect(view().name("paciente/historico"));
        mockMvc.perform(get("/pacientes/meu-historico"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/pacientes/historico/3"));
        mockMvc.perform(get("/pacientes/historico/4"))
                .andExpect(status().isForbidden());

        // NÃO pode acessar gestão de pacientes, médicos ou valores
        mockMvc.perform(get("/pacientes/list"))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/medicos/form"))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/medicos/historico/1"))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/valores/list"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "secretaria", roles = "SECRETARIA")
    void testPermissoesSecretaria() throws Exception {
        // Pode listar, registrar e editar consultas e gerenciar pacientes (exceto remover)
        mockMvc.perform(get("/consultas/list"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Registrar Consulta")));
        mockMvc.perform(get("/consultas/form"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/consultas/edit/1"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/pacientes/list"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/pacientes/edit/3"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/pacientes/historico/3"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/medicos/list"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/medicos/form"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/medicos/edit/1"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/medicos/historico/1"))
                .andExpect(status().isOk());

        // NÃO pode remover pacientes nem médicos (exclusivo ADMIN)
        mockMvc.perform(get("/pacientes/remove/4"))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/medicos/remove/2"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "medico1", roles = "MEDICO")
    void testPermissoesMedico() throws Exception {
        // Pode listar suas consultas, cadastrar sua agenda, ver seu próprio histórico e histórico de paciente com vínculo (id=3)
        mockMvc.perform(get("/consultas/list"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/agendas/form"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/pacientes/historico/3"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/medicos/meu-historico"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/medicos/historico/1"));
        mockMvc.perform(get("/medicos/historico/1"))
                .andExpect(status().isOk());

        // NÃO pode acessar lista geral de médicos, histórico de outro médico (id=2) nem histórico de paciente sem vínculo (id=4)
        mockMvc.perform(get("/medicos/list"))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/medicos/historico/2"))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/pacientes/historico/4"))
                .andExpect(status().isForbidden());

        // NÃO pode registrar/editar/remover consultas (operação da clínica) nem gerenciar pacientes ou cadastrar médicos
        mockMvc.perform(get("/consultas/form"))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/consultas/edit/1"))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/consultas/remove/1"))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/pacientes/list"))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/medicos/form"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "paciente1", roles = "PACIENTE")
    void testHeaderExibeUsuarioAutenticado() throws Exception {
        mockMvc.perform(get("/consultas/list"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Olá,")))
                .andExpect(content().string(containsString("paciente1")));
    }

    @Test
    @WithMockUser(username = "paciente1", roles = "PACIENTE")
    void testUsuarioDadosExibeUsuarioEPessoaDoBanco() throws Exception {
        mockMvc.perform(get("/usuario/dados"))
                .andExpect(status().isOk())
                .andExpect(view().name("usuario/dados"))
                .andExpect(model().attributeExists("usuario"))
                .andExpect(content().string(containsString("paciente1")))
                .andExpect(content().string(containsString("PACIENTE")))
                .andExpect(content().string(containsString("davi@email.com")));
    }

    // --- TESTES DE ASSOCIAÇÃO PESSOA + USUARIO + PERFIL ---

    @Test
    void testCadastroPacienteCriaUsuarioComPerfilPacienteEAutenticaNoBanco() throws Exception {
        mockMvc.perform(post("/pacientes/save")
                        .with(user("secretaria").roles("SECRETARIA"))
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
                .andExpect(authenticated().withUsername("ana.paula").withRoles("PACIENTE"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/consultas/list"));
    }

    @Test
    void testCadastroPacienteComLoginDuplicadoRejeita() throws Exception {
        mockMvc.perform(post("/pacientes/save")
                        .with(user("secretaria").roles("SECRETARIA"))
                        .with(csrf())
                        .param("nome", "Outro Usuario")
                        .param("cpf", "12312312312")
                        .param("email", "outro@email.com")
                        .param("telefone", "63991112233")
                        .param("usuario.login", "paciente1")
                        .param("usuario.password", "123456"))
                .andExpect(status().isOk())
                .andExpect(view().name("paciente/form"))
                .andExpect(model().hasErrors())
                .andExpect(model().attributeHasFieldErrors("paciente", "usuario.login"));
    }

    @Test
    void testCadastroMedicoCriaUsuarioComPerfilMedicoEAutenticaNoBanco() throws Exception {
        mockMvc.perform(post("/medicos/save")
                        .with(user("secretaria").roles("SECRETARIA"))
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
                .andExpect(authenticated().withUsername("dra.helena").withRoles("MEDICO"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/consultas/list"));
    }

    @Test
    void testEditarPacienteSemNovaSenhaPreservaHashEAtualizaQuandoInformada() throws Exception {
        // Edita paciente id=3 (Davi Soares, vinculado ao usuario 'davi' com senha '123') sem trocar senha
        mockMvc.perform(post("/pacientes/update")
                        .with(user("secretaria").roles("SECRETARIA"))
                        .with(csrf())
                        .param("id", "3")
                        .param("nome", "Davi Soares Atualizado")
                        .param("cpf", "33344455566")
                        .param("email", "davi@email.com")
                        .param("telefone", "63992008888")
                        .param("convenio", "Unimed")
                        .param("usuario.login", "paciente1")
                        .param("usuario.password", ""))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/pacientes/list"));

        // Senha antiga continua funcionando normalmente
        mockMvc.perform(formLogin("/login").user("paciente1").password("123"))
                .andExpect(authenticated().withUsername("paciente1").withRoles("PACIENTE"));

        // Agora altera a senha na edição de outro paciente
        mockMvc.perform(post("/pacientes/save")
                        .with(user("secretaria").roles("SECRETARIA"))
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
                        .with(user("admin").roles("ADMIN"))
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
                .andExpect(authenticated().withUsername("lucas.mendes").withRoles("PACIENTE"));
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void testTelaEdicaoPacienteNaoVazaHashESuportaPessoaSemUsuario() throws Exception {
        mockMvc.perform(get("/pacientes/edit/3"))
                .andExpect(status().isOk())
                .andExpect(view().name("paciente/form"))
                .andExpect(content().string(containsString("value=\"paciente1\"")))
                .andExpect(content().string(not(containsString("$2a$"))));

        mockMvc.perform(get("/pacientes/edit/4"))
                .andExpect(status().isOk())
                .andExpect(view().name("paciente/form"))
                .andExpect(content().string(containsString("value=\"paciente2\"")))
                .andExpect(content().string(not(containsString("$2a$"))));
    }

    // --- TESTES DAS ROTAS EXISTENTES E VALIDAÇÃO ---

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void testPacientesList() throws Exception {
        mockMvc.perform(get("/pacientes/list"))
                .andExpect(status().isOk())
                .andExpect(view().name("paciente/list"));
    }

    @Test
    @WithMockUser(username = "secretaria", roles = "SECRETARIA")
    void testPacientesForm() throws Exception {
        mockMvc.perform(get("/pacientes/form"))
                .andExpect(status().isOk())
                .andExpect(view().name("paciente/form"));
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void testPacientesHistorico() throws Exception {
        mockMvc.perform(get("/pacientes/historico/3"))
                .andExpect(status().isOk())
                .andExpect(view().name("paciente/historico"));
    }

    @Test
    @WithMockUser(username = "secretaria", roles = "SECRETARIA")
    void testMedicosList() throws Exception {
        mockMvc.perform(get("/medicos/list"))
                .andExpect(status().isOk())
                .andExpect(view().name("medico/list"));
    }

    @Test
    @WithMockUser(username = "secretaria", roles = "SECRETARIA")
    void testMedicosForm() throws Exception {
        mockMvc.perform(get("/medicos/form"))
                .andExpect(status().isOk())
                .andExpect(view().name("medico/form"));
    }

    @Test
    @WithMockUser(username = "medico1", roles = "MEDICO")
    void testMedicosHistorico() throws Exception {
        mockMvc.perform(get("/medicos/historico/1"))
                .andExpect(status().isOk())
                .andExpect(view().name("medico/historico"));
    }

    @Test
    @WithMockUser(username = "paciente1", roles = "PACIENTE")
    void testConsultasList() throws Exception {
        mockMvc.perform(get("/consultas/list"))
                .andExpect(status().isOk())
                .andExpect(view().name("consulta/list"));
    }

    @Test
    @WithMockUser(username = "secretaria", roles = "SECRETARIA")
    void testConsultasForm() throws Exception {
        mockMvc.perform(get("/consultas/form"))
                .andExpect(status().isOk())
                .andExpect(view().name("consulta/form"));
    }

    @Test
    @WithMockUser(username = "secretaria", roles = "SECRETARIA")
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
    @WithMockUser(username = "secretaria", roles = "SECRETARIA")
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
    @WithMockUser(username = "secretaria", roles = "SECRETARIA")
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
    @WithMockUser(username = "secretaria", roles = "SECRETARIA")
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
    @WithMockUser(username = "secretaria", roles = "SECRETARIA")
    void testConsultaSaveInvalido() throws Exception {
        // Sem selecionar agendamento pendente ou com valor negativo -> retorna formulário com erro
        mockMvc.perform(post("/consultas/save")
                        .with(csrf())
                        .param("value", "-50.00")
                        .param("observation", "Teste"))
                .andExpect(status().isOk())
                .andExpect(view().name("consulta/form"))
                .andExpect(model().attributeExists("erro"));
    }

    @Test
    void testRegistrarConsultaViaConsultasFormExigeAgendamentoPendente() throws Exception {
        LocalDate hoje = LocalDate.now();
        String hojeFormatado = hoje.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));

        // Cria disponibilidade para HOJE e agendamento pendente
        mockMvc.perform(post("/agendas/save")
                        .with(user("admin").roles("ADMIN"))
                        .with(csrf())
                        .param("medicoId", "2")
                        .param("data", hoje.toString())
                        .param("horario", "16:00"))
                .andExpect(status().is3xxRedirection());

        Agenda agenda = agendaRepository.findAllByOrderByDataAscHorarioAsc().stream()
                .filter(a -> a.getData().equals(hoje)
                        && a.getHorario().equals(LocalTime.of(16, 0)))
                .findFirst()
                .orElseThrow();

        mockMvc.perform(post("/agendamentos/agendar")
                        .with(user("paciente1").roles("PACIENTE"))
                        .with(csrf())
                        .param("agendaId", String.valueOf(agenda.getId()))
                        .param("formaPagamento", "PIX")
                        .param("valorPago", valorVigenteAgenda(agenda.getId())))
                .andExpect(status().is3xxRedirection());

        Agendamento pendente = agendamentoRepository.findAllByOrderByAgendaDataAscAgendaHorarioAsc().stream()
                .filter(ag -> ag.getAgenda().getId().equals(agenda.getId()))
                .findFirst()
                .orElseThrow();

        // /consultas/form lista o agendamento pendente de HOJE sem campo editável de valor
        mockMvc.perform(get("/consultas/form").with(user("secretaria").roles("SECRETARIA")))
                .andExpect(status().isOk())
                .andExpect(view().name("consulta/form"))
                .andExpect(content().string(containsString(hojeFormatado + " às 16:00")))
                .andExpect(content().string(not(containsString("name=\"value\""))));

        // POST /consultas/save confirma presença usando automaticamente o valor pago no agendamento
        mockMvc.perform(post("/consultas/save")
                        .with(user("secretaria").roles("SECRETARIA"))
                        .with(csrf())
                        .param("agendamentoId", String.valueOf(pendente.getId()))
                        .param("observation", "Registrada via tela de consulta"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/consultas/list"))
                .andExpect(flash().attributeExists("mensagem"));

        assertEquals(StatusAgendamento.REALIZADO,
                agendamentoRepository.findById(pendente.getId()).orElseThrow().getStatus());
    }

    @Test
    @WithMockUser(username = "secretaria", roles = "SECRETARIA")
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
    @WithMockUser(username = "secretaria", roles = "SECRETARIA")
    void testSecretariaRemoveConsulta() throws Exception {
        mockMvc.perform(get("/consultas/remove/2"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/consultas/list"))
                .andExpect(flash().attributeExists("mensagem"));
    }

    // --- TESTES DA FUNCIONALIDADE DE AGENDA DA CLÍNICA ---

    @Test
    void testCadastrarDisponibilidadeEImpedirDuplicidade() throws Exception {
        // Paciente não pode cadastrar disponibilidade
        mockMvc.perform(get("/agendas/form").with(user("paciente1").roles("PACIENTE")))
                .andExpect(status().isForbidden());

        // Médico cadastra disponibilidade com sucesso (status inicial DISPONIVEL)
        mockMvc.perform(post("/agendas/save")
                        .with(user("medico1").roles("MEDICO"))
                        .with(csrf())
                        .param("medicoId", "1")
                        .param("data", "2026-12-20")
                        .param("horario", "08:30"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/agendas/list"))
                .andExpect(flash().attributeExists("mensagem"));

        assertTrue(agendaRepository.existsByMedicoIdAndDataAndHorario(
                1L, LocalDate.of(2026, 12, 20), LocalTime.of(8, 30)));

        // Horário duplicado para o mesmo médico deve ser rejeitado
        mockMvc.perform(post("/agendas/save")
                        .with(user("admin").roles("ADMIN"))
                        .with(csrf())
                        .param("medicoId", "1")
                        .param("data", "2026-12-20")
                        .param("horario", "08:30"))
                .andExpect(status().isOk())
                .andExpect(view().name("agenda/form"))
                .andExpect(model().attributeExists("erro"));
    }

    @Test
    void testFluxoCompletoAgendamentoConfirmacaoEConsulta() throws Exception {
        LocalDate hoje = LocalDate.now();
        String hojeFormatado = hoje.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));

        // 1. Cadastra disponibilidade para HOJE para permitir confirmação de presença no dia
        mockMvc.perform(post("/agendas/save")
                        .with(user("secretaria").roles("SECRETARIA"))
                        .with(csrf())
                        .param("medicoId", "1")
                        .param("data", hoje.toString())
                        .param("horario", "11:00"))
                .andExpect(status().is3xxRedirection());

        Agenda agenda = agendaRepository.findAllByOrderByDataAscHorarioAsc().stream()
                .filter(a -> a.getData().equals(hoje)
                        && a.getHorario().equals(LocalTime.of(11, 0)))
                .findFirst()
                .orElseThrow();
        assertEquals(StatusAgenda.DISPONIVEL, agenda.getStatus());

        // 2. Horário aparece na tela de disponíveis
        mockMvc.perform(get("/agendas/disponiveis").with(user("paciente1").roles("PACIENTE")))
                .andExpect(status().isOk())
                .andExpect(view().name("agenda/disponiveis"))
                .andExpect(content().string(containsString(hojeFormatado)))
                .andExpect(content().string(containsString("11:00")));

        int consultasAntes = consultaRepository.consultaList().size();

        // 3. Paciente agenda o horário
        mockMvc.perform(post("/agendamentos/agendar")
                        .with(user("paciente1").roles("PACIENTE"))
                        .with(csrf())
                        .param("agendaId", String.valueOf(agenda.getId()))
                        .param("formaPagamento", "PIX")
                        .param("valorPago", valorVigenteAgenda(agenda.getId())))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/agendamentos/list"))
                .andExpect(flash().attributeExists("mensagem"));

        // Agenda passa para AGENDADO, nenhuma Consulta é criada ainda!
        Agenda agendaPosReserva = agendaRepository.findById(agenda.getId()).orElseThrow();
        assertEquals(StatusAgenda.AGENDADO, agendaPosReserva.getStatus());
        assertEquals(consultasAntes, consultaRepository.consultaList().size());

        // Horário reservado não aparece mais na listagem de disponíveis
        mockMvc.perform(get("/agendas/disponiveis").with(user("paciente1").roles("PACIENTE")))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("11:00"))));

        // Tentativa de agendar novamente o mesmo horário ocupado deve falhar com erro
        mockMvc.perform(post("/agendamentos/agendar")
                        .with(user("secretaria").roles("SECRETARIA"))
                        .with(csrf())
                        .param("agendaId", String.valueOf(agenda.getId()))
                        .param("pacienteId", "4"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/agendas/disponiveis"))
                .andExpect(flash().attributeExists("erro"));

        Agendamento agendamento = agendamentoRepository.findAllByOrderByAgendaDataAscAgendaHorarioAsc().stream()
                .filter(ag -> ag.getAgenda().getId().equals(agenda.getId()))
                .findFirst()
                .orElseThrow();
        assertEquals(StatusAgendamento.AGENDADO, agendamento.getStatus());
        assertEquals(3L, agendamento.getPaciente().getId());

        // 4. Paciente e Médico NÃO podem confirmar presença (somente clínica: ADMIN/SECRETARIA)
        mockMvc.perform(post("/agendamentos/confirmar/" + agendamento.getId())
                        .with(user("paciente1").roles("PACIENTE"))
                        .with(csrf()))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/agendamentos/confirmar/" + agendamento.getId())
                        .with(user("medico1").roles("MEDICO"))
                        .with(csrf()))
                .andExpect(status().isForbidden());

        // 5. Secretaria confirma presença -> Consulta é criada vinculada ao Agendamento e status vira REALIZADO
        mockMvc.perform(get("/agendamentos/confirmar/" + agendamento.getId())
                        .with(user("secretaria").roles("SECRETARIA")))
                .andExpect(status().isOk())
                .andExpect(view().name("agendamento/confirmar"));

        mockMvc.perform(post("/agendamentos/confirmar/" + agendamento.getId())
                        .with(user("secretaria").roles("SECRETARIA"))
                        .with(csrf())
                        .param("value", "320.00")
                        .param("observation", "Atendimento confirmado pela recepção"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/agendamentos/list"))
                .andExpect(flash().attributeExists("mensagem"));

        Agendamento agendamentoConfirmado = agendamentoRepository.findById(agendamento.getId()).orElseThrow();
        assertEquals(StatusAgendamento.REALIZADO, agendamentoConfirmado.getStatus());
        assertEquals(consultasAntes + 1, consultaRepository.consultaList().size());

        // Em /agendas/list, o horário já confirmado aparece como CONSULTA REALIZADA
        mockMvc.perform(get("/agendas/list").with(user("secretaria").roles("SECRETARIA")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("CONSULTA REALIZADA")));

        Consulta consultaRegistrada = consultaRepository.consultaList().stream()
                .filter(c -> c.getAgendamento() != null && c.getAgendamento().getId().equals(agendamento.getId()))
                .findFirst()
                .orElseThrow();
        assertNotNull(consultaRegistrada.getId());
        assertEquals(1L, consultaRegistrada.getMedico().getId());
        assertEquals(3L, consultaRegistrada.getPaciente().getId());

        // 6. Não permite confirmar novamente nem cancelar agendamento já REALIZADO
        mockMvc.perform(post("/agendamentos/confirmar/" + agendamento.getId())
                        .with(user("secretaria").roles("SECRETARIA"))
                        .with(csrf())
                        .param("value", "320.00"))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attributeExists("erro"));

        mockMvc.perform(post("/agendamentos/cancelar/" + agendamento.getId())
                        .with(user("secretaria").roles("SECRETARIA"))
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attributeExists("erro"));
    }

    @Test
    void testCancelamentoLiberaHorarioEPermiteReagendamentoPorOutroPaciente() throws Exception {
        // Cadastra disponibilidade
        mockMvc.perform(post("/agendas/save")
                        .with(user("admin").roles("ADMIN"))
                        .with(csrf())
                        .param("medicoId", "2")
                        .param("data", "2026-12-22")
                        .param("horario", "15:30"))
                .andExpect(status().is3xxRedirection());

        Agenda agenda = agendaRepository.findAllByOrderByDataAscHorarioAsc().stream()
                .filter(a -> a.getData().equals(LocalDate.of(2026, 12, 22))
                        && a.getHorario().equals(LocalTime.of(15, 30)))
                .findFirst()
                .orElseThrow();

        // Paciente (id=3) agenda o horário
        mockMvc.perform(post("/agendamentos/agendar")
                        .with(user("paciente1").roles("PACIENTE"))
                        .with(csrf())
                        .param("agendaId", String.valueOf(agenda.getId()))
                        .param("formaPagamento", "CARTAO_DEBITO")
                        .param("valorPago", valorVigenteAgenda(agenda.getId())))
                .andExpect(status().is3xxRedirection());

        Agendamento primeiroAgendamento = agendamentoRepository.findAllByOrderByAgendaDataAscAgendaHorarioAsc().stream()
                .filter(ag -> ag.getAgenda().getId().equals(agenda.getId()))
                .findFirst()
                .orElseThrow();

        // Paciente cancela seu próprio agendamento
        mockMvc.perform(post("/agendamentos/cancelar/" + primeiroAgendamento.getId())
                        .with(user("paciente1").roles("PACIENTE"))
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/agendamentos/list"))
                .andExpect(flash().attributeExists("mensagem"));

        assertEquals(StatusAgendamento.CANCELADO,
                agendamentoRepository.findById(primeiroAgendamento.getId()).orElseThrow().getStatus());
        assertEquals(StatusAgenda.DISPONIVEL,
                agendaRepository.findById(agenda.getId()).orElseThrow().getStatus());

        // Outro paciente (id=4, Maria Oliveira) consegue agendar o mesmo horário liberado!
        mockMvc.perform(post("/agendamentos/agendar")
                        .with(user("secretaria").roles("SECRETARIA"))
                        .with(csrf())
                        .param("agendaId", String.valueOf(agenda.getId()))
                        .param("pacienteId", "4")
                        .param("formaPagamento", "DINHEIRO")
                        .param("valorPago", valorVigenteAgenda(agenda.getId())))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/agendamentos/list"))
                .andExpect(flash().attributeExists("mensagem"));

        assertEquals(StatusAgenda.AGENDADO,
                agendaRepository.findById(agenda.getId()).orElseThrow().getStatus());

        Agendamento segundoAgendamento = agendamentoRepository.findAllByOrderByAgendaDataAscAgendaHorarioAsc().stream()
                .filter(ag -> ag.getAgenda().getId().equals(agenda.getId())
                        && ag.getStatus() == StatusAgendamento.AGENDADO)
                .findFirst()
                .orElseThrow();
        assertEquals(4L, segundoAgendamento.getPaciente().getId());

        // Paciente (id=3) NÃO pode cancelar o agendamento do paciente id=4 -> 403 Forbidden
        mockMvc.perform(post("/agendamentos/cancelar/" + segundoAgendamento.getId())
                        .with(user("paciente1").roles("PACIENTE"))
                        .with(csrf()))
                .andExpect(status().isForbidden());
    }

    // --- TESTES DE PRIVACIDADE, PESQUISA/FILTROS E HISTÓRICO DE VALORES POR MÉDICO ---

    @Test
    void testPrivacidadeConsultasPorPerfil() throws Exception {
        // PACIENTE (Davi Soares, id=3) vê apenas sua consulta ('Consulta de rotina') e nunca a de Maria Oliveira,
        // mesmo tentando forçar ?pacienteId=4 na query string
        mockMvc.perform(get("/consultas/list")
                        .param("pacienteId", "4")
                        .with(user("paciente1").roles("PACIENTE")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Consulta de rotina")))
                .andExpect(content().string(not(containsString("Maria Oliveira"))));

        // MEDICO (Dra. Laura, id=1) vê apenas suas consultas e nunca as do Dr. Carlos, mesmo passando ?medicoId=2
        mockMvc.perform(get("/consultas/list")
                        .param("medicoId", "2")
                        .with(user("medico1").roles("MEDICO")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Dra. Laura")))
                .andExpect(content().string(not(containsString("Dr. Carlos Eduardo"))));
    }

    @Test
    void testPesquisaEFiltrosNasCincoListagens() throws Exception {
        // 1. Pacientes: busca por nome/convênio
        mockMvc.perform(get("/pacientes/list")
                        .param("busca", "Bradesco")
                        .with(user("secretaria").roles("SECRETARIA")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Maria Oliveira")))
                .andExpect(content().string(not(containsString("Davi Soares"))));

        // 2. Médicos: busca por CRM (acesso restrito a ADMIN/SECRETARIA)
        mockMvc.perform(get("/medicos/list")
                        .param("busca", "654321")
                        .with(user("secretaria").roles("SECRETARIA")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Dr. Carlos Eduardo")))
                .andExpect(content().string(not(containsString("Dra. Laura"))));

        // 3. Agenda disponíveis e grade completa: filtro por médico e data
        mockMvc.perform(get("/agendas/disponiveis")
                        .param("medicoId", "2")
                        .param("data", "2026-12-11")
                        .with(user("paciente1").roles("PACIENTE")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("11/12/2026")))
                .andExpect(content().string(not(containsString("10/12/2026"))));

        mockMvc.perform(get("/agendas/list")
                        .param("medicoId", "2")
                        .param("status", "DISPONIVEL")
                        .with(user("secretaria").roles("SECRETARIA")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Dr. Carlos Eduardo")));

        // 4. Agendamentos: filtro por status
        mockMvc.perform(get("/agendamentos/list")
                        .param("status", "CANCELADO")
                        .with(user("secretaria").roles("SECRETARIA")))
                .andExpect(status().isOk())
                .andExpect(view().name("agendamento/list"));

        // 5. Consultas: filtro por médico e período
        mockMvc.perform(get("/consultas/list")
                        .param("medicoId", "1")
                        .param("dataInicio", "2026-09-01")
                        .param("dataFim", "2026-09-30")
                        .with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Consulta de rotina")));
    }

    @Test
    void testHistoricoValoresPorMedicoEImutabilidadeDeConsultasAnteriores() throws Exception {
        // Médico não pode acessar tela de valores
        mockMvc.perform(get("/valores/list").with(user("medico1").roles("MEDICO")))
                .andExpect(status().isForbidden());

        // Consulta inicial id=1 (Dra. Laura) tem valor 250.00
        Consulta consultaAnteriorAntes = consultaRepository.consulta(1L);
        assertEquals(0, consultaAnteriorAntes.getValue().compareTo(new java.math.BigDecimal("250.00")));

        // Secretaria atualiza o valor vigente do Dr. Carlos Eduardo (id=2) de 350.00 para 410.00
        mockMvc.perform(post("/valores/save")
                        .with(user("secretaria").roles("SECRETARIA"))
                        .with(csrf())
                        .param("medicoId", "2")
                        .param("valor", "410.00"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/valores/list?medicoId=2"))
                .andExpect(flash().attributeExists("mensagem"));

        // Histórico mantém registro encerrado (350.00) e novo vigente (410.00)
        var historicoMedico2 = valorConsultaMedicoRepository.findByMedicoIdOrderByDataInicioVigenciaDesc(2L);
        assertTrue(historicoMedico2.size() >= 2);
        assertEquals(0, historicoMedico2.get(0).getValor().compareTo(new java.math.BigDecimal("410.00")));
        assertTrue(historicoMedico2.get(0).isVigente());
        assertTrue(historicoMedico2.stream().anyMatch(v -> !v.isVigente()
                && v.getValor().compareTo(new java.math.BigDecimal("350.00")) == 0
                && v.getDataFimVigencia() != null));

        // Cria disponibilidade para HOJE + agendamento para Dr. Carlos e confirma presença SEM informar valor manual -> usa 410.00 vigente!
        LocalDate hoje = LocalDate.now();
        mockMvc.perform(post("/agendas/save")
                        .with(user("admin").roles("ADMIN"))
                        .with(csrf())
                        .param("medicoId", "2")
                        .param("data", hoje.toString())
                        .param("horario", "17:00"))
                .andExpect(status().is3xxRedirection());

        Agenda agendaValor = agendaRepository.findAllByOrderByDataAscHorarioAsc().stream()
                .filter(a -> a.getData().equals(hoje)
                        && a.getHorario().equals(LocalTime.of(17, 0)))
                .findFirst()
                .orElseThrow();

        mockMvc.perform(post("/agendamentos/agendar")
                        .with(user("paciente1").roles("PACIENTE"))
                        .with(csrf())
                        .param("agendaId", String.valueOf(agendaValor.getId()))
                        .param("formaPagamento", "PIX")
                        .param("valorPago", valorVigenteAgenda(agendaValor.getId())))
                .andExpect(status().is3xxRedirection());

        Agendamento agValor = agendamentoRepository.findAllByOrderByAgendaDataAscAgendaHorarioAsc().stream()
                .filter(ag -> ag.getAgenda().getId().equals(agendaValor.getId()))
                .findFirst()
                .orElseThrow();

        mockMvc.perform(post("/agendamentos/confirmar/" + agValor.getId())
                        .with(user("secretaria").roles("SECRETARIA"))
                        .with(csrf())
                        .param("observation", "Usando valor vigente automático"))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attributeExists("mensagem"));

        Consulta consultaCriadaCom410 = consultaRepository.consultaList().stream()
                .filter(c -> c.getAgendamento() != null && c.getAgendamento().getId().equals(agValor.getId()))
                .findFirst()
                .orElseThrow();
        assertEquals(0, consultaCriadaCom410.getValue().compareTo(new java.math.BigDecimal("410.00")));

        // Atualiza novamente o valor do Dr. Carlos para 490.00 -> consulta já registrada deve continuar com 410.00!
        mockMvc.perform(post("/valores/save")
                        .with(user("admin").roles("ADMIN"))
                        .with(csrf())
                        .param("medicoId", "2")
                        .param("valor", "490.00"))
                .andExpect(status().is3xxRedirection());

        Consulta consultaAposReajuste = consultaRepository.consulta(consultaCriadaCom410.getId());
        assertEquals(0, consultaAposReajuste.getValue().compareTo(new java.math.BigDecimal("410.00")));

        // Tela /valores/list exibe VIGENTE e ENCERRADO
        mockMvc.perform(get("/valores/list")
                        .param("medicoId", "2")
                        .with(user("secretaria").roles("SECRETARIA")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("490.00")))
                .andExpect(content().string(containsString("410.00")))
                .andExpect(content().string(containsString("VIGENTE")))
                .andExpect(content().string(containsString("ENCERRADO")));
    }

    @Test
    void testConfirmarPresencaForaDoDiaDoAgendamentoEhBloqueada() throws Exception {
        LocalDate dataFutura = LocalDate.now().plusDays(2);
        LocalDate dataPassada = LocalDate.now().minusDays(1);

        // Cria e agenda horário em data futura
        mockMvc.perform(post("/agendas/save")
                        .with(user("admin").roles("ADMIN"))
                        .with(csrf())
                        .param("medicoId", "1")
                        .param("data", dataFutura.toString())
                        .param("horario", "13:00"))
                .andExpect(status().is3xxRedirection());

        Agenda agendaFutura = agendaRepository.findAllByOrderByDataAscHorarioAsc().stream()
                .filter(a -> a.getData().equals(dataFutura) && a.getHorario().equals(LocalTime.of(13, 0)))
                .findFirst()
                .orElseThrow();

        mockMvc.perform(post("/agendamentos/agendar")
                        .with(user("paciente1").roles("PACIENTE"))
                        .with(csrf())
                        .param("agendaId", String.valueOf(agendaFutura.getId()))
                        .param("formaPagamento", "PIX")
                        .param("valorPago", valorVigenteAgenda(agendaFutura.getId())))
                .andExpect(status().is3xxRedirection());

        Agendamento agFuturo = agendamentoRepository.findAllByOrderByAgendaDataAscAgendaHorarioAsc().stream()
                .filter(ag -> ag.getAgenda().getId().equals(agendaFutura.getId()))
                .findFirst()
                .orElseThrow();

        // Cria e agenda horário em data passada
        mockMvc.perform(post("/agendas/save")
                        .with(user("admin").roles("ADMIN"))
                        .with(csrf())
                        .param("medicoId", "1")
                        .param("data", dataPassada.toString())
                        .param("horario", "13:30"))
                .andExpect(status().is3xxRedirection());

        Agenda agendaPassada = agendaRepository.findAllByOrderByDataAscHorarioAsc().stream()
                .filter(a -> a.getData().equals(dataPassada) && a.getHorario().equals(LocalTime.of(13, 30)))
                .findFirst()
                .orElseThrow();

        mockMvc.perform(post("/agendamentos/agendar")
                        .with(user("paciente1").roles("PACIENTE"))
                        .with(csrf())
                        .param("agendaId", String.valueOf(agendaPassada.getId()))
                        .param("formaPagamento", "PIX")
                        .param("valorPago", valorVigenteAgenda(agendaPassada.getId())))
                .andExpect(status().is3xxRedirection());

        Agendamento agPassado = agendamentoRepository.findAllByOrderByAgendaDataAscAgendaHorarioAsc().stream()
                .filter(ag -> ag.getAgenda().getId().equals(agendaPassada.getId()))
                .findFirst()
                .orElseThrow();

        int consultasAntes = consultaRepository.consultaList().size();

        // Tentativa de abrir tela ou confirmar presença para data futura deve falhar
        mockMvc.perform(get("/agendamentos/confirmar/" + agFuturo.getId())
                        .with(user("secretaria").roles("SECRETARIA")))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/agendamentos/list"))
                .andExpect(flash().attributeExists("erro"));

        mockMvc.perform(post("/agendamentos/confirmar/" + agFuturo.getId())
                        .with(user("secretaria").roles("SECRETARIA"))
                        .with(csrf())
                        .param("value", "280.00"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/agendamentos/list"))
                .andExpect(flash().attributeExists("erro"));

        // Tentativa via /consultas/save para data futura ou passada também deve falhar
        mockMvc.perform(post("/consultas/save")
                        .with(user("secretaria").roles("SECRETARIA"))
                        .with(csrf())
                        .param("agendamentoId", String.valueOf(agPassado.getId()))
                        .param("value", "280.00"))
                .andExpect(status().isOk())
                .andExpect(view().name("consulta/form"))
                .andExpect(model().attributeExists("erro"));

        // Nenhum dos dois virou REALIZADO e nenhuma consulta foi criada
        assertEquals(StatusAgendamento.AGENDADO,
                agendamentoRepository.findById(agFuturo.getId()).orElseThrow().getStatus());
        assertEquals(StatusAgendamento.AGENDADO,
                agendamentoRepository.findById(agPassado.getId()).orElseThrow().getStatus());
        assertEquals(consultasAntes, consultaRepository.consultaList().size());
    }

    @Test
    void testIsolamentoEstritoMedicoEmHistoricoEHorariosDisponiveis() throws Exception {
        // MEDICO (Dra. Laura, id=1) em /agendas/disponiveis passando ?medicoId=2 vê apenas os próprios horários (e o menu individualizado)
        mockMvc.perform(get("/agendas/disponiveis")
                        .param("medicoId", "2")
                        .with(user("medico1").roles("MEDICO")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Dra. Laura")))
                .andExpect(content().string(containsString("Minha Agenda")))
                .andExpect(content().string(containsString("Meus Agendamentos")))
                .andExpect(content().string(containsString("Minhas Consultas")))
                .andExpect(content().string(not(containsString("Dr. Carlos Eduardo"))));

        // MEDICO (Dra. Laura, id=1) em /agendas/list passando ?medicoId=2 vê apenas os próprios horários
        mockMvc.perform(get("/agendas/list")
                        .param("medicoId", "2")
                        .with(user("medico1").roles("MEDICO")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Dra. Laura")))
                .andExpect(content().string(not(containsString("Dr. Carlos Eduardo"))));

        // Fail-closed: ROLE_MEDICO sem cadastro de Medico vinculado NÃO vê horários de outros médicos nem pode cadastrar
        mockMvc.perform(get("/agendas/disponiveis")
                        .param("medicoId", "1")
                        .with(user("medico.sem.vinculo").roles("MEDICO")))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("Dra. Laura"))))
                .andExpect(content().string(not(containsString("Dr. Carlos Eduardo"))));

        mockMvc.perform(get("/agendas/list")
                        .param("medicoId", "1")
                        .with(user("medico.sem.vinculo").roles("MEDICO")))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("Dra. Laura"))));

        mockMvc.perform(get("/agendas/form")
                        .with(user("medico.sem.vinculo").roles("MEDICO")))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/agendas/save")
                        .with(user("medico.sem.vinculo").roles("MEDICO"))
                        .with(csrf())
                        .param("medicoId", "1")
                        .param("data", "2026-12-30")
                        .param("horario", "09:00"))
                .andExpect(status().isForbidden());

        // Cria uma consulta do Dr. Carlos (id=2) com o paciente Davi Soares (id=3)
        LocalDate hoje = LocalDate.now();
        mockMvc.perform(post("/agendas/save")
                        .with(user("admin").roles("ADMIN"))
                        .with(csrf())
                        .param("medicoId", "2")
                        .param("data", hoje.toString())
                        .param("horario", "18:00"))
                .andExpect(status().is3xxRedirection());

        Agenda agendaOutroMedico = agendaRepository.findAllByOrderByDataAscHorarioAsc().stream()
                .filter(a -> a.getData().equals(hoje) && a.getHorario().equals(LocalTime.of(18, 0)))
                .findFirst()
                .orElseThrow();

        mockMvc.perform(post("/agendamentos/agendar")
                        .with(user("paciente1").roles("PACIENTE"))
                        .with(csrf())
                        .param("agendaId", String.valueOf(agendaOutroMedico.getId()))
                        .param("formaPagamento", "PIX")
                        .param("valorPago", valorVigenteAgenda(agendaOutroMedico.getId())))
                .andExpect(status().is3xxRedirection());

        Agendamento agOutroMedico = agendamentoRepository.findAllByOrderByAgendaDataAscAgendaHorarioAsc().stream()
                .filter(ag -> ag.getAgenda().getId().equals(agendaOutroMedico.getId()))
                .findFirst()
                .orElseThrow();

        mockMvc.perform(post("/agendamentos/confirmar/" + agOutroMedico.getId())
                        .with(user("secretaria").roles("SECRETARIA"))
                        .with(csrf())
                        .param("value", "350.00")
                        .param("observation", "Atendimento exclusivo Dr Carlos"))
                .andExpect(status().is3xxRedirection());

        // Dra. Laura (id=1) acessa histórico de Davi Soares (id=3): vê sua própria consulta, mas NÃO a do Dr. Carlos!
        mockMvc.perform(get("/pacientes/historico/3").with(user("medico1").roles("MEDICO")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Consulta de rotina")))
                .andExpect(content().string(containsString("Minhas Consultas")))
                .andExpect(content().string(not(containsString("Atendimento exclusivo Dr Carlos"))));

        // Secretaria acessa histórico de Davi Soares (id=3): vê consultas de ambos os médicos
        mockMvc.perform(get("/pacientes/historico/3").with(user("secretaria").roles("SECRETARIA")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Consulta de rotina")))
                .andExpect(content().string(containsString("Atendimento exclusivo Dr Carlos")));

        // Vínculo apenas por agendamento ativo (sem consulta): Maria Oliveira (id=4) agenda com Dra. Laura (id=1)
        mockMvc.perform(post("/agendas/save")
                        .with(user("admin").roles("ADMIN"))
                        .with(csrf())
                        .param("medicoId", "1")
                        .param("data", hoje.plusDays(3).toString())
                        .param("horario", "14:30"))
                .andExpect(status().is3xxRedirection());

        Agenda agendaVinculo = agendaRepository.findAllByOrderByDataAscHorarioAsc().stream()
                .filter(a -> a.getData().equals(hoje.plusDays(3)) && a.getHorario().equals(LocalTime.of(14, 30)))
                .findFirst()
                .orElseThrow();

        mockMvc.perform(post("/agendamentos/agendar")
                        .with(user("secretaria").roles("SECRETARIA"))
                        .with(csrf())
                        .param("agendaId", String.valueOf(agendaVinculo.getId()))
                        .param("pacienteId", "4")
                        .param("formaPagamento", "CONVENIO")
                        .param("valorPago", valorVigenteAgenda(agendaVinculo.getId())))
                .andExpect(status().is3xxRedirection());

        Agendamento agMariaComLaura = agendamentoRepository.findAllByOrderByAgendaDataAscAgendaHorarioAsc().stream()
                .filter(ag -> ag.getAgenda().getId().equals(agendaVinculo.getId()))
                .findFirst()
                .orElseThrow();

        // Com agendamento ativo, Dra. Laura acessa histórico de Maria Oliveira (sem ver consulta do Dr. Carlos)
        mockMvc.perform(get("/pacientes/historico/4").with(user("medico1").roles("MEDICO")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Maria Oliveira")))
                .andExpect(content().string(not(containsString("Retorno pós-exames"))));

        // Isolamento em /agendamentos/list: PACIENTE (id=3) passando ?pacienteId=4 não vê agendamento da Maria Oliveira
        mockMvc.perform(get("/agendamentos/list")
                        .param("pacienteId", "4")
                        .with(user("paciente1").roles("PACIENTE")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Meus Agendamentos")))
                .andExpect(content().string(not(containsString("Maria Oliveira"))));

        // Isolamento em /agendamentos/list: MEDICO (id=1) passando ?medicoId=2 vê Maria (agendada consigo), mas não Dr. Carlos
        mockMvc.perform(get("/agendamentos/list")
                        .param("medicoId", "2")
                        .with(user("medico1").roles("MEDICO")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Maria Oliveira")))
                .andExpect(content().string(not(containsString("Dr. Carlos Eduardo"))));

        // Ao cancelar o agendamento de Maria com Dra. Laura, Dra. Laura perde acesso ao histórico de Maria (403)
        mockMvc.perform(post("/agendamentos/cancelar/" + agMariaComLaura.getId())
                        .with(user("secretaria").roles("SECRETARIA"))
                        .with(csrf()))
                .andExpect(status().is3xxRedirection());

        mockMvc.perform(get("/pacientes/historico/4").with(user("medico1").roles("MEDICO")))
                .andExpect(status().isForbidden());
    }

    // --- TESTES DA ISSUE #8: FICHA DO PACIENTE E FICHA DO MÉDICO ---

    private void criarConsulta(Long medicoId, Long pacienteId, LocalDateTime dataHora, String valor, String observacao) {
        transactionTemplate.executeWithoutResult(status -> {
            Consulta c = new Consulta();
            c.setDate(dataHora);
            c.setValue(new BigDecimal(valor));
            c.setObservation(observacao);
            c.setMedico(medicoRepository.medico(medicoId));
            c.setPaciente(pacienteRepository.paciente(pacienteId));
            consultaRepository.save(c);
        });
    }

    private String valorVigenteAgenda(Long agendaId) {
        Agenda agenda = agendaRepository.findById(agendaId).orElseThrow();
        return valorConsultaMedicoService.obterValorVigente(agenda.getMedico().getId()).toPlainString();
    }

    private void agendarComoSecretaria(Long agendaId, Long pacienteId) throws Exception {
        mockMvc.perform(post("/agendamentos/agendar")
                        .with(user("secretaria").roles("SECRETARIA"))
                        .with(csrf())
                        .param("agendaId", String.valueOf(agendaId))
                        .param("pacienteId", String.valueOf(pacienteId))
                        .param("formaPagamento", "PIX")
                        .param("valorPago", valorVigenteAgenda(agendaId)))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/agendamentos/list"));
    }

    @Test
    void testFichaPacienteConsolidadaPorGestaoEPacienteE404() throws Exception {
        // Cadastra paciente dedicado (sem convênio -> exibe "Particular")
        mockMvc.perform(post("/pacientes/save")
                        .with(user("secretaria").roles("SECRETARIA"))
                        .with(csrf())
                        .param("nome", "Lucas Ficha")
                        .param("cpf", "55566677788")
                        .param("email", "lucas.ficha@email.com")
                        .param("telefone", "63999001122")
                        .param("convenio", "")
                        .param("usuario.login", "lucasficha")
                        .param("usuario.password", "123"))
                .andExpect(status().is3xxRedirection());

        Paciente lucas = pacienteRepository.buscar("Lucas Ficha").stream().findFirst().orElseThrow();

        // Cria duas consultas em datas distintas (mais antiga com Dr. Carlos e mais recente com Dra. Laura)
        LocalDateTime dataAntiga = LocalDateTime.of(2026, 8, 10, 9, 0);
        LocalDateTime dataRecente = LocalDateTime.of(2026, 10, 20, 15, 30);
        criarConsulta(2L, lucas.getId(), dataAntiga, "140.00", "Avaliacao inicial antiga");
        criarConsulta(1L, lucas.getId(), dataRecente, "210.00", "Retorno clinico recente");

        // Cria 3 agendamentos: 1 pendente hoje, 1 pendente futuro e 1 cancelado (não deve entrar nos próximos)
        LocalDate hoje = LocalDate.now();
        LocalDate futuro = hoje.plusDays(5);
        LocalDate canceladoDia = hoje.plusDays(6);

        Agenda agHoje = agendaRepository.save(new Agenda(medicoRepository.medico(1L), hoje, LocalTime.of(19, 15)));
        Agenda agFuturo = agendaRepository.save(new Agenda(medicoRepository.medico(2L), futuro, LocalTime.of(10, 45)));
        Agenda agCancelado = agendaRepository.save(new Agenda(medicoRepository.medico(1L), canceladoDia, LocalTime.of(11, 15)));

        agendarComoSecretaria(agFuturo.getId(), lucas.getId());
        agendarComoSecretaria(agHoje.getId(), lucas.getId());
        agendarComoSecretaria(agCancelado.getId(), lucas.getId());

        Agendamento agParaCancelar = agendamentoRepository.findByPacienteIdOrderByAgendaDataAscAgendaHorarioAsc(lucas.getId())
                .stream()
                .filter(ag -> ag.getAgenda().getId().equals(agCancelado.getId()))
                .findFirst()
                .orElseThrow();

        mockMvc.perform(post("/agendamentos/cancelar/" + agParaCancelar.getId())
                        .with(user("secretaria").roles("SECRETARIA"))
                        .with(csrf()))
                .andExpect(status().is3xxRedirection());

        // SECRETARIA vê ficha consolidada completa
        var resSecretaria = mockMvc.perform(get("/pacientes/historico/" + lucas.getId())
                        .with(user("secretaria").roles("SECRETARIA")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Ficha do Paciente")))
                .andExpect(content().string(containsString("Lucas Ficha")))
                .andExpect(content().string(containsString("Particular")))
                .andExpect(content().string(containsString("R$ 350.00")))
                .andExpect(content().string(containsString("20/10/2026 15:30")))
                .andExpect(content().string(containsString("10/08/2026 09:00")))
                .andExpect(content().string(containsString("19:15")))
                .andExpect(content().string(containsString("10:45")))
                .andExpect(content().string(not(containsString("11:15"))))
                .andExpect(content().string(containsString("Confirmar Presença")))
                .andExpect(content().string(containsString("Confirmar no dia")))
                .andExpect(content().string(containsString("Cancelar")))
                .andExpect(content().string(containsString("/consultas/list?pacienteId=" + lucas.getId())))
                .andExpect(content().string(containsString("/pacientes/edit/" + lucas.getId())))
                .andReturn();

        FichaService.FichaPaciente fichaSecretaria = (FichaService.FichaPaciente) resSecretaria.getModelAndView()
                .getModel().get("ficha");
        assertEquals(2, fichaSecretaria.totalConsultas());
        assertEquals(0, fichaSecretaria.valorTotalConsultas().compareTo(new BigDecimal("350.00")));
        assertEquals(2, fichaSecretaria.totalAgendamentosPendentes());
        assertEquals(dataRecente, fichaSecretaria.ultimaConsulta());
        assertEquals(agHoje.getDataHora(), fichaSecretaria.proximoAgendamento());

        // Confirma ordenação crescente dos próximos agendamentos e decrescente das consultas no HTML
        String htmlSecretaria = resSecretaria.getResponse().getContentAsString();
        assertTrue(htmlSecretaria.indexOf("19:15") < htmlSecretaria.indexOf("10:45"));
        assertTrue(htmlSecretaria.indexOf("Retorno clinico recente") < htmlSecretaria.indexOf("Avaliacao inicial antiga"));

        // ADMIN também acessa a ficha completa do paciente com sucesso
        mockMvc.perform(get("/pacientes/historico/" + lucas.getId())
                        .with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Lucas Ficha")))
                .andExpect(content().string(containsString("R$ 350.00")))
                .andExpect(content().string(containsString("/pacientes/edit/" + lucas.getId())));

        // PACIENTE autenticado acessa /pacientes/meu-historico -> redireciona para própria ficha
        var loginLucas = mockMvc.perform(formLogin("/login").user("lucasficha").password("123"))
                .andExpect(authenticated().withUsername("lucasficha"))
                .andReturn();
        MockHttpSession sessaoLucas = (MockHttpSession) loginLucas.getRequest().getSession(false);

        mockMvc.perform(get("/pacientes/meu-historico").session(sessaoLucas))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/pacientes/historico/" + lucas.getId()));

        mockMvc.perform(get("/pacientes/historico/" + lucas.getId()).session(sessaoLucas))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Minha Ficha")))
                .andExpect(content().string(containsString("R$ 350.00")))
                .andExpect(content().string(containsString("Cancelar")))
                .andExpect(content().string(not(containsString("Confirmar Presença"))))
                .andExpect(content().string(not(containsString("Editar Cadastro"))));

        // PACIENTE tentando acessar outro paciente ou ID inexistente -> 403 Forbidden
        mockMvc.perform(get("/pacientes/historico/3").session(sessaoLucas))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/pacientes/historico/999999").session(sessaoLucas))
                .andExpect(status().isForbidden());

        // ADMIN e SECRETARIA acessando paciente inexistente -> 404 Not Found
        mockMvc.perform(get("/pacientes/historico/999999").with(user("admin").roles("ADMIN")))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/pacientes/historico/999999").with(user("secretaria").roles("SECRETARIA")))
                .andExpect(status().isNotFound());
    }

    @Test
    void testFichaPacienteIsolamentoEstritoDeAgregadosParaMedico() throws Exception {
        // Cria paciente compartilhado entre Dra. Laura (id=1) e Dr. Carlos (id=2)
        mockMvc.perform(post("/pacientes/save")
                        .with(user("secretaria").roles("SECRETARIA"))
                        .with(csrf())
                        .param("nome", "Fernanda Compartilhada")
                        .param("cpf", "66677788899")
                        .param("email", "fernanda.comp@email.com")
                        .param("telefone", "63998877665")
                        .param("convenio", "Unimed")
                        .param("usuario.login", "fernandacomp")
                        .param("usuario.password", "123"))
                .andExpect(status().is3xxRedirection());

        Paciente fernanda = pacienteRepository.buscar("Fernanda Compartilhada").stream().findFirst().orElseThrow();

        LocalDateTime dataConsultaLaura = LocalDateTime.of(2026, 9, 10, 10, 0);
        LocalDateTime dataConsultaCarlos = LocalDateTime.of(2026, 9, 25, 16, 0);
        criarConsulta(1L, fernanda.getId(), dataConsultaLaura, "200.00", "Consulta Laura Isolada");
        criarConsulta(2L, fernanda.getId(), dataConsultaCarlos, "500.00", "Consulta Carlos Sigilosa");

        LocalDate hoje = LocalDate.now();
        Agenda agLaura = agendaRepository.save(new Agenda(medicoRepository.medico(1L), hoje.plusDays(4), LocalTime.of(8, 30)));
        Agenda agCarlos = agendaRepository.save(new Agenda(medicoRepository.medico(2L), hoje.plusDays(2), LocalTime.of(16, 45)));

        agendarComoSecretaria(agLaura.getId(), fernanda.getId());
        agendarComoSecretaria(agCarlos.getId(), fernanda.getId());

        // Dra. Laura (id=1) acessa ficha de Fernanda: agregados, próximos agendamentos e histórico restritos a ela
        var resLaura = mockMvc.perform(get("/pacientes/historico/" + fernanda.getId())
                        .with(user("medico1").roles("MEDICO")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Fernanda Compartilhada")))
                .andExpect(content().string(containsString("referem-se exclusivamente aos atendimentos vinculados a você")))
                .andExpect(content().string(containsString("Consulta Laura Isolada")))
                .andExpect(content().string(containsString("R$ 200.00")))
                .andExpect(content().string(containsString("08:30")))
                .andExpect(content().string(not(containsString("Consulta Carlos Sigilosa"))))
                .andExpect(content().string(not(containsString("R$ 500.00"))))
                .andExpect(content().string(not(containsString("R$ 700.00"))))
                .andExpect(content().string(not(containsString("16:45"))))
                .andExpect(content().string(not(containsString("Dr. Carlos Eduardo"))))
                .andExpect(content().string(not(containsString("Confirmar Presença"))))
                .andExpect(content().string(not(containsString("Cancelar"))))
                .andReturn();

        FichaService.FichaPaciente fichaLaura = (FichaService.FichaPaciente) resLaura.getModelAndView()
                .getModel().get("ficha");
        assertTrue(fichaLaura.escopoRestritoMedico());
        assertEquals(1, fichaLaura.totalConsultas());
        assertEquals(0, fichaLaura.valorTotalConsultas().compareTo(new BigDecimal("200.00")));
        assertEquals(1, fichaLaura.totalAgendamentosPendentes());
        assertEquals(dataConsultaLaura, fichaLaura.ultimaConsulta());
        assertEquals(agLaura.getDataHora(), fichaLaura.proximoAgendamento());

        // SECRETARIA vê os agregados globais de ambos os médicos
        var resSec = mockMvc.perform(get("/pacientes/historico/" + fernanda.getId())
                        .with(user("secretaria").roles("SECRETARIA")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("R$ 700.00")))
                .andExpect(content().string(containsString("Consulta Laura Isolada")))
                .andExpect(content().string(containsString("Consulta Carlos Sigilosa")))
                .andReturn();

        FichaService.FichaPaciente fichaSec = (FichaService.FichaPaciente) resSec.getModelAndView()
                .getModel().get("ficha");
        assertEquals(2, fichaSec.totalConsultas());
        assertEquals(0, fichaSec.valorTotalConsultas().compareTo(new BigDecimal("700.00")));
        assertEquals(2, fichaSec.totalAgendamentosPendentes());
        assertEquals(dataConsultaCarlos, fichaSec.ultimaConsulta());

        // MEDICO tentando paciente inexistente -> 403 Forbidden (evita enumeração)
        mockMvc.perform(get("/pacientes/historico/999999").with(user("medico1").roles("MEDICO")))
                .andExpect(status().isForbidden());
    }

    @Test
    void testFichaMedicoConsolidadaE404ENavegacao() throws Exception {
        // Cadastra médico dedicado
        mockMvc.perform(post("/medicos/save")
                        .with(user("secretaria").roles("SECRETARIA"))
                        .with(csrf())
                        .param("nome", "Dr. Roberto Ficha")
                        .param("cpf", "77788899900")
                        .param("crm", "998877")
                        .param("email", "roberto.ficha@medicina.com")
                        .param("telefone", "63991112233")
                        .param("usuario.login", "robertoficha")
                        .param("usuario.password", "123"))
                .andExpect(status().is3xxRedirection());

        Medico roberto = medicoRepository.buscar("998877").stream().findFirst().orElseThrow();

        // Define valor vigente = 375.00
        mockMvc.perform(post("/valores/save")
                        .with(user("admin").roles("ADMIN"))
                        .with(csrf())
                        .param("medicoId", String.valueOf(roberto.getId()))
                        .param("valor", "375.00"))
                .andExpect(status().is3xxRedirection());

        // Cria 2 horários disponíveis + 2 horários agendados (um antes e um depois) para validar ordenação crescente
        LocalDate hoje = LocalDate.now();
        agendaRepository.save(new Agenda(roberto, hoje.plusDays(7), LocalTime.of(9, 0)));
        agendaRepository.save(new Agenda(roberto, hoje.plusDays(8), LocalTime.of(10, 0)));
        Agenda agPrimeiro = agendaRepository.save(new Agenda(roberto, hoje.plusDays(3), LocalTime.of(10, 15)));
        Agenda agSegundo = agendaRepository.save(new Agenda(roberto, hoje.plusDays(4), LocalTime.of(14, 20)));

        agendarComoSecretaria(agSegundo.getId(), 4L);
        agendarComoSecretaria(agPrimeiro.getId(), 3L);

        // Cria 3 consultas (2 com Davi Soares e 1 com Maria Oliveira -> 2 pacientes únicos, faturamento 1150.00)
        criarConsulta(roberto.getId(), 3L, LocalDateTime.of(2026, 7, 5, 8, 0), "375.00", "Primeira consulta Roberto");
        criarConsulta(roberto.getId(), 3L, LocalDateTime.of(2026, 8, 12, 11, 30), "400.00", "Retorno Davi Roberto");
        criarConsulta(roberto.getId(), 4L, LocalDateTime.of(2026, 10, 1, 14, 0), "375.00", "Consulta recente Maria Roberto");

        // ADMIN acessa ficha do médico
        var resAdmin = mockMvc.perform(get("/medicos/historico/" + roberto.getId())
                        .with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Ficha do Médico")))
                .andExpect(content().string(containsString("Dr. Roberto Ficha")))
                .andExpect(content().string(containsString("R$ 375.00")))
                .andExpect(content().string(containsString("R$ 1150.00")))
                .andExpect(content().string(containsString("10:15")))
                .andExpect(content().string(containsString("14:20")))
                .andExpect(content().string(containsString("01/10/2026 14:00")))
                .andExpect(content().string(containsString("/pacientes/historico/3")))
                .andExpect(content().string(containsString("/pacientes/historico/4")))
                .andExpect(content().string(containsString("/valores/list?medicoId=" + roberto.getId())))
                .andExpect(content().string(containsString("/consultas/list?medicoId=" + roberto.getId())))
                .andExpect(content().string(containsString("/medicos/edit/" + roberto.getId())))
                .andReturn();

        FichaService.FichaMedico fichaAdmin = (FichaService.FichaMedico) resAdmin.getModelAndView()
                .getModel().get("ficha");
        assertEquals(0, fichaAdmin.valorVigenteConsulta().compareTo(new BigDecimal("375.00")));
        assertEquals(3, fichaAdmin.totalConsultas());
        assertEquals(0, fichaAdmin.faturamentoTotal().compareTo(new BigDecimal("1150.00")));
        assertEquals(2, fichaAdmin.totalAgendamentosPendentes());
        assertEquals(2L, fichaAdmin.horariosDisponiveis());
        assertEquals(2L, fichaAdmin.pacientesUnicosAtendidos());

        String htmlAdmin = resAdmin.getResponse().getContentAsString();
        assertTrue(htmlAdmin.indexOf("10:15") < htmlAdmin.indexOf("14:20"));
        assertTrue(htmlAdmin.indexOf("Consulta recente Maria Roberto") < htmlAdmin.indexOf("Primeira consulta Roberto"));

        // SECRETARIA acessa ficha do médico: vê editar cadastro, valores, lista filtrada e ações de agendamento
        mockMvc.perform(get("/medicos/historico/" + roberto.getId())
                        .with(user("secretaria").roles("SECRETARIA")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Dr. Roberto Ficha")))
                .andExpect(content().string(containsString("/medicos/edit/" + roberto.getId())))
                .andExpect(content().string(containsString("/valores/list?medicoId=" + roberto.getId())))
                .andExpect(content().string(containsString("/consultas/list?medicoId=" + roberto.getId())))
                .andExpect(content().string(containsString("Cancelar")));

        // MEDICO acessa /medicos/meu-historico -> redireciona para própria ficha
        var loginRoberto = mockMvc.perform(formLogin("/login").user("robertoficha").password("123"))
                .andExpect(authenticated().withUsername("robertoficha"))
                .andReturn();
        MockHttpSession sessaoRoberto = (MockHttpSession) loginRoberto.getRequest().getSession(false);

        mockMvc.perform(get("/medicos/meu-historico").session(sessaoRoberto))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/medicos/historico/" + roberto.getId()));

        mockMvc.perform(get("/medicos/historico/" + roberto.getId()).session(sessaoRoberto))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Minha Ficha")))
                .andExpect(content().string(containsString("Nova Disponibilidade")))
                .andExpect(content().string(containsString("R$ 375.00")))
                .andExpect(content().string(containsString("R$ 1150.00")))
                .andExpect(content().string(containsString("/pacientes/historico/3")))
                .andExpect(content().string(not(containsString("Editar Cadastro"))))
                .andExpect(content().string(not(containsString("Valores de Consulta"))));

        // MEDICO tentando ficha de outro médico ou inexistente -> 403 Forbidden
        mockMvc.perform(get("/medicos/historico/1").session(sessaoRoberto))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/medicos/historico/999999").session(sessaoRoberto))
                .andExpect(status().isForbidden());

        // PACIENTE tentando ficha de médico -> 403 Forbidden
        mockMvc.perform(get("/medicos/historico/" + roberto.getId()).with(user("paciente1").roles("PACIENTE")))
                .andExpect(status().isForbidden());

        // ADMIN e SECRETARIA acessando médico inexistente -> 404 Not Found
        mockMvc.perform(get("/medicos/historico/999999").with(user("admin").roles("ADMIN")))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/medicos/historico/999999").with(user("secretaria").roles("SECRETARIA")))
                .andExpect(status().isNotFound());

        // Navegação nas listagens usa "Ver Ficha" em vez de "Ver Histórico"
        mockMvc.perform(get("/pacientes/list").with(user("secretaria").roles("SECRETARIA")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Ver Ficha")))
                .andExpect(content().string(not(containsString("Ver Histórico"))));

        mockMvc.perform(get("/medicos/list").with(user("secretaria").roles("SECRETARIA")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Ver Ficha")))
                .andExpect(content().string(containsString("Novo Médico")))
                .andExpect(content().string(not(containsString("Ver Histórico"))));

        // SECRETARIA consegue cadastrar novo médico via POST /medicos/save
        mockMvc.perform(post("/medicos/save")
                        .with(user("secretaria").roles("SECRETARIA"))
                        .with(csrf())
                        .param("nome", "Dra. Helena Secretaria")
                        .param("cpf", "12121212121")
                        .param("crm", "445566")
                        .param("email", "helena.sec@medicina.com")
                        .param("telefone", "63994445566")
                        .param("usuario.login", "helenasec")
                        .param("usuario.password", "123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/medicos/list"));
    }

    @Test
    void testFichasEstadosVaziosPacienteEMedico() throws Exception {
        mockMvc.perform(post("/pacientes/save")
                        .with(user("secretaria").roles("SECRETARIA"))
                        .with(csrf())
                        .param("nome", "Paciente Sem Historico")
                        .param("cpf", "88899900011")
                        .param("email", "vazio.pac@email.com")
                        .param("telefone", "63992223344")
                        .param("convenio", "")
                        .param("usuario.login", "pacientevazio")
                        .param("usuario.password", "123"))
                .andExpect(status().is3xxRedirection());

        Paciente pacienteVazio = pacienteRepository.buscar("Paciente Sem Historico").stream().findFirst().orElseThrow();

        mockMvc.perform(get("/pacientes/historico/" + pacienteVazio.getId())
                        .with(user("pacientevazio").roles("PACIENTE")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("R$ 0.00")))
                .andExpect(content().string(containsString("—")))
                .andExpect(content().string(containsString("Nenhum agendamento pendente para este paciente no momento.")))
                .andExpect(content().string(containsString("Nenhuma consulta registrada para este paciente até o momento.")));

        mockMvc.perform(post("/medicos/save")
                        .with(user("secretaria").roles("SECRETARIA"))
                        .with(csrf())
                        .param("nome", "Dra. Sem Historico")
                        .param("cpf", "99900011122")
                        .param("crm", "112299")
                        .param("email", "vazio.med@medicina.com")
                        .param("telefone", "63993334455")
                        .param("usuario.login", "medicovazio")
                        .param("usuario.password", "123"))
                .andExpect(status().is3xxRedirection());

        Medico medicoVazio = medicoRepository.buscar("112299").stream().findFirst().orElseThrow();

        mockMvc.perform(get("/medicos/historico/" + medicoVazio.getId())
                        .with(user("medicovazio").roles("MEDICO")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("R$ 0.00")))
                .andExpect(content().string(containsString("R$ 250.00")))
                .andExpect(content().string(containsString("Nenhum agendamento pendente para este médico no momento.")))
                .andExpect(content().string(containsString("Nenhuma consulta registrada para este médico até o momento.")));
    }

    // --- TESTES DA ISSUE #10: CADASTRO DE PACIENTES E MÉDICOS RESTRITO A SECRETARIA ---

    @Test
    void testCadastroPacienteEMedicoRestritoApenasSecretaria() throws Exception {
        // Tela de login não exibe mais auto-cadastro de paciente
        mockMvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("Cadastrar novo paciente"))))
                .andExpect(content().string(not(containsString("/pacientes/form"))));

        // Anônimo é redirecionado para login em /pacientes/form, /pacientes/save, /medicos/form, /medicos/save
        mockMvc.perform(get("/pacientes/form").accept(MediaType.TEXT_HTML))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
        mockMvc.perform(post("/pacientes/save").accept(MediaType.TEXT_HTML).with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
        mockMvc.perform(get("/medicos/form").accept(MediaType.TEXT_HTML))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
        mockMvc.perform(post("/medicos/save").accept(MediaType.TEXT_HTML).with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));

        // ADMIN, MEDICO e PACIENTE recebem 403 em /pacientes/form, /pacientes/save, /medicos/form e /medicos/save
        for (var auth : java.util.List.of(
                user("admin").roles("ADMIN"),
                user("medico1").roles("MEDICO"),
                user("paciente1").roles("PACIENTE"))) {
            mockMvc.perform(get("/pacientes/form").with(auth)).andExpect(status().isForbidden());
            mockMvc.perform(post("/pacientes/save").with(auth).with(csrf())).andExpect(status().isForbidden());
            mockMvc.perform(get("/medicos/form").with(auth)).andExpect(status().isForbidden());
            mockMvc.perform(post("/medicos/save").with(auth).with(csrf())).andExpect(status().isForbidden());
        }

        // ADMIN não vê botões/menu "Novo Paciente" nem "Novo Médico", mas continua editando existentes
        mockMvc.perform(get("/pacientes/list").with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("Novo Paciente"))));
        mockMvc.perform(get("/medicos/list").with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("Novo Médico"))));
        mockMvc.perform(get("/pacientes/edit/3").with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk());
        mockMvc.perform(get("/medicos/edit/1").with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk());

        // ADMIN NÃO consegue burlar criação via /update sem id ou com id inexistente (404)
        mockMvc.perform(post("/pacientes/update")
                        .with(user("admin").roles("ADMIN"))
                        .with(csrf())
                        .param("nome", "Paciente Bypass")
                        .param("cpf", "12345678901")
                        .param("email", "bypass@email.com")
                        .param("telefone", "63991112222")
                        .param("usuario.login", "bypass.pac")
                        .param("usuario.password", "123"))
                .andExpect(status().isNotFound());
        mockMvc.perform(post("/medicos/update")
                        .with(user("admin").roles("ADMIN"))
                        .with(csrf())
                        .param("id", "999999")
                        .param("nome", "Dr. Bypass")
                        .param("cpf", "12345678902")
                        .param("crm", "112233")
                        .param("email", "bypass@med.com")
                        .param("telefone", "63991112223")
                        .param("usuario.login", "bypass.med")
                        .param("usuario.password", "123"))
                .andExpect(status().isNotFound());

        // SECRETARIA vê botões e acessa ambos os formulários de cadastro
        mockMvc.perform(get("/pacientes/list").with(user("secretaria").roles("SECRETARIA")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Novo Paciente")));
        mockMvc.perform(get("/medicos/list").with(user("secretaria").roles("SECRETARIA")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Novo Médico")));
        mockMvc.perform(get("/pacientes/form").with(user("secretaria").roles("SECRETARIA")))
                .andExpect(status().isOk());
        mockMvc.perform(get("/medicos/form").with(user("secretaria").roles("SECRETARIA")))
                .andExpect(status().isOk());
    }

    // --- TESTES DA ISSUE #11: CADASTRO, LISTAGEM E REGRAS DE EDIÇÃO DE SECRETÁRIAS ---

    @Test
    void testGestaoDeSecretariasPorAdminESecretariaEBloqueioEdicaoOutraSecretaria() throws Exception {
        // Seed inicial: secretária padrão já nasce vinculada a PessoaFisica
        mockMvc.perform(get("/secretarias/list").with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Secretária Ana Beatriz")))
                .andExpect(content().string(containsString("Nova Secretária")))
                .andExpect(content().string(containsString("Editar Secretária")));

        // ADMIN cadastra nova secretária -> consegue autenticar com ROLE_SECRETARIA
        mockMvc.perform(post("/secretarias/save")
                        .with(user("admin").roles("ADMIN"))
                        .with(csrf())
                        .param("nome", "Juliana Recepção")
                        .param("cpf", "11223344556")
                        .param("email", "juliana@consultoriovida.com.br")
                        .param("telefone", "63991223344")
                        .param("usuario.login", "juliana.sec")
                        .param("usuario.password", "123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/secretarias/list"))
                .andExpect(flash().attributeExists("mensagem"));

        mockMvc.perform(formLogin("/login").user("juliana.sec").password("123"))
                .andExpect(authenticated().withUsername("juliana.sec").withRoles("SECRETARIA"));

        // Busca na listagem de secretárias por nome e por CPF
        mockMvc.perform(get("/secretarias/list").param("busca", "Juliana").with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Juliana Recepção")))
                .andExpect(content().string(not(containsString("Secretária Ana Beatriz"))));

        mockMvc.perform(get("/secretarias/list").param("busca", "11223344556").with(user("secretaria").roles("SECRETARIA")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Juliana Recepção")))
                .andExpect(content().string(not(containsString("Secretária Ana Beatriz"))));

        // Validação no cadastro de secretária (dados inválidos, login duplicado e senha vazia)
        mockMvc.perform(post("/secretarias/save")
                        .with(user("secretaria").roles("SECRETARIA"))
                        .with(csrf())
                        .param("nome", "")
                        .param("cpf", "123")
                        .param("email", "invalido")
                        .param("telefone", "")
                        .param("usuario.login", "paciente1")
                        .param("usuario.password", ""))
                .andExpect(status().isOk())
                .andExpect(view().name("secretaria/form"))
                .andExpect(model().hasErrors())
                .andExpect(model().attributeHasFieldErrors("secretaria",
                        "nome", "cpf", "email", "telefone", "usuario.login", "usuario.password"));

        // SECRETARIA lista (sem botões de editar/excluir) e cadastra outra secretária
        mockMvc.perform(get("/secretarias/list").with(user("secretaria").roles("SECRETARIA")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Juliana Recepção")))
                .andExpect(content().string(containsString("Nova Secretária")))
                .andExpect(content().string(not(containsString("Editar Secretária"))))
                .andExpect(content().string(not(containsString("Excluir Secretária"))));

        mockMvc.perform(get("/secretarias/form").with(user("secretaria").roles("SECRETARIA")))
                .andExpect(status().isOk())
                .andExpect(view().name("secretaria/form"));

        mockMvc.perform(post("/secretarias/save")
                        .with(user("secretaria").roles("SECRETARIA"))
                        .with(csrf())
                        .param("nome", "Patrícia Atendimento")
                        .param("cpf", "22334455667")
                        .param("email", "patricia@consultoriovida.com.br")
                        .param("telefone", "63992334455")
                        .param("usuario.login", "patricia.sec")
                        .param("usuario.password", "123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/secretarias/list"));

        mockMvc.perform(formLogin("/login").user("patricia.sec").password("123"))
                .andExpect(authenticated().withUsername("patricia.sec").withRoles("SECRETARIA"));

        Secretaria patricia = secretariaRepository.buscar("Patrícia Atendimento").stream().findFirst().orElseThrow();

        // SECRETARIA NÃO pode editar, atualizar nem excluir outra secretária (403)
        mockMvc.perform(get("/secretarias/edit/" + patricia.getId()).with(user("secretaria").roles("SECRETARIA")))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/secretarias/update")
                        .with(user("secretaria").roles("SECRETARIA"))
                        .with(csrf())
                        .param("id", String.valueOf(patricia.getId()))
                        .param("nome", "Nome Alterado Indevido")
                        .param("cpf", "22334455667")
                        .param("email", "patricia@consultoriovida.com.br")
                        .param("telefone", "63992334455")
                        .param("usuario.login", "patricia.sec")
                        .param("usuario.password", ""))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/secretarias/remove/" + patricia.getId()).with(user("secretaria").roles("SECRETARIA")))
                .andExpect(status().isForbidden());

        // ADMIN edita e remove secretária com sucesso
        mockMvc.perform(get("/secretarias/edit/" + patricia.getId()).with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(view().name("secretaria/form"));

        mockMvc.perform(post("/secretarias/update")
                        .with(user("admin").roles("ADMIN"))
                        .with(csrf())
                        .param("id", String.valueOf(patricia.getId()))
                        .param("nome", "Patrícia Atualizada")
                        .param("cpf", "22334455667")
                        .param("email", "patricia.nova@consultoriovida.com.br")
                        .param("telefone", "63992334455")
                        .param("usuario.login", "patricia.sec")
                        .param("usuario.password", ""))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/secretarias/list"));

        assertEquals("Patrícia Atualizada", secretariaRepository.findById(patricia.getId()).orElseThrow().getNome());

        mockMvc.perform(get("/secretarias/remove/" + patricia.getId()).with(user("admin").roles("ADMIN")))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/secretarias/list"));
        assertTrue(secretariaRepository.findById(patricia.getId()).isEmpty());

        // PACIENTE e MEDICO recebem 403 em todas as rotas de /secretarias/**
        for (var auth : java.util.List.of(user("paciente1").roles("PACIENTE"), user("medico1").roles("MEDICO"))) {
            mockMvc.perform(get("/secretarias/list").with(auth)).andExpect(status().isForbidden());
            mockMvc.perform(get("/secretarias/form").with(auth)).andExpect(status().isForbidden());
            mockMvc.perform(post("/secretarias/save").with(auth).with(csrf())).andExpect(status().isForbidden());
            mockMvc.perform(get("/secretarias/edit/6").with(auth)).andExpect(status().isForbidden());
            mockMvc.perform(post("/secretarias/update").with(auth).with(csrf())).andExpect(status().isForbidden());
            mockMvc.perform(get("/secretarias/remove/6").with(auth)).andExpect(status().isForbidden());
        }
    }

    // --- TESTES DA ISSUE #12: EDIÇÃO DO PRÓPRIO PERFIL (PACIENTE, MEDICO E SECRETARIA) ---

    @Test
    void testEdicaoProprioPerfilPacienteMedicoESecretariaComTrocaDeLoginESenha() throws Exception {
        // Cria 3 contas dedicadas (paciente, médico e secretária) via SECRETARIA para não alterar logins do seed
        mockMvc.perform(post("/pacientes/save")
                        .with(user("secretaria").roles("SECRETARIA"))
                        .with(csrf())
                        .param("nome", "Paciente Perfil")
                        .param("cpf", "10120230344")
                        .param("email", "pac.perfil@email.com")
                        .param("telefone", "63991110001")
                        .param("convenio", "Unimed")
                        .param("usuario.login", "pacperfil")
                        .param("usuario.password", "123"))
                .andExpect(status().is3xxRedirection());

        Paciente pac = pacienteRepository.buscar("Paciente Perfil").stream().findFirst().orElseThrow();
        Long pacUsuarioId = pac.getUsuario().getId();

        mockMvc.perform(post("/medicos/save")
                        .with(user("secretaria").roles("SECRETARIA"))
                        .with(csrf())
                        .param("nome", "Dr. Medico Perfil")
                        .param("cpf", "20230340455")
                        .param("crm", "556677")
                        .param("email", "med.perfil@medicina.com")
                        .param("telefone", "63991110002")
                        .param("usuario.login", "medperfil")
                        .param("usuario.password", "123"))
                .andExpect(status().is3xxRedirection());

        Medico med = medicoRepository.buscar("556677").stream().findFirst().orElseThrow();

        mockMvc.perform(post("/secretarias/save")
                        .with(user("secretaria").roles("SECRETARIA"))
                        .with(csrf())
                        .param("nome", "Secretaria Perfil")
                        .param("cpf", "30340450566")
                        .param("email", "sec.perfil@consultoriovida.com.br")
                        .param("telefone", "63991110003")
                        .param("usuario.login", "secperfil")
                        .param("usuario.password", "123"))
                .andExpect(status().is3xxRedirection());

        Secretaria sec = secretariaRepository.buscar("Secretaria Perfil").stream().findFirst().orElseThrow();

        // 1. PACIENTE edita próprio perfil, troca login e senha e tenta manipular campos sensíveis (ignorados)
        var loginPac = mockMvc.perform(formLogin("/login").user("pacperfil").password("123"))
                .andExpect(authenticated().withUsername("pacperfil"))
                .andReturn();
        MockHttpSession sessaoPac = (MockHttpSession) loginPac.getRequest().getSession(false);

        mockMvc.perform(get("/usuario/dados").session(sessaoPac))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Editar Meu Perfil")))
                .andExpect(content().string(containsString("name=\"convenio\"")))
                .andExpect(content().string(not(containsString("name=\"crm\""))));

        mockMvc.perform(post("/usuario/dados")
                        .session(sessaoPac)
                        .with(csrf())
                        .param("id", "1")
                        .param("ativo", "false")
                        .param("perfis", "ADMIN")
                        .param("nome", "Paciente Perfil Atualizado")
                        .param("cpf", "10120230344")
                        .param("email", "pac.novo@email.com")
                        .param("telefone", "63991119991")
                        .param("convenio", "Bradesco Saúde")
                        .param("login", "pacperfil.novo")
                        .param("novaSenha", "nova123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/usuario/dados"))
                .andExpect(cookie().maxAge("remember-me", 0))
                .andExpect(flash().attributeExists("mensagem"));

        // Na mesma sessão (sem relogar), o novo login já está ativo e rotas autenticadas funcionam
        mockMvc.perform(get("/usuario/dados").session(sessaoPac))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("pacperfil.novo")))
                .andExpect(content().string(containsString("pac.novo@email.com")))
                .andExpect(content().string(containsString("Bradesco Saúde")));

        mockMvc.perform(get("/pacientes/meu-historico").session(sessaoPac))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/pacientes/historico/" + pac.getId()));

        // Garante preservação de ID, status ativo e perfis (sem escalação para ADMIN)
        transactionTemplate.executeWithoutResult(status -> {
            Usuario uPac = usuarioRepository.findById(pacUsuarioId).orElseThrow();
            assertEquals("pacperfil.novo", uPac.getLogin());
            assertTrue(uPac.isAtivo());
            assertEquals(1, uPac.getPerfis().size());
            assertEquals("PACIENTE", uPac.getPerfis().get(0).getNome());
        });

        mockMvc.perform(formLogin("/login").user("pacperfil.novo").password("nova123"))
                .andExpect(authenticated().withUsername("pacperfil.novo").withRoles("PACIENTE"));
        mockMvc.perform(formLogin("/login").user("pacperfil").password("123"))
                .andExpect(unauthenticated());

        // 2. MEDICO edita próprio perfil (incluindo CRM e login) mantendo a senha atual quando novaSenha fica vazia
        var loginMed = mockMvc.perform(formLogin("/login").user("medperfil").password("123"))
                .andExpect(authenticated().withUsername("medperfil"))
                .andReturn();
        MockHttpSession sessaoMed = (MockHttpSession) loginMed.getRequest().getSession(false);

        mockMvc.perform(get("/usuario/dados").session(sessaoMed))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("name=\"crm\"")))
                .andExpect(content().string(not(containsString("name=\"convenio\""))));

        // Validação: CRM vazio, e-mail inválido, CPF inválido, login duplicado e senha curta retornam erros preservando inputs
        mockMvc.perform(post("/usuario/dados")
                        .session(sessaoMed)
                        .with(csrf())
                        .param("nome", "A")
                        .param("cpf", "123")
                        .param("email", "invalido")
                        .param("telefone", "99")
                        .param("crm", "")
                        .param("login", "paciente1")
                        .param("novaSenha", "12"))
                .andExpect(status().isOk())
                .andExpect(view().name("usuario/dados"))
                .andExpect(model().hasErrors())
                .andExpect(model().attributeHasFieldErrors("perfilForm",
                        "nome", "cpf", "email", "telefone", "crm", "login", "novaSenha"))
                .andExpect(content().string(containsString("value=\"invalido\"")))
                .andExpect(content().string(containsString("value=\"123\"")))
                .andExpect(content().string(containsString("value=\"paciente1\"")));

        mockMvc.perform(post("/usuario/dados")
                        .session(sessaoMed)
                        .with(csrf())
                        .param("nome", "Dr. Medico Atualizado")
                        .param("cpf", "20230340455")
                        .param("email", "med.novo@medicina.com")
                        .param("telefone", "63991119992")
                        .param("crm", "778899")
                        .param("login", "medperfil.novo")
                        .param("novaSenha", ""))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/usuario/dados"));

        mockMvc.perform(get("/medicos/meu-historico").session(sessaoMed))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/medicos/historico/" + med.getId()));

        mockMvc.perform(formLogin("/login").user("medperfil.novo").password("123"))
                .andExpect(authenticated().withUsername("medperfil.novo").withRoles("MEDICO"));

        // 3. SECRETARIA edita próprio perfil (dados de PessoaFisica + login + senha)
        var loginSec = mockMvc.perform(formLogin("/login").user("secperfil").password("123"))
                .andExpect(authenticated().withUsername("secperfil"))
                .andReturn();
        MockHttpSession sessaoSec = (MockHttpSession) loginSec.getRequest().getSession(false);

        mockMvc.perform(get("/usuario/dados").session(sessaoSec))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Editar Meu Perfil")))
                .andExpect(content().string(not(containsString("name=\"convenio\""))))
                .andExpect(content().string(not(containsString("name=\"crm\""))));

        mockMvc.perform(post("/usuario/dados")
                        .session(sessaoSec)
                        .with(csrf())
                        .param("nome", "Secretaria Perfil Editada")
                        .param("cpf", "30340450566")
                        .param("email", "sec.nova@consultoriovida.com.br")
                        .param("telefone", "63991119993")
                        .param("login", "secperfil.novo")
                        .param("novaSenha", "sec999"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/usuario/dados"));

        mockMvc.perform(get("/usuario/dados").session(sessaoSec))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("secperfil.novo")))
                .andExpect(content().string(containsString("sec.nova@consultoriovida.com.br")));

        mockMvc.perform(formLogin("/login").user("secperfil.novo").password("sec999"))
                .andExpect(authenticated().withUsername("secperfil.novo").withRoles("SECRETARIA"));

        // 4. Matriz de isolamento contra edição de terceiros e comportamento do ADMIN
        for (var auth : java.util.List.of(user("paciente1").roles("PACIENTE"), user("medico1").roles("MEDICO"))) {
            mockMvc.perform(get("/pacientes/edit/3").with(auth)).andExpect(status().isForbidden());
            mockMvc.perform(post("/pacientes/update").with(auth).with(csrf())).andExpect(status().isForbidden());
            mockMvc.perform(get("/medicos/edit/1").with(auth)).andExpect(status().isForbidden());
            mockMvc.perform(post("/medicos/update").with(auth).with(csrf())).andExpect(status().isForbidden());
            mockMvc.perform(get("/secretarias/edit/" + sec.getId()).with(auth)).andExpect(status().isForbidden());
            mockMvc.perform(post("/secretarias/update").with(auth).with(csrf())).andExpect(status().isForbidden());
        }

        // SECRETARIA edita paciente e médico, mas recebe 403 tentando editar outra secretária
        mockMvc.perform(get("/pacientes/edit/" + pac.getId()).session(sessaoSec)).andExpect(status().isOk());
        mockMvc.perform(get("/medicos/edit/" + med.getId()).session(sessaoSec)).andExpect(status().isOk());
        mockMvc.perform(get("/secretarias/edit/6").session(sessaoSec)).andExpect(status().isForbidden());

        // ADMIN visualiza seus dados sem formulário pessoal e recebe 403 no POST /usuario/dados
        mockMvc.perform(get("/usuario/dados").with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("Editar Meu Perfil"))));
        mockMvc.perform(post("/usuario/dados").with(user("admin").roles("ADMIN")).with(csrf()))
                .andExpect(status().isForbidden());
    }

    // --- TESTES DO MODAL DE PAGAMENTO E VALIDAÇÃO DE VALOR NO AGENDAMENTO ---

    @Test
    void testAgendamentoExigeFormaPagamentoEValorExatoDaConsulta() throws Exception {
        LocalDate hoje = LocalDate.now();
        Agenda agendaHoje = agendaRepository.save(new Agenda(medicoRepository.medico(1L), hoje, LocalTime.of(20, 15)));
        String valorEsperado = valorVigenteAgenda(agendaHoje.getId()); // 280.00 para Dra. Laura

        // 1. /agendas/disponiveis exibe o valor vigente da consulta
        mockMvc.perform(get("/agendas/disponiveis").with(user("paciente1").roles("PACIENTE")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Valor da Consulta")))
                .andExpect(content().string(containsString("R$ " + valorEsperado)));

        // 2. /agendamentos/novo/{id} renderiza modal de pagamento com as 5 formas e valor da consulta
        mockMvc.perform(get("/agendamentos/novo/" + agendaHoje.getId()).with(user("paciente1").roles("PACIENTE")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("modalPagamentoAgendamento")))
                .andExpect(content().string(containsString("R$ " + valorEsperado)))
                .andExpect(content().string(containsString("PIX")))
                .andExpect(content().string(containsString("Cartão de Crédito")))
                .andExpect(content().string(containsString("Cartão de Débito")))
                .andExpect(content().string(containsString("Dinheiro")))
                .andExpect(content().string(containsString("Convênio")));

        // 3. Sem forma de pagamento -> bloqueado e agenda permanece DISPONIVEL
        mockMvc.perform(post("/agendamentos/agendar")
                        .with(user("paciente1").roles("PACIENTE"))
                        .with(csrf())
                        .param("agendaId", String.valueOf(agendaHoje.getId()))
                        .param("valorPago", valorEsperado))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/agendamentos/novo/" + agendaHoje.getId()))
                .andExpect(flash().attributeExists("erro"));
        assertEquals(StatusAgenda.DISPONIVEL, agendaRepository.findById(agendaHoje.getId()).orElseThrow().getStatus());

        // 4. Valor pago diferente (menor e maior) -> bloqueado para PACIENTE e para SECRETARIA
        mockMvc.perform(post("/agendamentos/agendar")
                        .with(user("paciente1").roles("PACIENTE"))
                        .with(csrf())
                        .param("agendaId", String.valueOf(agendaHoje.getId()))
                        .param("formaPagamento", "PIX")
                        .param("valorPago", "100.00"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/agendamentos/novo/" + agendaHoje.getId()))
                .andExpect(flash().attributeExists("erro"));

        mockMvc.perform(post("/agendamentos/agendar")
                        .with(user("secretaria").roles("SECRETARIA"))
                        .with(csrf())
                        .param("agendaId", String.valueOf(agendaHoje.getId()))
                        .param("pacienteId", "3")
                        .param("formaPagamento", "CARTAO_CREDITO")
                        .param("valorPago", "999.00"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/agendamentos/novo/" + agendaHoje.getId()))
                .andExpect(flash().attributeExists("erro"));
        assertEquals(StatusAgenda.DISPONIVEL, agendaRepository.findById(agendaHoje.getId()).orElseThrow().getStatus());

        // 5. Forma de pagamento válida + valor pago exato -> agenda com sucesso e salva pagamento
        mockMvc.perform(post("/agendamentos/agendar")
                        .with(user("paciente1").roles("PACIENTE"))
                        .with(csrf())
                        .param("agendaId", String.valueOf(agendaHoje.getId()))
                        .param("formaPagamento", "CARTAO_CREDITO")
                        .param("valorPago", valorEsperado))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/agendamentos/list"))
                .andExpect(flash().attributeExists("mensagem"));

        Agendamento agendado = agendamentoRepository.findAllByOrderByAgendaDataAscAgendaHorarioAsc().stream()
                .filter(ag -> ag.getAgenda().getId().equals(agendaHoje.getId()))
                .findFirst()
                .orElseThrow();
        assertEquals(FormaPagamento.CARTAO_CREDITO, agendado.getFormaPagamento());
        assertEquals(0, agendado.getValorPago().compareTo(new BigDecimal(valorEsperado)));

        // 6. Listagem de agendamentos e tela de confirmação exibem forma de pagamento e valor pago
        mockMvc.perform(get("/agendamentos/list").with(user("paciente1").roles("PACIENTE")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Cartão de Crédito")))
                .andExpect(content().string(containsString("R$ " + valorEsperado)));

        mockMvc.perform(get("/agendamentos/confirmar/" + agendado.getId()).with(user("secretaria").roles("SECRETARIA")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Cartão de Crédito")))
                .andExpect(content().string(containsString("R$ " + valorEsperado)))
                .andExpect(content().string(not(containsString("name=\"value\""))));

        // 7. Confirmação usa o valor já pago no agendamento (mesmo que alguém tente enviar value alterado)
        mockMvc.perform(post("/agendamentos/confirmar/" + agendado.getId())
                        .with(user("secretaria").roles("SECRETARIA"))
                        .with(csrf())
                        .param("value", "1.00")
                        .param("observation", "Presença confirmada sem re-digitar valor"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/agendamentos/list"))
                .andExpect(flash().attributeExists("mensagem"));

        Consulta consultaConfirmada = consultaRepository.consultaList().stream()
                .filter(c -> c.getAgendamento() != null && c.getAgendamento().getId().equals(agendado.getId()))
                .findFirst()
                .orElseThrow();
        assertEquals(0, consultaConfirmada.getValue().compareTo(new BigDecimal(valorEsperado)));
    }
}
