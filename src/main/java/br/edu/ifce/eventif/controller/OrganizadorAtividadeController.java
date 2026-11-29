package br.edu.ifce.eventif.controller;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import br.edu.ifce.eventif.domain.entity.Evento;
import br.edu.ifce.eventif.domain.enums.StatusEvento;
import br.edu.ifce.eventif.domain.enums.TipoAtividade;
import br.edu.ifce.eventif.dto.AtividadeForm;
import br.edu.ifce.eventif.security.UsuarioUserDetails;
import br.edu.ifce.eventif.service.AtividadeService;
import br.edu.ifce.eventif.service.exception.BusinessException;
import jakarta.validation.Valid;

@Controller
@RequestMapping("/organizador/eventos/{eventoId}/atividades")
public class OrganizadorAtividadeController {

    private final AtividadeService atividadeService;

    public OrganizadorAtividadeController(AtividadeService atividadeService) {
        this.atividadeService = atividadeService;
    }

    @GetMapping
    public String listar(@PathVariable Long eventoId,
                         @AuthenticationPrincipal UsuarioUserDetails principal,
                         Model model,
                         RedirectAttributes ra) {
        Long orgId = principal.getUsuario().getId();
        try {
            Evento evento = atividadeService.buscarEventoParaForm(eventoId, orgId);
            model.addAttribute("evento", evento);
            model.addAttribute("atividades",
                    atividadeService.listarDoEvento(eventoId, orgId));
            return "organizador/atividades";
        } catch (BusinessException e) {
            ra.addFlashAttribute("mensagemErro", e.getMessage());
            return "redirect:/organizador/eventos";
        }
    }

    @GetMapping("/novo")
    public String formNovo(@PathVariable Long eventoId,
                           @AuthenticationPrincipal UsuarioUserDetails principal,
                           Model model,
                           RedirectAttributes ra) {
        Long orgId = principal.getUsuario().getId();
        try {
            Evento evento = atividadeService.buscarEventoParaForm(eventoId, orgId);
            if (evento.getStatus() == StatusEvento.ENCERRADO
                    || evento.getStatus() == StatusEvento.CANCELADO) {
                ra.addFlashAttribute("mensagemErro",
                        "Evento não aceita novas atividades");
                return "redirect:/organizador/eventos/" + eventoId + "/atividades";
            }
            model.addAttribute("atividadeForm", new AtividadeForm());
            model.addAttribute("evento", evento);
            model.addAttribute("tipos", TipoAtividade.values());
            model.addAttribute("editando", false);
            return "organizador/atividade-form";
        } catch (BusinessException e) {
            ra.addFlashAttribute("mensagemErro", e.getMessage());
            return "redirect:/organizador/eventos";
        }
    }

    @PostMapping
    public String criar(@PathVariable Long eventoId,
                        @Valid @ModelAttribute("atividadeForm") AtividadeForm form,
                        BindingResult br,
                        @AuthenticationPrincipal UsuarioUserDetails principal,
                        Model model,
                        RedirectAttributes ra) {
        Long orgId = principal.getUsuario().getId();
        if (br.hasErrors()) {
            preencherModelForm(model, eventoId, orgId, false);
            return "organizador/atividade-form";
        }
        try {
            atividadeService.criar(form, eventoId, orgId);
            ra.addFlashAttribute("mensagemSucesso", "Atividade criada");
            return "redirect:/organizador/eventos/" + eventoId + "/atividades";
        } catch (BusinessException e) {
            br.reject("erro", e.getMessage());
            preencherModelForm(model, eventoId, orgId, false);
            return "organizador/atividade-form";
        }
    }

    @GetMapping("/{id}/editar")
    public String formEditar(@PathVariable Long eventoId,
                             @PathVariable Long id,
                             @AuthenticationPrincipal UsuarioUserDetails principal,
                             Model model,
                             RedirectAttributes ra) {
        Long orgId = principal.getUsuario().getId();
        try {
            AtividadeForm form = atividadeService.paraForm(id, eventoId, orgId);
            Evento evento = atividadeService.buscarEventoParaForm(eventoId, orgId);
            if (evento.getStatus() == StatusEvento.ENCERRADO
                    || evento.getStatus() == StatusEvento.CANCELADO) {
                ra.addFlashAttribute("mensagemErro",
                        "Evento não aceita edição de atividades");
                return "redirect:/organizador/eventos/" + eventoId + "/atividades";
            }
            model.addAttribute("atividadeForm", form);
            model.addAttribute("evento", evento);
            model.addAttribute("tipos", TipoAtividade.values());
            model.addAttribute("atividadeId", id);
            model.addAttribute("editando", true);
            return "organizador/atividade-form";
        } catch (BusinessException e) {
            ra.addFlashAttribute("mensagemErro", e.getMessage());
            return "redirect:/organizador/eventos/" + eventoId + "/atividades";
        }
    }

    @PostMapping("/{id}")
    public String editar(@PathVariable Long eventoId,
                         @PathVariable Long id,
                         @Valid @ModelAttribute("atividadeForm") AtividadeForm form,
                         BindingResult br,
                         @AuthenticationPrincipal UsuarioUserDetails principal,
                         Model model,
                         RedirectAttributes ra) {
        Long orgId = principal.getUsuario().getId();
        if (br.hasErrors()) {
            preencherModelForm(model, eventoId, orgId, true);
            model.addAttribute("atividadeId", id);
            return "organizador/atividade-form";
        }
        try {
            atividadeService.editar(id, eventoId, form, orgId);
            ra.addFlashAttribute("mensagemSucesso", "Atividade atualizada");
            return "redirect:/organizador/eventos/" + eventoId + "/atividades";
        } catch (BusinessException e) {
            ra.addFlashAttribute("mensagemErro", e.getMessage());
            return "redirect:/organizador/eventos/" + eventoId + "/atividades";
        }
    }

    @PostMapping("/{id}/excluir")
    public String excluir(@PathVariable Long eventoId,
                          @PathVariable Long id,
                          @AuthenticationPrincipal UsuarioUserDetails principal,
                          RedirectAttributes ra) {
        Long orgId = principal.getUsuario().getId();
        try {
            atividadeService.excluir(id, eventoId, orgId);
            ra.addFlashAttribute("mensagemSucesso", "Atividade excluída");
        } catch (BusinessException e) {
            ra.addFlashAttribute("mensagemErro", e.getMessage());
        }
        return "redirect:/organizador/eventos/" + eventoId + "/atividades";
    }

    private void preencherModelForm(Model model, Long eventoId,
                                    Long organizadorId, boolean editando) {
        try {
            Evento evento = atividadeService.buscarEventoParaForm(eventoId, organizadorId);
            model.addAttribute("evento", evento);
        } catch (BusinessException ignored) {
            // se o evento sumiu, o redirect no catch principal resolve
        }
        model.addAttribute("tipos", TipoAtividade.values());
        model.addAttribute("editando", editando);
    }
}