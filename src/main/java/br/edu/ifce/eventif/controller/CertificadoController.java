// src/main/java/br/edu/ifce/eventif/controller/CertificadoController.java
package br.edu.ifce.eventif.controller;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import br.edu.ifce.eventif.dto.CertificadoDTO;
import br.edu.ifce.eventif.security.UsuarioUserDetails;
import br.edu.ifce.eventif.service.CertificadoService;

@Controller
public class CertificadoController {

    private final CertificadoService certificadoService;

    public CertificadoController(CertificadoService certificadoService) {
        this.certificadoService = certificadoService;
    }

    @GetMapping("/certificados/{eventoId}")
    public String emitir(@PathVariable Long eventoId,
                         @AuthenticationPrincipal UsuarioUserDetails principal,
                         Model model) {
        Long usuarioId = principal.getUsuario().getId();
        CertificadoDTO certificado = certificadoService.gerar(eventoId, usuarioId);
        model.addAttribute("certificado", certificado);
        return "certificado";
    }
}