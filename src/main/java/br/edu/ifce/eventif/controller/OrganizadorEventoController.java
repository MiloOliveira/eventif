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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import br.edu.ifce.eventif.dto.EventoForm;
import br.edu.ifce.eventif.security.UsuarioUserDetails;
import br.edu.ifce.eventif.service.CategoriaService;
import br.edu.ifce.eventif.service.EventoService;
import br.edu.ifce.eventif.service.UsuarioService;
import br.edu.ifce.eventif.service.exception.BusinessException;
import jakarta.validation.Valid;

@Controller
@RequestMapping("/organizador/eventos")
public class OrganizadorEventoController {

    private final EventoService eventoService;
    private final CategoriaService categoriaService;
    private final UsuarioService usuarioService;

    public OrganizadorEventoController(EventoService eventoService,
                                       CategoriaService categoriaService,
                                       UsuarioService usuarioService) {
        this.eventoService = eventoService;
        this.categoriaService = categoriaService;
        this.usuarioService = usuarioService;
    }

    @GetMapping
    public String listar(
            @RequestParam(name = "incluirCancelados", defaultValue = "false")
            boolean incluirCancelados,
            @AuthenticationPrincipal UsuarioUserDetails principal,
            Model model) {
        model.addAttribute("eventos",
                eventoService.listarDoOrganizador(
                        principal.getUsuario().getId(), incluirCancelados));
        model.addAttribute("incluirCancelados", incluirCancelados);
        return "organizador/eventos";
    }

    @GetMapping("/novo")
    public String formNovo(Model model) {
        model.addAttribute("eventoForm", new EventoForm());
        model.addAttribute("categorias", categoriaService.listar());
        model.addAttribute("editando", false);
        return "organizador/evento-form";
    }

    @PostMapping
    public String criar(@Valid @ModelAttribute("eventoForm") EventoForm form,
                        BindingResult br,
                        @AuthenticationPrincipal UsuarioUserDetails principal,
                        Model model,
                        RedirectAttributes ra) {
        if (br.hasErrors()) {
            model.addAttribute("categorias", categoriaService.listar());
            model.addAttribute("editando", false);
            return "organizador/evento-form";
        }
        try {
            eventoService.criar(form, principal.getUsuario().getId());
            ra.addFlashAttribute("mensagemSucesso", "Evento criado em rascunho");
            return "redirect:/organizador/eventos";
        } catch (BusinessException e) {
            br.reject("erro", e.getMessage());
            model.addAttribute("categorias", categoriaService.listar());
            model.addAttribute("editando", false);
            return "organizador/evento-form";
        }
    }

    @GetMapping("/{id}/editar")
    public String formEditar(@PathVariable Long id,
                             @AuthenticationPrincipal UsuarioUserDetails principal,
                             Model model,
                             RedirectAttributes ra) {
        try {
            EventoForm form = eventoService.paraForm(id, principal.getUsuario().getId());
            model.addAttribute("eventoForm", form);
            model.addAttribute("categorias", categoriaService.listar());
            model.addAttribute("eventoId", id);
            model.addAttribute("editando", true);
            return "organizador/evento-form";
        } catch (BusinessException e) {
            ra.addFlashAttribute("mensagemErro", e.getMessage());
            return "redirect:/organizador/eventos";
        }
    }

    @PostMapping("/{id}")
    public String editar(@PathVariable Long id,
                         @Valid @ModelAttribute("eventoForm") EventoForm form,
                         BindingResult br,
                         @AuthenticationPrincipal UsuarioUserDetails principal,
                         Model model,
                         RedirectAttributes ra) {
        if (br.hasErrors()) {
            model.addAttribute("eventoId", id);
            model.addAttribute("categorias", categoriaService.listar());
            model.addAttribute("editando", true);
            return "organizador/evento-form";
        }
        try {
            eventoService.editar(id, form, principal.getUsuario().getId());
            ra.addFlashAttribute("mensagemSucesso", "Evento atualizado");
            return "redirect:/organizador/eventos";
        } catch (BusinessException e) {
            ra.addFlashAttribute("mensagemErro", e.getMessage());
            return "redirect:/organizador/eventos";
        }
    }

    @PostMapping("/{id}/publicar")
    public String publicar(@PathVariable Long id,
                           @AuthenticationPrincipal UsuarioUserDetails principal,
                           RedirectAttributes ra) {
        try {
            eventoService.publicar(id, principal.getUsuario().getId());
            ra.addFlashAttribute("mensagemSucesso", "Evento publicado");
        } catch (BusinessException e) {
            ra.addFlashAttribute("mensagemErro", e.getMessage());
        }
        return "redirect:/organizador/eventos";
    }

    @PostMapping("/{id}/encerrar")
    public String encerrar(@PathVariable Long id,
                           @AuthenticationPrincipal UsuarioUserDetails principal,
                           RedirectAttributes ra) {
        try {
            eventoService.encerrar(id, principal.getUsuario().getId());
            ra.addFlashAttribute("mensagemSucesso", "Evento encerrado");
        } catch (BusinessException e) {
            ra.addFlashAttribute("mensagemErro", e.getMessage());
        }
        return "redirect:/organizador/eventos";
    }

    @PostMapping("/{id}/excluir")
    public String excluir(@PathVariable Long id,
                          @AuthenticationPrincipal UsuarioUserDetails principal,
                          RedirectAttributes ra) {
        try {
            eventoService.excluir(id, principal.getUsuario().getId());
            ra.addFlashAttribute("mensagemSucesso", "Evento excluído");
        } catch (BusinessException e) {
            ra.addFlashAttribute("mensagemErro", e.getMessage());
        }
        return "redirect:/organizador/eventos";
    }
}