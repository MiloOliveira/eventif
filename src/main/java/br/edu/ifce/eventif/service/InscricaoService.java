// src/main/java/br/edu/ifce/eventif/service/InscricaoService.java
package br.edu.ifce.eventif.service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import br.edu.ifce.eventif.domain.entity.Atividade;
import br.edu.ifce.eventif.domain.entity.Evento;
import br.edu.ifce.eventif.domain.entity.Inscricao;
import br.edu.ifce.eventif.domain.entity.ListaEspera;
import br.edu.ifce.eventif.domain.entity.Usuario;
import br.edu.ifce.eventif.domain.enums.StatusEvento;
import br.edu.ifce.eventif.dto.AtividadeDetalheDTO;
import br.edu.ifce.eventif.dto.InscricaoPorEventoDTO;
import br.edu.ifce.eventif.dto.ListaEsperaDTO;
import br.edu.ifce.eventif.repository.AtividadeRepository;
import br.edu.ifce.eventif.repository.EventoRepository;
import br.edu.ifce.eventif.repository.InscricaoRepository;
import br.edu.ifce.eventif.repository.ListaEsperaRepository;
import br.edu.ifce.eventif.repository.UsuarioRepository;
import br.edu.ifce.eventif.service.exception.AcessoNegadoException;
import br.edu.ifce.eventif.service.exception.BusinessException;

@Service
public class InscricaoService {

    private final InscricaoRepository inscricaoRepository;
    private final AtividadeRepository atividadeRepository;
    private final EventoRepository eventoRepository;
    private final UsuarioRepository usuarioRepository;
    private final ListaEsperaRepository listaEsperaRepository;

    public InscricaoService(InscricaoRepository inscricaoRepository,
                            AtividadeRepository atividadeRepository,
                            EventoRepository eventoRepository,
                            UsuarioRepository usuarioRepository,
                            ListaEsperaRepository listaEsperaRepository) {
        this.inscricaoRepository = inscricaoRepository;
        this.atividadeRepository = atividadeRepository;
        this.eventoRepository = eventoRepository;
        this.usuarioRepository = usuarioRepository;
        this.listaEsperaRepository = listaEsperaRepository;
    }

    @Transactional(readOnly = true)
    public List<AtividadeDetalheDTO> montarDetalhesDoEvento(Long eventoId, Long usuarioLogadoIdOuNull) {
        List<Atividade> atividades = atividadeRepository.findByEventoIdOrderByInicioAsc(eventoId);

        Map<Long, Inscricao> inscricoesPorAtividade = new HashMap<>();
        if (usuarioLogadoIdOuNull != null) {
            List<Inscricao> inscricoesDoUsuario =
                    inscricaoRepository.findByUsuarioIdAndAtividadeEventoId(usuarioLogadoIdOuNull, eventoId);
            for (Inscricao inscricao : inscricoesDoUsuario) {
                if (inscricao.getAtividade() != null && inscricao.getAtividade().getId() != null) {
                    inscricoesPorAtividade.put(inscricao.getAtividade().getId(), inscricao);
                }
            }
        }

        LocalDateTime agora = LocalDateTime.now();
        List<AtividadeDetalheDTO> detalhes = new ArrayList<>(atividades.size());
        for (Atividade atividade : atividades) {
            AtividadeDetalheDTO dto = new AtividadeDetalheDTO();
            dto.setId(atividade.getId());
            dto.setTitulo(atividade.getTitulo());
            dto.setTipo(atividade.getTipo());
            dto.setMinistrante(atividade.getMinistrante());
            dto.setInicio(atividade.getInicio());
            dto.setFim(atividade.getFim());
            dto.setCargaHoraria(atividade.getCargaHoraria());
            dto.setVagas(atividade.getVagas());

            int ocupadas = (int) inscricaoRepository.countByAtividadeId(atividade.getId());
            dto.setVagasRestantes(Math.max(0, atividade.getVagas() - ocupadas));

            Inscricao inscricaoDoUsuario = inscricoesPorAtividade.get(atividade.getId());
            if (inscricaoDoUsuario != null) {
                dto.setJaInscrito(true);
                dto.setInscricaoId(inscricaoDoUsuario.getId());
                dto.setPodeCancelar(agora.isBefore(atividade.getInicio()));
            } else {
                dto.setJaInscrito(false);
                dto.setInscricaoId(null);
                dto.setPodeCancelar(false);
            }

            if (usuarioLogadoIdOuNull != null) {
                Optional<ListaEspera> minha = listaEsperaRepository
                        .findByUsuarioIdAndAtividadeId(usuarioLogadoIdOuNull, atividade.getId());
                if (minha.isPresent()) {
                    dto.setEmListaEspera(true);
                    List<ListaEspera> fila = listaEsperaRepository
                            .findByAtividadeIdOrderByDataHoraAsc(atividade.getId());
                    dto.setPosicaoListaEspera(fila.indexOf(minha.get()) + 1);
                } else {
                    dto.setEmListaEspera(false);
                    dto.setPosicaoListaEspera(null);
                }
            } else {
                dto.setEmListaEspera(false);
                dto.setPosicaoListaEspera(null);
            }

            detalhes.add(dto);
        }
        return detalhes;
    }

