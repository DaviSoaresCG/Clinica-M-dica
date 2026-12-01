package com.example.aula4.Controller;

import com.example.aula4.Repository.MedicoRepository;
import com.example.aula4.Service.ValorConsultaMedicoService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;

@Controller
@RequestMapping("/valores")
public class ValorConsultaController {

    private final ValorConsultaMedicoService valorService;
    private final MedicoRepository medicoRepository;

    public ValorConsultaController(ValorConsultaMedicoService valorService,
                                   MedicoRepository medicoRepository) {
        this.valorService = valorService;
        this.medicoRepository = medicoRepository;
    }

    @GetMapping("/list")
    public String list(@RequestParam(name = "medicoId", required = false) Long medicoId, Model model) {
        model.addAttribute("medicos", medicoRepository.medicoList());
        model.addAttribute("valoresVigentes", valorService.listarVigentes());
        model.addAttribute("historicoValores", valorService.listarHistorico(medicoId));
        model.addAttribute("medicoFiltroId", medicoId);
        return "valor/list";
    }

    @PostMapping("/save")
    public String save(@RequestParam(name = "medicoId", required = false) Long medicoId,
                       @RequestParam(name = "valor", required = false) BigDecimal valor,
                       RedirectAttributes attributes) {
        try {
            valorService.cadastrarNovoValor(medicoId, valor);
            attributes.addFlashAttribute("mensagem",
                    "Novo valor vigente cadastrado com sucesso! A vigência anterior foi encerrada e o histórico preservado.");
        } catch (IllegalArgumentException ex) {
            attributes.addFlashAttribute("erro", ex.getMessage());
        }
        return medicoId != null ? "redirect:/valores/list?medicoId=" + medicoId : "redirect:/valores/list";
    }
}
