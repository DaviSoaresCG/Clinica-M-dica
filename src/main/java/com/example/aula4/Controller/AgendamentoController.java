package com.example.aula4.Controller;

import com.example.aula4.Model.Agenda;
import com.example.aula4.Model.Agendamento;
import com.example.aula4.Model.FormaPagamento;
import com.example.aula4.Model.Medico;
import com.example.aula4.Model.Paciente;
import com.example.aula4.Model.StatusAgenda;
import com.example.aula4.Model.StatusAgendamento;
import com.example.aula4.Model.Usuario;
import com.example.aula4.Repository.MedicoRepository;
import com.example.aula4.Repository.PacienteRepository;
import com.example.aula4.Security.SegurancaService;
import com.example.aula4.Service.AgendaService;
import com.example.aula4.Service.AgendamentoService;
import com.example.aula4.Service.ValorConsultaMedicoService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.List;

@Controller
@RequestMapping("/agendamentos")
public class AgendamentoController {

    private final AgendamentoService agendamentoService;
    private final AgendaService agendaService;
    private final ValorConsultaMedicoService valorConsultaMedicoService;
    private final PacienteRepository pacienteRepository;
    private final MedicoRepository medicoRepository;
    private final SegurancaService segurancaService;

    public AgendamentoController(AgendamentoService agendamentoService,
                                 AgendaService agendaService,
                                 ValorConsultaMedicoService valorConsultaMedicoService,
                                 PacienteRepository pacienteRepository,
                                 MedicoRepository medicoRepository,
                                 SegurancaService segurancaService) {
        this.agendamentoService = agendamentoService;
        this.agendaService = agendaService;
        this.valorConsultaMedicoService = valorConsultaMedicoService;
        this.pacienteRepository = pacienteRepository;
        this.medicoRepository = medicoRepository;
        this.segurancaService = segurancaService;
    }

    @GetMapping("/list")
    public String list(@RequestParam(name = "medicoId", required = false) Long medicoId,
                       @RequestParam(name = "pacienteId", required = false) Long pacienteId,
                       @RequestParam(name = "data", required = false)
                       @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate data,
                       @RequestParam(name = "status", required = false) StatusAgendamento status,
                       Authentication authentication,
                       Model model) {
        List<Agendamento> agendamentos;
        boolean ehGestao = ehAdminOuSecretaria(authentication);
        boolean podeFiltrarMedico = true;

        if (ehGestao) {
            agendamentos = agendamentoService.filtrar(medicoId, pacienteId, data, status);
            model.addAttribute("pacientes", pacienteRepository.pacienteList());
        } else {
            Usuario usuario = buscarUsuarioLogado(authentication);
            if (usuario != null && usuario.getPessoa() instanceof Paciente paciente) {
                agendamentos = agendamentoService.filtrar(medicoId, paciente.getId(), data, status);
            } else if (usuario != null && usuario.getPessoa() instanceof Medico medico) {
                podeFiltrarMedico = false;
                agendamentos = agendamentoService.filtrar(medico.getId(), null, data, status);
            } else {
                agendamentos = Collections.emptyList();
            }
        }

        model.addAttribute("agendamentos", agendamentos);
        model.addAttribute("medicos", medicoRepository.medicoList());
        model.addAttribute("medicoFiltroId", medicoId);
        model.addAttribute("pacienteFiltroId", pacienteId);
        model.addAttribute("dataFiltro", data);
        model.addAttribute("statusFiltro", status);
        model.addAttribute("statusList", StatusAgendamento.values());
        model.addAttribute("podeFiltrarPaciente", ehGestao);
        model.addAttribute("podeFiltrarMedico", podeFiltrarMedico);
        return "agendamento/list";
    }

    @GetMapping("/novo/{agendaId}")
    public String novo(@PathVariable("agendaId") Long agendaId,
                       Authentication authentication,
                       Model model,
                       RedirectAttributes attributes) {
        Agenda agenda = agendaService.buscarPorId(agendaId).orElse(null);
        if (agenda == null || agenda.getStatus() != StatusAgenda.DISPONIVEL) {
            attributes.addFlashAttribute("erro", "Este horário não está disponível para agendamento.");
            return "redirect:/agendas/disponiveis";
        }

        BigDecimal valorConsulta = valorConsultaMedicoService.obterValorVigente(agenda.getMedico().getId())
                .setScale(2, RoundingMode.HALF_UP);
        model.addAttribute("agenda", agenda);
        model.addAttribute("valorConsulta", valorConsulta);
        model.addAttribute("formasPagamento", FormaPagamento.values());
        if (ehAdminOuSecretaria(authentication)) {
            model.addAttribute("pacientes", pacienteRepository.pacienteList());
            model.addAttribute("selecionarPaciente", true);
        } else {
            Usuario usuario = buscarUsuarioLogado(authentication);
            if (usuario == null || !(usuario.getPessoa() instanceof Paciente paciente)) {
                attributes.addFlashAttribute("erro", "Sua conta não está vinculada a um cadastro de paciente.");
                return "redirect:/agendas/disponiveis";
            }
            model.addAttribute("pacienteLogado", paciente);
            model.addAttribute("selecionarPaciente", false);
        }

        return "agendamento/form";
    }

