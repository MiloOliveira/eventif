// src/main/java/br/edu/ifce/eventif/controller/InscricaoController.java
package br.edu.ifce.eventif.controller;

import java.util.Collections;
import java.util.List;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import br.edu.ifce.eventif.dto.ListaEsperaDTO;
import br.edu.ifce.eventif.security.UsuarioUserDetails;
import br.edu.ifce.eventif.service.InscricaoService;
import br.edu.ifce.eventif.service.exception.BusinessException;

@Controller
public class InscricaoController {

    private final InscricaoService inscricaoService;

    public InscricaoController(InscricaoService inscricaoService) {
        this.inscricaoService = inscricaoService;
    }

    @PostMapping("/eventos/{eventoId}/atividades/{atividadeId}/inscricoes")
    public String inscrever(@PathVariable Long eventoId,
                            @PathVariable Long atividadeId,
                            @AuthenticationPrincipal UsuarioUserDetails principal,
                            RedirectAttributes ra) {
        try {
            boolean inscrito = inscricaoService.inscrever(eventoId, atividadeId, principal.getUsuario().getId());
            if (inscrito) {
                ra.addFlashAttribute("mensagemSucesso", "Inscrição realizada com sucesso");
            } else {
                ra.addFlashAttribute("mensagemSucesso",
                        "Atividade lotada. Você entrou na lista de espera.");
            }
        } catch (BusinessException e) {
            ra.addFlashAttribute("mensagemErro", e.getMessage());
        }
        return "redirect:/eventos/" + eventoId;
    }

    @PostMapping("/inscricoes/{id}/cancelar")
    public String cancelar(@PathVariable Long id,
                           @AuthenticationPrincipal UsuarioUserDetails principal,
                           RedirectAttributes ra) {
        try {
            inscricaoService.cancelar(id, principal.getUsuario().getId());
            ra.addFlashAttribute("mensagemSucesso", "Inscrição cancelada");
        } catch (BusinessException e) {
            ra.addFlashAttribute("mensagemErro", e.getMessage());
        }
        return "redirect:/";
    }

    @GetMapping("/minhas-inscricoes")
    public String minhasInscricoes(@AuthenticationPrincipal UsuarioUserDetails principal,
                                    Model model) {
        Long usuarioId = principal.getUsuario().getId();
        model.addAttribute("inscricoesPorEvento",
                inscricaoService.minhasInscricoes(usuarioId));
        List<ListaEsperaDTO> listas =
                inscricaoService.minhasListasEspera(usuarioId);
        model.addAttribute("listasEspera",
                listas != null ? listas : Collections.emptyList());
        return "minhas-inscricoes";
    }
}