    @Transactional
    public boolean inscrever(Long eventoId, Long atividadeId, Long usuarioId) {
        Atividade atividade = atividadeRepository.findById(atividadeId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));

        if (!atividade.getEvento().getId().equals(eventoId)) {
            throw new BusinessException("Atividade não pertence a este evento");
        }

        if (atividade.getEvento().getStatus() != StatusEvento.PUBLICADO) {
            throw new BusinessException("Este evento não está aberto para inscrições");
        }

        if (inscricaoRepository.existsByUsuarioIdAndAtividadeId(usuarioId, atividadeId)) {
            throw new BusinessException("Você já está inscrito nesta atividade");
        }

        Usuario usuario = new Usuario();
        usuario.setId(usuarioId);

        validarSobreposicaoHoraria(usuario, atividade);

        long inscritos = inscricaoRepository.countByAtividadeId(atividadeId);
        if (inscritos >= atividade.getVagas()) {
            if (listaEsperaRepository.existsByUsuarioIdAndAtividadeId(
                    usuario.getId(), atividade.getId())) {
                throw new BusinessException(
                        "Você já está na lista de espera desta atividade");
            }
            ListaEspera le = new ListaEspera(
                    usuario, atividade, LocalDateTime.now());
            listaEsperaRepository.save(le);
            return false;
        }

        Inscricao inscricao = new Inscricao();
        inscricao.setDataHora(LocalDateTime.now());
        inscricao.setPresente(false);

        inscricao.setUsuario(usuario);

        inscricao.setAtividade(atividade);

