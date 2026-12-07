package com.example.aula4.Controller;

import com.example.aula4.Model.Agenda;
import com.example.aula4.Model.Medico;
import com.example.aula4.Model.StatusAgenda;
import com.example.aula4.Repository.MedicoRepository;
import com.example.aula4.Security.SegurancaService;
import com.example.aula4.Service.AgendaService;
import com.example.aula4.Service.AgendamentoService;
import com.example.aula4.Service.ValorConsultaMedicoService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.AccessDeniedException;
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
import java.util.Collections;
import java.util.List;

@Controller
@RequestMapping("/agendas")
public class AgendaController {

    private final AgendaService agendaService;
    private final AgendamentoService agendamentoService;
    private final ValorConsultaMedicoService valorConsultaMedicoService;
    private final MedicoRepository medicoRepository;
    private final SegurancaService segurancaService;

    public AgendaController(AgendaService agendaService,
                            AgendamentoService agendamentoService,
                            ValorConsultaMedicoService valorConsultaMedicoService,
                            MedicoRepository medicoRepository,
                            SegurancaService segurancaService) {
        this.agendaService = agendaService;
        this.agendamentoService = agendamentoService;
        this.valorConsultaMedicoService = valorConsultaMedicoService;
        this.medicoRepository = medicoRepository;
        this.segurancaService = segurancaService;
    }

    @GetMapping("/disponiveis")
    public String disponiveis(@RequestParam(name = "medicoId", required = false) Long medicoId,
                              @RequestParam(name = "data", required = false)
                              @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate data,
                              Authentication authentication,
                              Model model) {
        EscopoMedico escopo = resolverEscopoMedico(authentication, medicoId);
        List<Agenda> agendas = escopo.semVinculoMedico()
                ? Collections.emptyList()
                : agendaService.filtrar(escopo.medicoAlvoId(), data, StatusAgenda.DISPONIVEL);

        model.addAttribute("agendas", agendas);
        model.addAttribute("valoresVigentesPorMedico", valorConsultaMedicoService.mapearValoresVigentesPorMedico());
        model.addAttribute("valorPadraoFallback", ValorConsultaMedicoService.VALOR_PADRAO_FALLBACK);
        preencherFiltroMedico(model, escopo);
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
        EscopoMedico escopo = resolverEscopoMedico(authentication, medicoId);
        List<Agenda> agendas = escopo.semVinculoMedico()
                ? Collections.emptyList()
                : agendaService.filtrar(escopo.medicoAlvoId(), data, status);

        model.addAttribute("agendas", agendas);
        model.addAttribute("agendasRealizadasIds", agendamentoService.listarIdsAgendasRealizadas());
        preencherFiltroMedico(model, escopo);
        model.addAttribute("dataFiltro", data);
        model.addAttribute("statusFiltro", status);
        model.addAttribute("statusList", StatusAgenda.values());
        return "agenda/list";
    }

    @GetMapping("/form")
    public String form(Authentication authentication, Model model) {
        EscopoMedico escopo = resolverEscopoMedicoParaEscrita(authentication, null);
        model.addAttribute("medicos", medicoRepository.medicoList());
        model.addAttribute("medicoSelecionadoId", escopo.medicoAlvoId());
        model.addAttribute("somenteProprioMedico", escopo.somenteProprioMedico());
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
        EscopoMedico escopo = resolverEscopoMedicoParaEscrita(authentication, medicoId);

        try {
            agendaService.cadastrarDisponibilidade(escopo.medicoAlvoId(), data, horario);
            attributes.addFlashAttribute("mensagem", "Horário disponível cadastrado na agenda com sucesso.");
            return "redirect:/agendas/list";
        } catch (IllegalArgumentException ex) {
            model.addAttribute("erro", ex.getMessage());
            model.addAttribute("medicos", medicoRepository.medicoList());
            model.addAttribute("medicoSelecionadoId", escopo.medicoAlvoId());
            model.addAttribute("somenteProprioMedico", escopo.somenteProprioMedico());
            model.addAttribute("dataInformada", data);
            model.addAttribute("horarioInformado", horario);
            return "agenda/form";
        }
    }

    private EscopoMedico resolverEscopoMedico(Authentication authentication, Long medicoIdSolicitado) {
        if (segurancaService.ehMedicoComEscopoRestrito(authentication)) {
            Medico medicoLogado = segurancaService.obterMedicoLogado(authentication).orElse(null);
            if (medicoLogado == null) {
                return new EscopoMedico(null, true, true);
            }
            return new EscopoMedico(medicoLogado.getId(), true, false);
        }
        return new EscopoMedico(medicoIdSolicitado, false, false);
    }

    private EscopoMedico resolverEscopoMedicoParaEscrita(Authentication authentication, Long medicoIdSolicitado) {
        EscopoMedico escopo = resolverEscopoMedico(authentication, medicoIdSolicitado);
        if (escopo.semVinculoMedico()) {
            throw new AccessDeniedException("Sua conta médica não está vinculada a um cadastro de médico.");
        }
        return escopo;
    }

    private void preencherFiltroMedico(Model model, EscopoMedico escopo) {
        model.addAttribute("medicos", medicoRepository.medicoList());
        model.addAttribute("medicoFiltroId", escopo.medicoAlvoId());
        model.addAttribute("somenteProprioMedico", escopo.somenteProprioMedico());
    }

    private record EscopoMedico(Long medicoAlvoId, boolean somenteProprioMedico, boolean semVinculoMedico) {
    }
}
