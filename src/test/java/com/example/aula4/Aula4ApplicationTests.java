package com.example.aula4;

import com.example.aula4.Model.Agenda;
import com.example.aula4.Model.Agendamento;
import com.example.aula4.Model.Consulta;
import com.example.aula4.Model.Perfil;
import com.example.aula4.Model.StatusAgenda;
import com.example.aula4.Model.StatusAgendamento;
import com.example.aula4.Model.Usuario;
import com.example.aula4.Model.ValorConsultaMedico;
import com.example.aula4.Repository.AgendaRepository;
import com.example.aula4.Repository.AgendamentoRepository;
import com.example.aula4.Repository.ConsultaRepository;
import com.example.aula4.Repository.PerfilRepository;
import com.example.aula4.Repository.UsuarioRepository;
import com.example.aula4.Repository.ValorConsultaMedicoRepository;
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

import java.time.LocalDate;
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

        mockMvc.perform(formLogin("/login").user("laura").password("123"))
                .andExpect(authenticated().withUsername("laura").withRoles("MEDICO"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/consultas/list"));

        mockMvc.perform(formLogin("/login").user("carlos").password("123"))
                .andExpect(authenticated().withUsername("carlos").withRoles("MEDICO"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/consultas/list"));

        mockMvc.perform(formLogin("/login").user("davi").password("123"))
                .andExpect(authenticated().withUsername("davi").withRoles("PACIENTE"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/consultas/list"));

        mockMvc.perform(formLogin("/login").user("maria").password("123"))
                .andExpect(authenticated().withUsername("maria").withRoles("PACIENTE"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/consultas/list"));
    }

    @Test
    void testLoginComSenhaInvalida() throws Exception {
        mockMvc.perform(formLogin("/login").user("davi").password("errada"))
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
    @WithMockUser(username = "davi", roles = "PACIENTE")
    void testLogout() throws Exception {
        mockMvc.perform(logout("/logout"))
                .andExpect(unauthenticated())
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?logout"));
    }

    // --- TESTES DE AUTORIZAÇÃO POR PERFIL (ADMIN, SECRETARIA, MEDICO, PACIENTE) ---

    @Test
    @WithMockUser(username = "davi", roles = "PACIENTE")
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
        mockMvc.perform(get("/medicos/historico/1"))
                .andExpect(status().isOk());

        // NÃO pode remover pacientes nem gerenciar médicos
        mockMvc.perform(get("/pacientes/remove/4"))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/medicos/form"))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/medicos/remove/2"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "laura", roles = "MEDICO")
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
    @WithMockUser(username = "davi", roles = "PACIENTE")
    void testHeaderExibeUsuarioAutenticado() throws Exception {
        mockMvc.perform(get("/consultas/list"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Olá,")))
                .andExpect(content().string(containsString("davi")));
    }

    @Test
    @WithMockUser(username = "davi", roles = "PACIENTE")
    void testUsuarioDadosExibeUsuarioEPessoaDoBanco() throws Exception {
        mockMvc.perform(get("/usuario/dados"))
                .andExpect(status().isOk())
                .andExpect(view().name("usuario/dados"))
                .andExpect(model().attributeExists("usuario"))
                .andExpect(content().string(containsString("davi")))
                .andExpect(content().string(containsString("PACIENTE")))
                .andExpect(content().string(containsString("davi@email.com")));
    }

    // --- TESTES DE ASSOCIAÇÃO PESSOA + USUARIO + PERFIL ---

    @Test
    void testCadastroPacienteCriaUsuarioComPerfilPacienteEAutenticaNoBanco() throws Exception {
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
                .andExpect(authenticated().withUsername("ana.paula").withRoles("PACIENTE"))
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
                        .param("usuario.login", "davi")
                        .param("usuario.password", "123456"))
                .andExpect(status().isOk())
                .andExpect(view().name("paciente/form"))
                .andExpect(model().hasErrors())
                .andExpect(model().attributeHasFieldErrors("paciente", "usuario.login"));
    }

    @Test
    void testCadastroMedicoCriaUsuarioComPerfilMedicoEAutenticaNoBanco() throws Exception {
        mockMvc.perform(post("/medicos/save")
                        .with(user("admin").roles("ADMIN"))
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
                        .param("usuario.login", "davi")
                        .param("usuario.password", ""))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/pacientes/list"));

        // Senha antiga continua funcionando normalmente
        mockMvc.perform(formLogin("/login").user("davi").password("123"))
                .andExpect(authenticated().withUsername("davi").withRoles("PACIENTE"));

        // Agora altera a senha na edição de outro paciente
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
                .andExpect(content().string(containsString("value=\"davi\"")))
                .andExpect(content().string(not(containsString("$2a$"))));

        mockMvc.perform(get("/pacientes/edit/4"))
                .andExpect(status().isOk())
                .andExpect(view().name("paciente/form"))
                .andExpect(content().string(containsString("value=\"maria\"")))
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
    @WithMockUser(username = "admin", roles = "ADMIN")
    void testMedicosForm() throws Exception {
        mockMvc.perform(get("/medicos/form"))
                .andExpect(status().isOk())
                .andExpect(view().name("medico/form"));
    }

    @Test
    @WithMockUser(username = "laura", roles = "MEDICO")
    void testMedicosHistorico() throws Exception {
        mockMvc.perform(get("/medicos/historico/1"))
                .andExpect(status().isOk())
                .andExpect(view().name("medico/historico"));
    }

    @Test
    @WithMockUser(username = "davi", roles = "PACIENTE")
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
    @WithMockUser(username = "admin", roles = "ADMIN")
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
    @WithMockUser(username = "admin", roles = "ADMIN")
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
                        .with(user("davi").roles("PACIENTE"))
                        .with(csrf())
                        .param("agendaId", String.valueOf(agenda.getId())))
                .andExpect(status().is3xxRedirection());

        Agendamento pendente = agendamentoRepository.findAllByOrderByAgendaDataAscAgendaHorarioAsc().stream()
                .filter(ag -> ag.getAgenda().getId().equals(agenda.getId()))
                .findFirst()
                .orElseThrow();

        // /consultas/form lista o agendamento pendente de HOJE
        mockMvc.perform(get("/consultas/form").with(user("secretaria").roles("SECRETARIA")))
                .andExpect(status().isOk())
                .andExpect(view().name("consulta/form"))
                .andExpect(content().string(containsString(hojeFormatado + " às 16:00")));

        // POST /consultas/save confirma presença, cria Consulta vinculada e marca Agendamento como REALIZADO
        mockMvc.perform(post("/consultas/save")
                        .with(user("secretaria").roles("SECRETARIA"))
                        .with(csrf())
                        .param("agendamentoId", String.valueOf(pendente.getId()))
                        .param("value", "310.00")
                        .param("observation", "Registrada via tela de consulta"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/consultas/list"))
                .andExpect(flash().attributeExists("mensagem"));

        assertEquals(StatusAgendamento.REALIZADO,
                agendamentoRepository.findById(pendente.getId()).orElseThrow().getStatus());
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
        mockMvc.perform(get("/agendas/form").with(user("davi").roles("PACIENTE")))
                .andExpect(status().isForbidden());

        // Médico cadastra disponibilidade com sucesso (status inicial DISPONIVEL)
        mockMvc.perform(post("/agendas/save")
                        .with(user("laura").roles("MEDICO"))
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
        mockMvc.perform(get("/agendas/disponiveis").with(user("davi").roles("PACIENTE")))
                .andExpect(status().isOk())
                .andExpect(view().name("agenda/disponiveis"))
                .andExpect(content().string(containsString(hojeFormatado)))
                .andExpect(content().string(containsString("11:00")));

        int consultasAntes = consultaRepository.consultaList().size();

        // 3. Paciente agenda o horário
        mockMvc.perform(post("/agendamentos/agendar")
                        .with(user("davi").roles("PACIENTE"))
                        .with(csrf())
                        .param("agendaId", String.valueOf(agenda.getId())))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/agendamentos/list"))
                .andExpect(flash().attributeExists("mensagem"));

        // Agenda passa para AGENDADO, nenhuma Consulta é criada ainda!
        Agenda agendaPosReserva = agendaRepository.findById(agenda.getId()).orElseThrow();
        assertEquals(StatusAgenda.AGENDADO, agendaPosReserva.getStatus());
        assertEquals(consultasAntes, consultaRepository.consultaList().size());

        // Horário reservado não aparece mais na listagem de disponíveis
        mockMvc.perform(get("/agendas/disponiveis").with(user("davi").roles("PACIENTE")))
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
                        .with(user("davi").roles("PACIENTE"))
                        .with(csrf()))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/agendamentos/confirmar/" + agendamento.getId())
                        .with(user("laura").roles("MEDICO"))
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
                        .with(user("davi").roles("PACIENTE"))
                        .with(csrf())
                        .param("agendaId", String.valueOf(agenda.getId())))
                .andExpect(status().is3xxRedirection());

        Agendamento primeiroAgendamento = agendamentoRepository.findAllByOrderByAgendaDataAscAgendaHorarioAsc().stream()
                .filter(ag -> ag.getAgenda().getId().equals(agenda.getId()))
                .findFirst()
                .orElseThrow();

        // Paciente cancela seu próprio agendamento
        mockMvc.perform(post("/agendamentos/cancelar/" + primeiroAgendamento.getId())
                        .with(user("davi").roles("PACIENTE"))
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
                        .param("pacienteId", "4"))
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
                        .with(user("davi").roles("PACIENTE"))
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
                        .with(user("davi").roles("PACIENTE")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Consulta de rotina")))
                .andExpect(content().string(not(containsString("Maria Oliveira"))));

        // MEDICO (Dra. Laura, id=1) vê apenas suas consultas e nunca as do Dr. Carlos, mesmo passando ?medicoId=2
        mockMvc.perform(get("/consultas/list")
                        .param("medicoId", "2")
                        .with(user("laura").roles("MEDICO")))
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
                        .with(user("davi").roles("PACIENTE")))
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
        mockMvc.perform(get("/valores/list").with(user("laura").roles("MEDICO")))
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
                        .with(user("davi").roles("PACIENTE"))
                        .with(csrf())
                        .param("agendaId", String.valueOf(agendaValor.getId())))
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
                        .with(user("davi").roles("PACIENTE"))
                        .with(csrf())
                        .param("agendaId", String.valueOf(agendaFutura.getId())))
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
                        .with(user("davi").roles("PACIENTE"))
                        .with(csrf())
                        .param("agendaId", String.valueOf(agendaPassada.getId())))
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
                        .with(user("laura").roles("MEDICO")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Dra. Laura")))
                .andExpect(content().string(containsString("Minha Agenda")))
                .andExpect(content().string(containsString("Meus Agendamentos")))
                .andExpect(content().string(containsString("Minhas Consultas")))
                .andExpect(content().string(not(containsString("Dr. Carlos Eduardo"))));

        // MEDICO (Dra. Laura, id=1) em /agendas/list passando ?medicoId=2 vê apenas os próprios horários
        mockMvc.perform(get("/agendas/list")
                        .param("medicoId", "2")
                        .with(user("laura").roles("MEDICO")))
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
                        .with(user("davi").roles("PACIENTE"))
                        .with(csrf())
                        .param("agendaId", String.valueOf(agendaOutroMedico.getId())))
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
        mockMvc.perform(get("/pacientes/historico/3").with(user("laura").roles("MEDICO")))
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
                        .param("pacienteId", "4"))
                .andExpect(status().is3xxRedirection());

        Agendamento agMariaComLaura = agendamentoRepository.findAllByOrderByAgendaDataAscAgendaHorarioAsc().stream()
                .filter(ag -> ag.getAgenda().getId().equals(agendaVinculo.getId()))
                .findFirst()
                .orElseThrow();

        // Com agendamento ativo, Dra. Laura acessa histórico de Maria Oliveira (sem ver consulta do Dr. Carlos)
        mockMvc.perform(get("/pacientes/historico/4").with(user("laura").roles("MEDICO")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Maria Oliveira")))
                .andExpect(content().string(not(containsString("Retorno pós-exames"))));

        // Isolamento em /agendamentos/list: PACIENTE (id=3) passando ?pacienteId=4 não vê agendamento da Maria Oliveira
        mockMvc.perform(get("/agendamentos/list")
                        .param("pacienteId", "4")
                        .with(user("davi").roles("PACIENTE")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Meus Agendamentos")))
                .andExpect(content().string(not(containsString("Maria Oliveira"))));

        // Isolamento em /agendamentos/list: MEDICO (id=1) passando ?medicoId=2 vê Maria (agendada consigo), mas não Dr. Carlos
        mockMvc.perform(get("/agendamentos/list")
                        .param("medicoId", "2")
                        .with(user("laura").roles("MEDICO")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Maria Oliveira")))
                .andExpect(content().string(not(containsString("Dr. Carlos Eduardo"))));

        // Ao cancelar o agendamento de Maria com Dra. Laura, Dra. Laura perde acesso ao histórico de Maria (403)
        mockMvc.perform(post("/agendamentos/cancelar/" + agMariaComLaura.getId())
                        .with(user("secretaria").roles("SECRETARIA"))
                        .with(csrf()))
                .andExpect(status().is3xxRedirection());

        mockMvc.perform(get("/pacientes/historico/4").with(user("laura").roles("MEDICO")))
                .andExpect(status().isForbidden());
    }
}
