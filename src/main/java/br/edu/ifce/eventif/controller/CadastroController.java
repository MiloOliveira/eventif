package br.edu.ifce.eventif.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import br.edu.ifce.eventif.dto.CadastroForm;
import br.edu.ifce.eventif.service.UsuarioService;
import br.edu.ifce.eventif.service.exception.BusinessException;
import jakarta.validation.Valid;

@Controller
public class CadastroController {

    private final UsuarioService usuarioService;

    public CadastroController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    @GetMapping("/cadastro")
    public String form(Model model) {
        model.addAttribute("cadastroForm", new CadastroForm());
        return "cadastro";
    }

    @PostMapping("/cadastro")
    public String cadastrar(@Valid @ModelAttribute("cadastroForm") CadastroForm form,
                            BindingResult br,
                            RedirectAttributes ra) {

        if (br.hasErrors()) {
            return "cadastro";
        }
        try {
            usuarioService.cadastrar(form);
            ra.addFlashAttribute("mensagemSucesso",
                    "Conta criada com sucesso. Faça login para continuar.");
            return "redirect:/login";
        } catch (BusinessException e) {
            br.rejectValue("email", "email.duplicado", e.getMessage());
            return "cadastro";
        }
    }
}