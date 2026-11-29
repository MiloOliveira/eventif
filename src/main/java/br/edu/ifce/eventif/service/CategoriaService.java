package br.edu.ifce.eventif.service;

import java.util.List;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.edu.ifce.eventif.domain.entity.Categoria;
import br.edu.ifce.eventif.dto.CategoriaForm;
import br.edu.ifce.eventif.repository.CategoriaRepository;
import br.edu.ifce.eventif.repository.EventoRepository;
import br.edu.ifce.eventif.service.exception.BusinessException;

@Service
public class CategoriaService {

    private final CategoriaRepository categoriaRepository;
    private final EventoRepository eventoRepository;

    public CategoriaService(CategoriaRepository categoriaRepository,
                            EventoRepository eventoRepository) {
        this.categoriaRepository = categoriaRepository;
        this.eventoRepository = eventoRepository;
    }

    @Transactional(readOnly = true)
    public List<Categoria> listar() {
        return categoriaRepository.findAll(Sort.by("nome"));
    }

    @Transactional(readOnly = true)
    public Categoria buscar(Long id) {
        return categoriaRepository.findById(id)
                .orElseThrow(() -> new BusinessException("Categoria não encontrada"));
    }

    @Transactional(readOnly = true)
    public CategoriaForm paraForm(Long id) {
        Categoria c = buscar(id);
        CategoriaForm f = new CategoriaForm();
        f.setNome(c.getNome());
        return f;
    }

    @Transactional
    public void criar(CategoriaForm form) {
        String nome = form.getNome().trim();
        if (categoriaRepository.existsByNome(nome)) {
            throw new BusinessException("Já existe categoria com este nome");
        }
        categoriaRepository.save(new Categoria(nome));
    }

    @Transactional
    public void editar(Long id, CategoriaForm form) {
        Categoria c = buscar(id);
        String nome = form.getNome().trim();
        if (!c.getNome().equals(nome) && categoriaRepository.existsByNome(nome)) {
            throw new BusinessException("Já existe categoria com este nome");
        }
        c.setNome(nome);
        categoriaRepository.save(c);
    }

    @Transactional
    public void excluir(Long id) {
        Categoria c = buscar(id);
        long qtd = eventoRepository.countByCategoriaId(id);
        if (qtd > 0) {
            throw new BusinessException(
                    "Categoria tem " + qtd + " evento(s) e não pode ser excluída");
        }
        categoriaRepository.delete(c);
    }
}