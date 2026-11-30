package br.edu.ifce.eventif.service;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import br.edu.ifce.eventif.domain.entity.Categoria;
import br.edu.ifce.eventif.domain.entity.Evento;
import br.edu.ifce.eventif.domain.entity.Usuario;
import br.edu.ifce.eventif.domain.enums.StatusEvento;
import br.edu.ifce.eventif.dto.EventoForm;
import br.edu.ifce.eventif.repository.CategoriaRepository;
import br.edu.ifce.eventif.repository.EventoRepository;
import br.edu.ifce.eventif.service.exception.AcessoNegadoException;
import br.edu.ifce.eventif.service.exception.BusinessException;
import jakarta.persistence.EntityManager;

@Service
public class EventoService {

    private final EventoRepository eventoRepository;
    private final CategoriaRepository categoriaRepository;
    private final EntityManager entityManager;

    public EventoService(EventoRepository eventoRepository,
                         CategoriaRepository categoriaRepository,
                         EntityManager entityManager) {
        this.eventoRepository = eventoRepository;
        this.categoriaRepository = categoriaRepository;
        this.entityManager = entityManager;
    }

    @Transactional(readOnly = true)
    public List<Evento> listarDoOrganizador(Long organizadorId,
                                            boolean incluirCancelados) {
        if (incluirCancelados) {
            return eventoRepository
                    .findByOrganizadorIdOrderByDataInicioDesc(organizadorId);
        }
        return eventoRepository
                .findByOrganizadorIdAndStatusNotOrderByDataInicioDesc(
                        organizadorId, StatusEvento.CANCELADO);
    }

    @Transactional(readOnly = true)
    public Evento buscarDoOrganizador(Long id, Long organizadorId) {
        Evento e = eventoRepository.findById(id)
                .orElseThrow(() -> new BusinessException("Evento não encontrado"));
        if (!e.getOrganizador().getId().equals(organizadorId)) {
            throw new AcessoNegadoException(
                    "Você não tem permissão para acessar este evento");
        }
        return e;
    }

    @Transactional(readOnly = true)
    public EventoForm paraForm(Long id, Long organizadorId) {
        Evento e = buscarDoOrganizador(id, organizadorId);
        if (e.getStatus() == StatusEvento.ENCERRADO) {
            throw new BusinessException("Evento encerrado não pode ser editado");
        }
        EventoForm f = new EventoForm();
        f.setTitulo(e.getTitulo());
        f.setDescricao(e.getDescricao());
        f.setLocal(e.getLocal());
        f.setDataInicio(e.getDataInicio());
        f.setDataFim(e.getDataFim());
        f.setCategoriaId(e.getCategoria().getId());
        return f;
    }

    @Transactional
    public void criar(EventoForm form, Long organizadorId) {
        validarDatas(form);
        Categoria cat = categoriaRepository.findById(form.getCategoriaId())
                .orElseThrow(() -> new BusinessException("Categoria não encontrada"));
        Usuario org = entityManager.getReference(Usuario.class, organizadorId);
        Evento e = new Evento();
        e.setTitulo(form.getTitulo().trim());
        e.setDescricao(form.getDescricao());
        e.setLocal(form.getLocal());
        e.setDataInicio(form.getDataInicio());
        e.setDataFim(form.getDataFim());
        e.setStatus(StatusEvento.RASCUNHO);
        e.setOrganizador(org);
        e.setCategoria(cat);
        eventoRepository.save(e);
    }

    @Transactional
    public void editar(Long id, EventoForm form, Long organizadorId) {
        Evento e = buscarDoOrganizador(id, organizadorId);
        if (e.getStatus() == StatusEvento.ENCERRADO) {
            throw new BusinessException("Evento encerrado não pode ser editado");
        }
        validarDatas(form);
        Categoria cat = categoriaRepository.findById(form.getCategoriaId())
                .orElseThrow(() -> new BusinessException("Categoria não encontrada"));
        e.setTitulo(form.getTitulo().trim());
        e.setDescricao(form.getDescricao());
        e.setLocal(form.getLocal());
        e.setDataInicio(form.getDataInicio());
        e.setDataFim(form.getDataFim());
        e.setCategoria(cat);
        eventoRepository.save(e);
    }

    @Transactional
    public void publicar(Long id, Long organizadorId) {
        Evento e = buscarDoOrganizador(id, organizadorId);
        if (e.getStatus() != StatusEvento.RASCUNHO) {
            throw new BusinessException(
                    "Apenas eventos em RASCUNHO podem ser publicados");
        }
        e.setStatus(StatusEvento.PUBLICADO);
        eventoRepository.save(e);
    }

    @Transactional
    public void encerrar(Long id, Long organizadorId) {
        Evento e = buscarDoOrganizador(id, organizadorId);
        if (e.getStatus() != StatusEvento.PUBLICADO) {
            throw new BusinessException(
                    "Apenas eventos PUBLICADOS podem ser encerrados");
        }
        e.setStatus(StatusEvento.ENCERRADO);
        eventoRepository.save(e);
    }

    @Transactional
    public void excluir(Long id, Long organizadorId) {
        Evento e = buscarDoOrganizador(id, organizadorId);
        if (e.getStatus() == StatusEvento.ENCERRADO) {
            throw new BusinessException(
                    "Evento encerrado não pode ser excluído");
        }
        if (e.getStatus() == StatusEvento.CANCELADO) {
            // já está cancelado, idempotente
            return;
        }
        if (e.getStatus() == StatusEvento.RASCUNHO) {
            // Hard delete: nunca foi publicado, sem risco de órfãos
            eventoRepository.delete(e);
            return;
        }
        // PUBLICADO → soft delete (preserva atividades e inscrições)
        e.setStatus(StatusEvento.CANCELADO);
        eventoRepository.save(e);
    }

    private void validarDatas(EventoForm form) {
        if (form.getDataInicio() == null || form.getDataFim() == null) {
            return;
        }
        if (form.getDataFim().isBefore(form.getDataInicio())) {
            throw new BusinessException(
                    "A data de fim deve ser igual ou posterior à data de início");
        }
    }
        @Transactional(readOnly = true)
    public Page<Evento> listarPublicadosPaginado(Long categoriaId, Pageable pageable) {
        if (categoriaId == null) {
            return eventoRepository.findByStatus(StatusEvento.PUBLICADO, pageable);
        }
        return eventoRepository.findByStatusAndCategoriaId(StatusEvento.PUBLICADO, categoriaId, pageable);
    }

    @Transactional(readOnly = true)
    public Evento buscarPublicoPorId(Long id) {
        Evento evento = eventoRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (evento.getStatus() == StatusEvento.RASCUNHO
                || evento.getStatus() == StatusEvento.CANCELADO) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        return evento;
    }
}