        try {
            inscricaoRepository.save(inscricao);
        } catch (DataIntegrityViolationException ex) {
            throw new BusinessException("Você já está inscrito nesta atividade");
        }
        return true;
    }

    @Transactional
    public void cancelar(Long inscricaoId, Long usuarioId) {
        Inscricao inscricao = inscricaoRepository.findById(inscricaoId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));

        if (!inscricao.getUsuario().getId().equals(usuarioId)) {
            throw new AcessoNegadoException("Você não tem permissão para cancelar esta inscrição");
        }

        if (!LocalDateTime.now().isBefore(inscricao.getAtividade().getInicio())) {
            throw new BusinessException("Não é possível cancelar após o início da atividade");
        }

        Atividade atividade = inscricao.getAtividade();

        inscricaoRepository.delete(inscricao);

        promoverDaListaDeEspera(atividade);
    }

    @Transactional(readOnly = true)
    public List<Inscricao> listarPorAtividade(Long atividadeId) {
        return inscricaoRepository.findByAtividadeIdOrderByDataHoraAsc(atividadeId);
    }

    @Transactional
    public void atualizarPresencas(Long eventoId, Long atividadeId, Long organizadorId, List<Long> presentesIds) {
        Atividade atividade = atividadeRepository.findById(atividadeId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));

        if (!atividade.getEvento().getId().equals(eventoId)) {
            throw new BusinessException("Atividade não pertence a este evento");
        }

        if (!atividade.getEvento().getOrganizador().getId().equals(organizadorId)) {
            throw new AcessoNegadoException("Você não tem permissão para alterar esta atividade");
        }

        StatusEvento status = atividade.getEvento().getStatus();
        if (status == StatusEvento.ENCERRADO || status == StatusEvento.CANCELADO) {
            String rotulo = (status == StatusEvento.ENCERRADO) ? "encerrado" : "cancelado";
            throw new BusinessException("Evento " + rotulo + " não permite alteração de presença");
        }

        List<Long> idsPresentes = (presentesIds == null) ? List.of() : presentesIds;

        List<Inscricao> inscritos = inscricaoRepository.findByAtividadeIdOrderByDataHoraAsc(atividadeId);
        for (Inscricao inscricao : inscritos) {
            inscricao.setPresente(idsPresentes.contains(inscricao.getId()));
        }
        inscricaoRepository.saveAll(inscritos);
    }

    @Transactional(readOnly = true)
    public List<InscricaoPorEventoDTO> minhasInscricoes(Long usuarioId) {
        List<Inscricao> todas = inscricaoRepository.findByUsuarioIdOrderByDataHoraDesc(usuarioId);

        Map<Evento, List<Inscricao>> porEvento = new LinkedHashMap<>();
        for (Inscricao inscricao : todas) {
            Evento evento = inscricao.getAtividade().getEvento();
            porEvento.computeIfAbsent(evento, k -> new ArrayList<>()).add(inscricao);
        }

        List<InscricaoPorEventoDTO> dtos = new ArrayList<>(porEvento.size());
        for (Map.Entry<Evento, List<Inscricao>> entry : porEvento.entrySet()) {
            Evento evento = entry.getKey();
            List<Inscricao> inscricoes = entry.getValue();

            boolean temPresenca = inscricoes.stream().anyMatch(Inscricao::isPresente);
            boolean podeEmitirCertificado = evento.getStatus() == StatusEvento.ENCERRADO && temPresenca;

            int cargaTotal = inscricoes.stream()
                    .filter(Inscricao::isPresente)
                    .mapToInt(i -> i.getAtividade().getCargaHoraria() != null
                            ? i.getAtividade().getCargaHoraria()
                            : 0)
                    .sum();

            dtos.add(new InscricaoPorEventoDTO(evento, inscricoes, cargaTotal, podeEmitirCertificado));
        }
        return dtos;
    }

    @Transactional(readOnly = true)
    public List<ListaEsperaDTO> minhasListasEspera(Long usuarioId) {
        List<ListaEsperaDTO> resultado = new ArrayList<>();
        for (ListaEspera le : listaEsperaRepository
                .findByUsuarioIdOrderByDataHoraDesc(usuarioId)) {
            List<ListaEspera> fila = listaEsperaRepository
                    .findByAtividadeIdOrderByDataHoraAsc(le.getAtividade().getId());
            int posicao = fila.indexOf(le) + 1;
            ListaEsperaDTO dto = new ListaEsperaDTO();
            dto.setAtividadeId(le.getAtividade().getId());
            dto.setAtividadeTitulo(le.getAtividade().getTitulo());
            dto.setEventoId(le.getAtividade().getEvento().getId());
            dto.setEventoTitulo(le.getAtividade().getEvento().getTitulo());
            dto.setDataEntrada(le.getDataHora());
            dto.setPosicao(posicao);
            resultado.add(dto);
        }
        return resultado;
    }

    private Optional<Atividade> temSobreposicao(Usuario usuario, Atividade atividade) {
        List<Inscricao> inscricoesExistentes =
                inscricaoRepository.findByUsuarioId(usuario.getId());
        for (Inscricao existente : inscricoesExistentes) {
            Atividade a = existente.getAtividade();
            if (a.getInicio().isBefore(atividade.getFim())
                    && a.getFim().isAfter(atividade.getInicio())) {
                return Optional.of(a);
            }
        }
        return Optional.empty();
    }

    private void validarSobreposicaoHoraria(Usuario usuario, Atividade novaAtividade) {
        Optional<Atividade> conflitante = temSobreposicao(usuario, novaAtividade);
        if (conflitante.isPresent()) {
            throw new BusinessException(
                    "Você já tem inscrição em atividade com horário sobreposto: "
                            + conflitante.get().getTitulo());
        }
    }

    private void promoverDaListaDeEspera(Atividade atividade) {
        Evento evento = atividade.getEvento();
        if (evento.getStatus() == StatusEvento.ENCERRADO
                || evento.getStatus() == StatusEvento.CANCELADO) {
            return;
        }
        long inscritos = inscricaoRepository.countByAtividadeId(atividade.getId());
        if (inscritos >= atividade.getVagas()) {
            return;
        }
        List<ListaEspera> fila =
                listaEsperaRepository.findByAtividadeIdOrderByDataHoraAsc(atividade.getId());
        for (ListaEspera le : fila) {
            Usuario u = le.getUsuario();
            if (inscricaoRepository.existsByUsuarioIdAndAtividadeId(
                    u.getId(), atividade.getId())) {
                listaEsperaRepository.delete(le);
                continue;
            }
            if (temSobreposicao(u, atividade).isPresent()) {
                continue;
            }
            Inscricao nova = new Inscricao();
            nova.setUsuario(u);
            nova.setAtividade(atividade);
            nova.setDataHora(LocalDateTime.now());
            nova.setPresente(false);
            inscricaoRepository.save(nova);
            listaEsperaRepository.delete(le);
            return;
        }
    }
}