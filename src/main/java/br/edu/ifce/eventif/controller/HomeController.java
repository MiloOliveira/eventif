// src/main/java/br/edu/ifce/eventif/controller/HomeController.java
package br.edu.ifce.eventif.controller;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import br.edu.ifce.eventif.domain.entity.Evento;
import br.edu.ifce.eventif.service.CategoriaService;
import br.edu.ifce.eventif.service.EventoService;

@Controller
public class HomeController {

    private final EventoService eventoService;
    private final CategoriaService categoriaService;

    public HomeController(EventoService eventoService, CategoriaService categoriaService) {
        this.eventoService = eventoService;
        this.categoriaService = categoriaService;
    }

    @GetMapping("/")
    public String home(@RequestParam(required = false) Long categoriaId,
                       @RequestParam(defaultValue = "0") int page,
                       Model model) {
        Page<Evento> pagina = eventoService.listarPublicadosPaginado(
                categoriaId,
                PageRequest.of(page, 9, Sort.by("dataInicio").ascending())
        );
        model.addAttribute("pagina", pagina);
        model.addAttribute("categoriaId", categoriaId);
        model.addAttribute("categorias", categoriaService.listar());
        return "home";
    }
}