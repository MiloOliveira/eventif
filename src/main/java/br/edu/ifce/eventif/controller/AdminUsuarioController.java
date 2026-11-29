package br.edu.ifce.eventif.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import br.edu.ifce.eventif.service.UsuarioService;
import br.edu.ifce.eventif.service.exception.BusinessException;

@Controller
@RequestMapping("/admin/usuarios")
public class AdminUsuarioController {

    private final UsuarioService usuarioService;

    public AdminUsuarioController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    @GetMapping
    public String listar(Model model) {
        model.addAttribute("usuarios", usuarioService.listar());
        return "admin/usuarios";
    }

    @PostMapping("/{id}/tornar-organizador")
    public String tornarOrganizador(@PathVariable Long id, RedirectAttributes ra) {
        try {
            usuarioService.concederOrganizador(id);
            ra.addFlashAttribute("mensagemSucesso", "Organizador concedido");
        } catch (BusinessException e) {
            ra.addFlashAttribute("mensagemErro", e.getMessage());
        }
        return "redirect:/admin/usuarios";
    }

    @PostMapping("/{id}/retirar-organizador")
    public String retirarOrganizador(@PathVariable Long id, RedirectAttributes ra) {
        try {
            usuarioService.removerOrganizador(id);
            ra.addFlashAttribute("mensagemSucesso", "Organizador retirado");
        } catch (BusinessException e) {
            ra.addFlashAttribute("mensagemErro", e.getMessage());
        }
        return "redirect:/admin/usuarios";
    }
}