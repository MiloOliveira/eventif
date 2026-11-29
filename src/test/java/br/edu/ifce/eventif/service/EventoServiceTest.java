package br.edu.ifce.eventif.service;

import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import static org.mockito.ArgumentMatchers.any;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;

import br.edu.ifce.eventif.domain.entity.Categoria;
import br.edu.ifce.eventif.domain.entity.Evento;
import br.edu.ifce.eventif.domain.entity.Usuario;
import br.edu.ifce.eventif.domain.enums.StatusEvento;
import br.edu.ifce.eventif.dto.EventoForm;
import br.edu.ifce.eventif.repository.CategoriaRepository;
import br.edu.ifce.eventif.repository.EventoRepository;
import br.edu.ifce.eventif.service.exception.AcessoNegadoException;
import br.edu.ifce.eventif.service.exception.BusinessException;

@ExtendWith(MockitoExtension.class)
class EventoServiceTest {

    @Mock
    private EventoRepository eventoRepository;

    @Mock
    private CategoriaRepository categoriaRepository;

    @InjectMocks
    private EventoService eventoService;

    private Usuario usuarioComId(Long id) {
        Usuario u = new Usuario("User " + id, "user" + id + "@teste.com", "hash");
        u.setId(id);
        u.setAtivo(true);
        return u;
    }

    private Evento eventoComStatus(Long id, StatusEvento status, Long organizadorId) {
        Evento e = new Evento();
        e.setId(id);
        e.setTitulo("Evento teste");
        e.setDataInicio(LocalDate.of(2026, 12, 1));
        e.setDataFim(LocalDate.of(2026, 12, 3));
        e.setStatus(status);
        e.setOrganizador(usuarioComId(organizadorId));
        e.setCategoria(new Categoria("Workshop"));
        return e;
    }

    private EventoForm formValido() {
        EventoForm f = new EventoForm();
        f.setTitulo("Evento teste");
        f.setDescricao("Descrição");
        f.setLocal("Auditório");
        f.setDataInicio(LocalDate.of(2026, 12, 1));
        f.setDataFim(LocalDate.of(2026, 12, 3));
        f.setCategoriaId(1L);
        return f;
    }

    @Test
    void criarComDataFimAntesDeDataInicioLancaBusinessException() {
        EventoForm form = formValido();
        form.setDataFim(LocalDate.of(2026, 11, 30));

        assertThrows(BusinessException.class, () -> eventoService.criar(form, 1L));

        verify(eventoRepository, never()).save(any());
    }

    @Test
    void buscarDoOrganizadorComOrganizadorDiferenteLancaAcessoNegadoException() {
        when(eventoRepository.findById(10L))
                .thenReturn(Optional.of(eventoComStatus(10L, StatusEvento.RASCUNHO, 2L)));

        assertThrows(AcessoNegadoException.class,
                () -> eventoService.buscarDoOrganizador(10L, 1L));
    }

    @Test
    void publicarEmRascunhoAtualizaParaPublicado() {
        Evento e = eventoComStatus(10L, StatusEvento.RASCUNHO, 1L);
        when(eventoRepository.findById(10L)).thenReturn(Optional.of(e));

        eventoService.publicar(10L, 1L);

        assertEquals(StatusEvento.PUBLICADO, e.getStatus());
        verify(eventoRepository).save(e);
    }

    @Test
    void encerrarEmRascunhoLancaBusinessException() {
        Evento e = eventoComStatus(10L, StatusEvento.RASCUNHO, 1L);
        when(eventoRepository.findById(10L)).thenReturn(Optional.of(e));

        assertThrows(BusinessException.class, () -> eventoService.encerrar(10L, 1L));

        assertEquals(StatusEvento.RASCUNHO, e.getStatus());
        verify(eventoRepository, never()).save(any());
    }

    @Test
    void excluirRascunhoFazHardDelete() {
        Evento e = eventoComStatus(10L, StatusEvento.RASCUNHO, 1L);
        when(eventoRepository.findById(10L)).thenReturn(Optional.of(e));

        eventoService.excluir(10L, 1L);

        verify(eventoRepository).delete(e);
        verify(eventoRepository, never()).save(any());
    }

    @Test
    void excluirPublicadoFazSoftDeleteParaCancelado() {
        Evento e = eventoComStatus(10L, StatusEvento.PUBLICADO, 1L);
        when(eventoRepository.findById(10L)).thenReturn(Optional.of(e));

        eventoService.excluir(10L, 1L);

        assertEquals(StatusEvento.CANCELADO, e.getStatus());
        verify(eventoRepository).save(e);
        verify(eventoRepository, never()).delete(any());
    }

    @Test
    void excluirEncerradoLancaBusinessException() {
        Evento e = eventoComStatus(10L, StatusEvento.ENCERRADO, 1L);
        when(eventoRepository.findById(10L)).thenReturn(Optional.of(e));

        assertThrows(BusinessException.class,
                () -> eventoService.excluir(10L, 1L));

        assertEquals(StatusEvento.ENCERRADO, e.getStatus());
        verify(eventoRepository, never()).delete(any());
        verify(eventoRepository, never()).save(any());
    }
}