    @PostMapping("/agendar")
    public String agendar(@RequestParam(name = "agendaId", required = false) Long agendaId,
                          @RequestParam(name = "pacienteId", required = false) Long pacienteId,
                          @RequestParam(name = "formaPagamento", required = false) FormaPagamento formaPagamento,
                          @RequestParam(name = "valorPago", required = false) BigDecimal valorPago,
                          Authentication authentication,
                          RedirectAttributes attributes) {
        Long pacienteAlvoId = pacienteId;
        if (!ehAdminOuSecretaria(authentication)) {
            Usuario usuario = buscarUsuarioLogado(authentication);
            if (usuario == null || !(usuario.getPessoa() instanceof Paciente paciente)) {
                attributes.addFlashAttribute("erro", "Sua conta não está vinculada a um cadastro de paciente.");
                return "redirect:/agendas/disponiveis";
            }
            pacienteAlvoId = paciente.getId();
        }

        try {
            agendamentoService.agendar(agendaId, pacienteAlvoId, formaPagamento, valorPago);
            attributes.addFlashAttribute("mensagem",
                    "Agendamento realizado com sucesso! A consulta será registrada após confirmação de presença na clínica.");
            return "redirect:/agendamentos/list";
        } catch (IllegalStateException ex) {
            attributes.addFlashAttribute("erro", ex.getMessage());
            return "redirect:/agendas/disponiveis";
        } catch (IllegalArgumentException ex) {
            attributes.addFlashAttribute("erro", ex.getMessage());
            return agendaId != null
                    ? "redirect:/agendamentos/novo/" + agendaId
                    : "redirect:/agendas/disponiveis";
        }
    }

    @GetMapping("/confirmar/{id}")
    public String confirmarForm(@PathVariable("id") Long id,
                                Model model,
                                RedirectAttributes attributes) {
        Agendamento agendamento = agendamentoService.buscarPorId(id).orElse(null);
        if (agendamento == null) {
            attributes.addFlashAttribute("erro", "Agendamento não encontrado.");
            return "redirect:/agendamentos/list";
        }
        if (agendamento.getStatus() != StatusAgendamento.AGENDADO) {
            attributes.addFlashAttribute("erro", "Somente agendamentos com status AGENDADO podem ter presença confirmada.");
            return "redirect:/agendamentos/list";
        }
        if (!agendamento.isDiaDoAgendamento()) {
            String dataAgendada = agendamento.getAgenda().getData().format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
            attributes.addFlashAttribute("erro",
                    "A confirmação de presença só pode ser realizada no dia do agendamento (" + dataAgendada + ").");
            return "redirect:/agendamentos/list";
        }

        BigDecimal valorPadrao = agendamento.getValorPago() != null
                ? agendamento.getValorPago()
                : valorConsultaMedicoService.obterValorVigente(agendamento.getAgenda().getMedico().getId());
        model.addAttribute("agendamento", agendamento);
        model.addAttribute("valorPadrao", valorPadrao);
        return "agendamento/confirmar";
    }

    @PostMapping("/confirmar/{id}")
    public String confirmar(@PathVariable("id") Long id,
                            @RequestParam(name = "value", required = false) BigDecimal value,
                            @RequestParam(name = "observation", required = false) String observation,
                            RedirectAttributes attributes) {
        try {
            agendamentoService.confirmarPresenca(id, value, observation);
            attributes.addFlashAttribute("mensagem", "Presença confirmada e consulta registrada com sucesso!");
        } catch (IllegalArgumentException | IllegalStateException ex) {
            attributes.addFlashAttribute("erro", ex.getMessage());
        }
        return "redirect:/agendamentos/list";
    }

    @PostMapping("/cancelar/{id}")
    public String cancelar(@PathVariable("id") Long id,
                           Authentication authentication,
                           RedirectAttributes attributes) {
        boolean podeCancelarQualquer = ehAdminOuSecretaria(authentication);
        Usuario usuario = buscarUsuarioLogado(authentication);
        try {
            agendamentoService.cancelar(id, usuario, podeCancelarQualquer);
            attributes.addFlashAttribute("mensagem",
                    "Agendamento cancelado com sucesso! O horário voltou a ficar disponível na agenda.");
        } catch (IllegalArgumentException | IllegalStateException ex) {
            attributes.addFlashAttribute("erro", ex.getMessage());
        }
        return "redirect:/agendamentos/list";
    }

    private boolean ehAdminOuSecretaria(Authentication authentication) {
        return segurancaService.ehAdminOuSecretaria(authentication);
    }

    private Usuario buscarUsuarioLogado(Authentication authentication) {
        return segurancaService.obterUsuarioLogado(authentication).orElse(null);
    }
}
