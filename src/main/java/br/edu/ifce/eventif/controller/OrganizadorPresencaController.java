// src/main/java/br/edu/ifce/eventif/controller/OrganizadorPresencaController.java
package br.edu.ifce.eventif.controller;

import java.util.List;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import br.edu.ifce.eventif.domain.entity.Atividade;
import br.edu.ifce.eventif.domain.entity.Evento;
import br.edu.ifce.eventif.domain.entity.Inscricao;
import br.edu.ifce.eventif.security.UsuarioUserDetails;
import br.edu.ifce.eventif.service.AtividadeService;
import br.edu.ifce.eventif.service.EventoService;
import br.edu.ifce.eventif.service.InscricaoService;
import br.edu.ifce.eventif.service.exception.BusinessException;

@Controller
public class OrganizadorPresencaController {

    private final EventoService eventoService;
    private final AtividadeService atividadeService;
    private final InscricaoService inscricaoService;

    public OrganizadorPresencaController(EventoService eventoService,
                                         AtividadeService atividadeService,
                                         InscricaoService inscricaoService) {
        this.eventoService = eventoService;
        this.atividadeService = atividadeService;
        this.inscricaoService = inscricaoService;
    }

    @GetMapping("/organizador/eventos/{eventoId}/atividades/{atividadeId}/inscritos")
    public String listarInscritos(@PathVariable Long eventoId,
                                  @PathVariable Long atividadeId,
                                  @AuthenticationPrincipal UsuarioUserDetails principal,
                                  Model model) {
        Long organizadorId = principal.getUsuario().getId();

        Evento evento = eventoService.buscarDoOrganizador(eventoId, organizadorId);
        Atividade atividade = atividadeService.buscarDoOrganizador(atividadeId, eventoId, organizadorId);
        List<Inscricao> inscritos = inscricaoService.listarPorAtividade(atividadeId);

        model.addAttribute("evento", evento);
        model.addAttribute("atividade", atividade);
        model.addAttribute("inscritos", inscritos);
        return "organizador/inscritos";
    }

    @PostMapping("/organizador/eventos/{eventoId}/atividades/{atividadeId}/presencas")
    public String atualizarPresencas(@PathVariable Long eventoId,
                                     @PathVariable Long atividadeId,
                                     @RequestParam(required = false) List<Long> presentes,
                                     @AuthenticationPrincipal UsuarioUserDetails principal,
                                     RedirectAttributes ra) {
        String redirect = "redirect:/organizador/eventos/" + eventoId + "/atividades/" + atividadeId + "/inscritos";
        try {
            inscricaoService.atualizarPresencas(eventoId, atividadeId, principal.getUsuario().getId(), presentes);
            ra.addFlashAttribute("mensagemSucesso", "Presenças atualizadas");
        } catch (BusinessException e) {
            ra.addFlashAttribute("mensagemErro", e.getMessage());
        }
        return redirect;
    }
}