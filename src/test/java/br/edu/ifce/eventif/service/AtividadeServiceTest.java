package br.edu.ifce.eventif.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;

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

import br.edu.ifce.eventif.domain.entity.Atividade;
import br.edu.ifce.eventif.domain.entity.Categoria;
import br.edu.ifce.eventif.domain.entity.Evento;
import br.edu.ifce.eventif.domain.entity.Usuario;
import br.edu.ifce.eventif.domain.enums.StatusEvento;
import br.edu.ifce.eventif.domain.enums.TipoAtividade;
import br.edu.ifce.eventif.dto.AtividadeForm;
import br.edu.ifce.eventif.repository.AtividadeRepository;
import br.edu.ifce.eventif.repository.EventoRepository;
import br.edu.ifce.eventif.repository.InscricaoRepository;
import br.edu.ifce.eventif.service.exception.AcessoNegadoException;
import br.edu.ifce.eventif.service.exception.BusinessException;

@ExtendWith(MockitoExtension.class)
class AtividadeServiceTest {

    @Mock
    private AtividadeRepository atividadeRepository;

    @Mock
    private EventoRepository eventoRepository;

    @Mock
    private InscricaoRepository inscricaoRepository;

    @InjectMocks
    private AtividadeService atividadeService;

    private Usuario usuarioComId(Long id) {
        Usuario u = new Usuario("User " + id, "u" + id + "@teste.com", "hash");
        u.setId(id);
        u.setAtivo(true);
        return u;
    }

    private Evento evento(Long id, StatusEvento status, Long organizadorId,
                          LocalDate ini, LocalDate fim) {
        Evento e = new Evento();
        e.setId(id);
        e.setTitulo("Evento");
        e.setDataInicio(ini);
        e.setDataFim(fim);
        e.setStatus(status);
        e.setOrganizador(usuarioComId(organizadorId));
        e.setCategoria(new Categoria("Workshop"));
        return e;
    }

    private AtividadeForm formValido(LocalDateTime inicio, LocalDateTime fim) {
        AtividadeForm f = new AtividadeForm();
        f.setTitulo("Palestra teste");
        f.setTipo(TipoAtividade.PALESTRA);
        f.setMinistrante("Fulano");
        f.setInicio(inicio);
        f.setFim(fim);
        f.setCargaHoraria(2);
        f.setVagas(30);
        return f;
    }

    @Test
    void criarComFimAntesDoInicioLancaBusinessException() {
        Evento e = evento(1L, StatusEvento.PUBLICADO, 1L,
                LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 3));
        when(eventoRepository.findById(1L)).thenReturn(Optional.of(e));

        AtividadeForm form = formValido(
                LocalDateTime.of(2026, 12, 2, 14, 0),
                LocalDateTime.of(2026, 12, 2, 12, 0));

        assertThrows(BusinessException.class,
                () -> atividadeService.criar(form, 1L, 1L));

        verify(atividadeRepository, never()).save(any());
    }

    @Test
    void criarComAtividadeForaDoPeriodoDoEventoLancaBusinessException() {
        Evento e = evento(1L, StatusEvento.PUBLICADO, 1L,
                LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 3));
        when(eventoRepository.findById(1L)).thenReturn(Optional.of(e));

        AtividadeForm form = formValido(
                LocalDateTime.of(2026, 12, 5, 14, 0),
                LocalDateTime.of(2026, 12, 5, 16, 0));

        assertThrows(BusinessException.class,
                () -> atividadeService.criar(form, 1L, 1L));

        verify(atividadeRepository, never()).save(any());
    }

    @Test
    void criarEmEventoEncerradoLancaBusinessException() {
        Evento e = evento(1L, StatusEvento.ENCERRADO, 1L,
                LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 3));
        when(eventoRepository.findById(1L)).thenReturn(Optional.of(e));

        AtividadeForm form = formValido(
                LocalDateTime.of(2026, 12, 2, 14, 0),
                LocalDateTime.of(2026, 12, 2, 16, 0));

        assertThrows(BusinessException.class,
                () -> atividadeService.criar(form, 1L, 1L));

        verify(atividadeRepository, never()).save(any());
    }

    @Test
    void buscarDoOrganizadorComOrganizadorDiferenteLancaAcessoNegadoException() {
        Evento e = evento(1L, StatusEvento.PUBLICADO, 2L,
                LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 3));
        Atividade a = new Atividade();
        a.setId(10L);
        a.setEvento(e);

        when(atividadeRepository.findById(10L)).thenReturn(Optional.of(a));

        assertThrows(AcessoNegadoException.class,
                () -> atividadeService.buscarDoOrganizador(10L, 1L, 1L));
    }
}