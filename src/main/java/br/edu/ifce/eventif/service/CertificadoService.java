// src/main/java/br/edu/ifce/eventif/service/CertificadoService.java
package br.edu.ifce.eventif.service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import br.edu.ifce.eventif.domain.entity.Atividade;
import br.edu.ifce.eventif.domain.entity.Evento;
import br.edu.ifce.eventif.domain.entity.Inscricao;
import br.edu.ifce.eventif.domain.entity.Usuario;
import br.edu.ifce.eventif.domain.enums.StatusEvento;
import br.edu.ifce.eventif.dto.AtividadeCertificadoDTO;
import br.edu.ifce.eventif.dto.CertificadoDTO;
import br.edu.ifce.eventif.repository.EventoRepository;
import br.edu.ifce.eventif.repository.InscricaoRepository;
import br.edu.ifce.eventif.repository.UsuarioRepository;

@Service
public class CertificadoService {

    private final InscricaoRepository inscricaoRepository;
    private final EventoRepository eventoRepository;
    private final UsuarioRepository usuarioRepository;

    public CertificadoService(InscricaoRepository inscricaoRepository,
                              EventoRepository eventoRepository,
                              UsuarioRepository usuarioRepository) {
        this.inscricaoRepository = inscricaoRepository;
        this.eventoRepository = eventoRepository;
        this.usuarioRepository = usuarioRepository;
    }

    @Transactional(readOnly = true)
    public CertificadoDTO gerar(Long eventoId, Long usuarioId) {
        Evento evento = eventoRepository.findById(eventoId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));

        if (evento.getStatus() != StatusEvento.ENCERRADO) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }

        List<Inscricao> comPresenca =
                inscricaoRepository.findByUsuarioIdAndAtividadeEventoIdAndPresenteTrue(usuarioId, eventoId);

        if (comPresenca.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }

        Usuario usuario = usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));

        List<AtividadeCertificadoDTO> atividades = new ArrayList<>(comPresenca.size());
        int cargaHorariaTotal = 0;
        for (Inscricao inscricao : comPresenca) {
            Atividade atividade = inscricao.getAtividade();
            AtividadeCertificadoDTO dto = new AtividadeCertificadoDTO(
                    atividade.getId(),
                    atividade.getTitulo(),
                    atividade.getTipo(),
                    atividade.getMinistrante(),
                    atividade.getCargaHoraria()
            );
            atividades.add(dto);
            if (atividade.getCargaHoraria() != null) {
                cargaHorariaTotal += atividade.getCargaHoraria();
            }
        }

        CertificadoDTO certificado = new CertificadoDTO();
        certificado.setNomeParticipante(usuario.getNome());
        certificado.setEmailParticipante(usuario.getEmail());
        certificado.setNomeEvento(evento.getTitulo());
        certificado.setLocalEvento(evento.getLocal());
        certificado.setDataInicio(evento.getDataInicio());
        certificado.setDataFim(evento.getDataFim());
        certificado.setAtividades(atividades);
        certificado.setCargaHorariaTotal(cargaHorariaTotal);
        certificado.setDataEmissao(LocalDate.now());

        return certificado;
    }
}