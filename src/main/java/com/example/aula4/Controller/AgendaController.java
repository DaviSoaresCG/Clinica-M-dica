package com.example.aula4.Controller;

import com.example.aula4.Model.Medico;
import com.example.aula4.Model.StatusAgenda;
import com.example.aula4.Model.Usuario;
import com.example.aula4.Repository.MedicoRepository;
import com.example.aula4.Repository.UsuarioRepository;
import com.example.aula4.Service.AgendaService;
import com.example.aula4.Service.AgendamentoService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.time.LocalTime;

@Controller
@RequestMapping("/agendas")
public class AgendaController {

    private final AgendaService agendaService;
    private final AgendamentoService agendamentoService;
    private final MedicoRepository medicoRepository;
    private final UsuarioRepository usuarioRepository;

    public AgendaController(AgendaService agendaService,
                            AgendamentoService agendamentoService,
                            MedicoRepository medicoRepository,
                            UsuarioRepository usuarioRepository) {
        this.agendaService = agendaService;
        this.agendamentoService = agendamentoService;
        this.medicoRepository = medicoRepository;
        this.usuarioRepository = usuarioRepository;
    }

    @GetMapping("/disponiveis")
    public String disponiveis(@RequestParam(name = "medicoId", required = false) Long medicoId,
                              @RequestParam(name = "data", required = false)
                              @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate data,
                              Model model) {
        model.addAttribute("agendas", agendaService.filtrar(medicoId, data, StatusAgenda.DISPONIVEL));
        model.addAttribute("medicos", medicoRepository.medicoList());
        model.addAttribute("medicoFiltroId", medicoId);
        model.addAttribute("dataFiltro", data);
        return "agenda/disponiveis";
    }

    @GetMapping("/list")
    public String list(@RequestParam(name = "medicoId", required = false) Long medicoId,
                       @RequestParam(name = "data", required = false)
                       @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate data,
                       @RequestParam(name = "status", required = false) StatusAgenda status,
                       Authentication authentication,
                       Model model) {
        Medico medicoLogado = obterMedicoLogadoSeRestrito(authentication);
        Long medicoAlvoId = medicoLogado != null ? medicoLogado.getId() : medicoId;

        model.addAttribute("agendas", agendaService.filtrar(medicoAlvoId, data, status));
        model.addAttribute("agendasRealizadasIds", agendamentoService.listarIdsAgendasRealizadas());
        model.addAttribute("medicos", medicoRepository.medicoList());
        model.addAttribute("medicoFiltroId", medicoAlvoId);
        model.addAttribute("somenteProprioMedico", medicoLogado != null);
        model.addAttribute("dataFiltro", data);
        model.addAttribute("statusFiltro", status);
        model.addAttribute("statusList", StatusAgenda.values());
        return "agenda/list";
    }

    @GetMapping("/form")
    public String form(Authentication authentication, Model model) {
        Medico medicoLogado = obterMedicoLogadoSeRestrito(authentication);
        model.addAttribute("medicos", medicoRepository.medicoList());
        model.addAttribute("medicoSelecionadoId", medicoLogado != null ? medicoLogado.getId() : null);
        model.addAttribute("somenteProprioMedico", medicoLogado != null);
        return "agenda/form";
    }

    @PostMapping("/save")
    public String save(@RequestParam(name = "medicoId", required = false) Long medicoId,
                       @RequestParam(name = "data", required = false)
                       @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate data,
                       @RequestParam(name = "horario", required = false)
                       @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime horario,
                       Authentication authentication,
                       Model model,
                       RedirectAttributes attributes) {
        Medico medicoLogado = obterMedicoLogadoSeRestrito(authentication);
        Long medicoAlvoId = medicoLogado != null ? medicoLogado.getId() : medicoId;

        try {
            agendaService.cadastrarDisponibilidade(medicoAlvoId, data, horario);
            attributes.addFlashAttribute("mensagem", "Horário disponível cadastrado na agenda com sucesso.");
            return "redirect:/agendas/list";
        } catch (IllegalArgumentException ex) {
            model.addAttribute("erro", ex.getMessage());
            model.addAttribute("medicos", medicoRepository.medicoList());
            model.addAttribute("medicoSelecionadoId", medicoAlvoId);
            model.addAttribute("somenteProprioMedico", medicoLogado != null);
            model.addAttribute("dataInformada", data);
            model.addAttribute("horarioInformado", horario);
            return "agenda/form";
        }
    }

    private Medico obterMedicoLogadoSeRestrito(Authentication authentication) {
        if (authentication == null) {
            return null;
        }
        boolean ehAdminOuSecretaria = authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN") || a.getAuthority().equals("ROLE_SECRETARIA"));
        if (ehAdminOuSecretaria) {
            return null;
        }
        Usuario usuario = usuarioRepository.findByLogin(authentication.getName()).orElse(null);
        if (usuario != null && usuario.getPessoa() instanceof Medico medico) {
            return medico;
        }
        return null;
    }
}
