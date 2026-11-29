package br.edu.ifce.eventif.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import br.edu.ifce.eventif.dto.CategoriaForm;
import br.edu.ifce.eventif.service.CategoriaService;
import br.edu.ifce.eventif.service.exception.BusinessException;
import jakarta.validation.Valid;

@Controller
@RequestMapping("/admin/categorias")
public class AdminCategoriaController {

    private final CategoriaService categoriaService;

    public AdminCategoriaController(CategoriaService categoriaService) {
        this.categoriaService = categoriaService;
    }

    @GetMapping
    public String listar(Model model) {
        model.addAttribute("categorias", categoriaService.listar());
        return "admin/categorias";
    }

    @GetMapping("/novo")
    public String novo(Model model) {
        model.addAttribute("categoriaForm", new CategoriaForm());
        model.addAttribute("editando", false);
        return "admin/categoria-form";
    }

    @PostMapping
    public String criar(@Valid @ModelAttribute("categoriaForm") CategoriaForm form,
                        BindingResult binding,
                        Model model,
                        RedirectAttributes redirect) {
        if (binding.hasErrors()) {
            model.addAttribute("editando", false);
            return "admin/categoria-form";
        }
        try {
            categoriaService.criar(form);
            redirect.addFlashAttribute("mensagemSucesso", "Categoria criada com sucesso.");
            return "redirect:/admin/categorias";
        } catch (BusinessException e) {
            binding.rejectValue("nome", "business", e.getMessage());
            model.addAttribute("editando", false);
            return "admin/categoria-form";
        }
    }

    @GetMapping("/{id}/editar")
    public String editar(@PathVariable Long id, Model model) {
        model.addAttribute("categoriaForm", categoriaService.paraForm(id));
        model.addAttribute("editando", true);
        model.addAttribute("categoriaId", id);
        return "admin/categoria-form";
    }

    @PostMapping("/{id}")
    public String atualizar(@PathVariable Long id,
                            @Valid @ModelAttribute("categoriaForm") CategoriaForm form,
                            BindingResult binding,
                            Model model,
                            RedirectAttributes redirect) {
        if (binding.hasErrors()) {
            model.addAttribute("editando", true);
            model.addAttribute("categoriaId", id);
            return "admin/categoria-form";
        }
        try {
            categoriaService.editar(id, form);
            redirect.addFlashAttribute("mensagemSucesso", "Categoria atualizada.");
            return "redirect:/admin/categorias";
        } catch (BusinessException e) {
            binding.rejectValue("nome", "business", e.getMessage());
            model.addAttribute("editando", true);
            model.addAttribute("categoriaId", id);
            return "admin/categoria-form";
        }
    }

    @PostMapping("/{id}/excluir")
    public String excluir(@PathVariable Long id, RedirectAttributes redirect) {
        try {
            categoriaService.excluir(id);
            redirect.addFlashAttribute("mensagemSucesso", "Categoria excluída.");
        } catch (BusinessException e) {
            redirect.addFlashAttribute("mensagemErro", e.getMessage());
        }
        return "redirect:/admin/categorias";
    }
     
}
