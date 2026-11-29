package br.edu.ifce.eventif.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.edu.ifce.eventif.domain.entity.Atividade;
import br.edu.ifce.eventif.domain.entity.Evento;
import br.edu.ifce.eventif.domain.enums.StatusEvento;
import br.edu.ifce.eventif.dto.AtividadeForm;
import br.edu.ifce.eventif.repository.AtividadeRepository;
import br.edu.ifce.eventif.repository.EventoRepository;
import br.edu.ifce.eventif.repository.InscricaoRepository;
import br.edu.ifce.eventif.service.exception.AcessoNegadoException;
import br.edu.ifce.eventif.service.exception.BusinessException;

@Service
public class AtividadeService {

    private final AtividadeRepository atividadeRepository;
    private final EventoRepository eventoRepository;
    private final InscricaoRepository inscricaoRepository;

    public AtividadeService(AtividadeRepository atividadeRepository,
                            EventoRepository eventoRepository,
                            InscricaoRepository inscricaoRepository) {
        this.atividadeRepository = atividadeRepository;
        this.eventoRepository = eventoRepository;
        this.inscricaoRepository = inscricaoRepository;
    }

    @Transactional(readOnly = true)
    public List<Atividade> listarDoEvento(Long eventoId, Long organizadorId) {
        Evento evento = eventoRepository.findById(eventoId)
                .orElseThrow(() -> new BusinessException("Evento não encontrado"));
        if (!evento.getOrganizador().getId().equals(organizadorId)) {
            throw new AcessoNegadoException(
                    "Você não tem permissão para acessar este evento");
        }
        return atividadeRepository.findByEventoIdOrderByInicioAsc(eventoId);
    }

    @Transactional(readOnly = true)
    public Evento buscarEventoParaForm(Long eventoId, Long organizadorId) {
        Evento evento = eventoRepository.findById(eventoId)
                .orElseThrow(() -> new BusinessException("Evento não encontrado"));
        if (!evento.getOrganizador().getId().equals(organizadorId)) {
            throw new AcessoNegadoException(
                    "Você não tem permissão para acessar este evento");
        }
        return evento;
    }

    @Transactional(readOnly = true)
    public Atividade buscarDoOrganizador(Long atividadeId, Long eventoId,
                                         Long organizadorId) {
        Atividade a = atividadeRepository.findById(atividadeId)
                .orElseThrow(() -> new BusinessException("Atividade não encontrada"));
        if (!a.getEvento().getId().equals(eventoId)) {
            throw new BusinessException(
                    "Atividade não pertence a este evento");
        }
        if (!a.getEvento().getOrganizador().getId().equals(organizadorId)) {
            throw new AcessoNegadoException(
                    "Você não tem permissão para acessar esta atividade");
        }
        return a;
    }

    @Transactional(readOnly = true)
    public AtividadeForm paraForm(Long atividadeId, Long eventoId,
                                  Long organizadorId) {
        Atividade a = buscarDoOrganizador(atividadeId, eventoId, organizadorId);
        AtividadeForm f = new AtividadeForm();
        f.setTitulo(a.getTitulo());
        f.setTipo(a.getTipo());
        f.setMinistrante(a.getMinistrante());
        f.setInicio(a.getInicio());
        f.setFim(a.getFim());
        f.setCargaHoraria(a.getCargaHoraria());
        f.setVagas(a.getVagas());
        return f;
    }

    @Transactional
    public void criar(AtividadeForm form, Long eventoId, Long organizadorId) {
        Evento evento = buscarEventoParaForm(eventoId, organizadorId);
        if (evento.getStatus() == StatusEvento.ENCERRADO
                || evento.getStatus() == StatusEvento.CANCELADO) {
            throw new BusinessException(
                    "Evento " + (evento.getStatus() == StatusEvento.ENCERRADO
                            ? "encerrado" : "cancelado")
                            + " não pode receber atividades");
        }
        validarIntervalo(form, evento);
        Atividade a = new Atividade();
        a.setTitulo(form.getTitulo().trim());
        a.setTipo(form.getTipo());
        a.setMinistrante(form.getMinistrante());
        a.setInicio(form.getInicio());
        a.setFim(form.getFim());
        a.setCargaHoraria(form.getCargaHoraria());
        a.setVagas(form.getVagas());
        a.setEvento(evento);
        atividadeRepository.save(a);
    }

    @Transactional
    public void editar(Long atividadeId, Long eventoId,
                       AtividadeForm form, Long organizadorId) {
        Atividade a = buscarDoOrganizador(atividadeId, eventoId, organizadorId);
        Evento evento = a.getEvento();
        if (evento.getStatus() == StatusEvento.ENCERRADO
                || evento.getStatus() == StatusEvento.CANCELADO) {
            throw new BusinessException(
                    "Evento " + (evento.getStatus() == StatusEvento.ENCERRADO
                            ? "encerrado" : "cancelado")
                            + " não pode ter atividades editadas");
        }
        validarIntervalo(form, evento);
        a.setTitulo(form.getTitulo().trim());
        a.setTipo(form.getTipo());
        a.setMinistrante(form.getMinistrante());
        a.setInicio(form.getInicio());
        a.setFim(form.getFim());
        a.setCargaHoraria(form.getCargaHoraria());
        a.setVagas(form.getVagas());
        atividadeRepository.save(a);
    }

    @Transactional
    public void excluir(Long atividadeId, Long eventoId, Long organizadorId) {
        Atividade a = buscarDoOrganizador(atividadeId, eventoId, organizadorId);
        Evento evento = a.getEvento();
        if (evento.getStatus() == StatusEvento.ENCERRADO
                || evento.getStatus() == StatusEvento.CANCELADO) {
            throw new BusinessException(
                    "Evento " + (evento.getStatus() == StatusEvento.ENCERRADO
                            ? "encerrado" : "cancelado")
                            + " não pode ter atividades excluídas");
        }
        long inscritos = inscricaoRepository.countByAtividadeId(atividadeId);
        if (inscritos > 0) {
            throw new BusinessException(
                    "Atividade tem " + inscritos
                            + " inscrição(ões) e não pode ser excluída");
        }
        atividadeRepository.delete(a);
    }

    private void validarIntervalo(AtividadeForm form, Evento evento) {
        if (form.getInicio() == null || form.getFim() == null) {
            return;
        }
        if (!form.getFim().isAfter(form.getInicio())) {
            throw new BusinessException(
                    "O fim da atividade deve ser posterior ao início");
        }
        if (form.getInicio().toLocalDate().isBefore(evento.getDataInicio())
                || form.getFim().toLocalDate().isAfter(evento.getDataFim())) {
            throw new BusinessException(
                    "A atividade deve estar dentro do período do evento ("
                            + evento.getDataInicio() + " a " + evento.getDataFim() + ")");
        }
    }
}