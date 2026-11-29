package br.edu.ifce.eventif.service;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import static org.mockito.ArgumentMatchers.any;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;

import br.edu.ifce.eventif.domain.entity.Categoria;
import br.edu.ifce.eventif.dto.CategoriaForm;
import br.edu.ifce.eventif.repository.CategoriaRepository;
import br.edu.ifce.eventif.repository.EventoRepository;
import br.edu.ifce.eventif.service.exception.BusinessException;

@ExtendWith(MockitoExtension.class)
public class CategoriaServiceTest {

    @Mock
    private CategoriaRepository categoriaRepository;

    @Mock
    private EventoRepository eventoRepository;

    @InjectMocks
    private CategoriaService categoriaService;

    private CategoriaForm formComNome(String nome) {
        CategoriaForm form = new CategoriaForm();
        form.setNome(nome);
        return form;
    }

    @Test
    void criarComNomeDuplicadoLancaBusinessException() {
        CategoriaForm form = formComNome("Workshop");
        when(categoriaRepository.existsByNome("Workshop")).thenReturn(true);

        assertThrows(BusinessException.class, () -> categoriaService.criar(form));

        verify(categoriaRepository, never()).save(any());
    }

    @Test
    void criarCategoriaValidaSalvaComNome() {
        CategoriaForm form = formComNome("Workshop");
        when(categoriaRepository.existsByNome("Workshop")).thenReturn(false);

        categoriaService.criar(form);

        ArgumentCaptor<Categoria> captor = ArgumentCaptor.forClass(Categoria.class);
        verify(categoriaRepository).save(captor.capture());
        assertEquals("Workshop", captor.getValue().getNome());
    }

    @Test
    void excluirCategoriaComEventosLancaBusinessException() {
        when(categoriaRepository.findById(1L))
                .thenReturn(Optional.of(new Categoria("Workshop")));
        when(eventoRepository.countByCategoriaId(1L)).thenReturn(2L);

        assertThrows(BusinessException.class, () -> categoriaService.excluir(1L));

        verify(categoriaRepository, never()).delete(any());
    }
}