// src/main/java/br/edu/ifce/eventif/controller/PublicoEventoController.java
package br.edu.ifce.eventif.controller;

import java.util.List;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import br.edu.ifce.eventif.domain.entity.Evento;
import br.edu.ifce.eventif.dto.AtividadeDetalheDTO;
import br.edu.ifce.eventif.security.UsuarioUserDetails;
import br.edu.ifce.eventif.service.EventoService;
import br.edu.ifce.eventif.service.InscricaoService;

@Controller
public class PublicoEventoController {

    private final EventoService eventoService;
    private final InscricaoService inscricaoService;

    public PublicoEventoController(EventoService eventoService, InscricaoService inscricaoService) {
        this.eventoService = eventoService;
        this.inscricaoService = inscricaoService;
    }

    @GetMapping("/eventos/{id}")
    public String detalhe(@PathVariable Long id,
                          @AuthenticationPrincipal UsuarioUserDetails principal,
                          Model model) {
        Evento evento = eventoService.buscarPublicoPorId(id);

        Long usuarioLogadoId = (principal != null) ? principal.getUsuario().getId() : null;
        List<AtividadeDetalheDTO> atividades = inscricaoService.montarDetalhesDoEvento(id, usuarioLogadoId);

        model.addAttribute("evento", evento);
        model.addAttribute("atividades", atividades);
        return "evento/detalhe";
    }
}