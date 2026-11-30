// src/test/java/br/edu/ifce/eventif/service/InscricaoServiceTest.java
package br.edu.ifce.eventif.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import br.edu.ifce.eventif.domain.entity.Atividade;
import br.edu.ifce.eventif.domain.entity.Evento;
import br.edu.ifce.eventif.domain.entity.Inscricao;
import br.edu.ifce.eventif.domain.entity.Usuario;
import br.edu.ifce.eventif.domain.enums.StatusEvento;
import br.edu.ifce.eventif.service.exception.AcessoNegadoException;
import br.edu.ifce.eventif.service.exception.BusinessException;
import br.edu.ifce.eventif.repository.AtividadeRepository;
import br.edu.ifce.eventif.repository.EventoRepository;
import br.edu.ifce.eventif.repository.InscricaoRepository;
import br.edu.ifce.eventif.repository.UsuarioRepository;

@ExtendWith(MockitoExtension.class)
class InscricaoServiceTest {

    @Mock
    private InscricaoRepository inscricaoRepository;
    @Mock
    private AtividadeRepository atividadeRepository;
    @Mock
    private EventoRepository eventoRepository;
    @Mock
    private UsuarioRepository usuarioRepository;

    @InjectMocks
    private InscricaoService service;

    // ---------- helpers ----------

    private Usuario usuario(Long id) {
        Usuario u = new Usuario();
        u.setId(id);
        return u;
    }

    private Evento evento(Long id, StatusEvento status, Long organizadorId) {
        Evento e = new Evento();
        e.setId(id);
        e.setStatus(status);
        e.setOrganizador(usuario(organizadorId));
        return e;
    }

    private Atividade atividade(Long id, Long eventoId, StatusEvento status, Long organizadorId,
                                LocalDateTime inicio, Integer vagas) {
        Atividade a = new Atividade();
        a.setId(id);
        a.setEvento(evento(eventoId, status, organizadorId));
        a.setInicio(inicio);
        a.setVagas(vagas);
        return a;
    }

    // ---------- inscrever ----------

    @Test
    void inscreverEmEventoRascunhoLancaBusinessException() {
        Long eventoId = 1L;
        Long atividadeId = 10L;
        Long usuarioId = 100L;

        Atividade a = atividade(atividadeId, eventoId, StatusEvento.RASCUNHO, 5L,
                LocalDateTime.now().plusDays(5), 3);
        when(atividadeRepository.findById(atividadeId)).thenReturn(Optional.of(a));

        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.inscrever(eventoId, atividadeId, usuarioId));
        assertTrue(ex.getMessage().toLowerCase().contains("não está aberto")
                || ex.getMessage().toLowerCase().contains("não publicado"));
        verify(inscricaoRepository, never()).save(any(Inscricao.class));
    }

    @Test
    void inscreverEmEventoEncerradoLancaBusinessException() {
        Long eventoId = 1L;
        Long atividadeId = 10L;
        Long usuarioId = 100L;

        Atividade a = atividade(atividadeId, eventoId, StatusEvento.ENCERRADO, 5L,
                LocalDateTime.now().minusDays(5), 3);
        when(atividadeRepository.findById(atividadeId)).thenReturn(Optional.of(a));

        assertThrows(BusinessException.class,
                () -> service.inscrever(eventoId, atividadeId, usuarioId));
        verify(inscricaoRepository, never()).save(any(Inscricao.class));
    }

    @Test
    void inscreverDuplicadoLancaBusinessException() {
        Long eventoId = 1L;
        Long atividadeId = 10L;
        Long usuarioId = 100L;

        Atividade a = atividade(atividadeId, eventoId, StatusEvento.PUBLICADO, 5L,
                LocalDateTime.now().plusDays(5), 3);
        when(atividadeRepository.findById(atividadeId)).thenReturn(Optional.of(a));
        when(inscricaoRepository.existsByUsuarioIdAndAtividadeId(usuarioId, atividadeId))
                .thenReturn(true);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.inscrever(eventoId, atividadeId, usuarioId));
        assertTrue(ex.getMessage().toLowerCase().contains("já está inscrito"));
        verify(inscricaoRepository, never()).save(any(Inscricao.class));
    }

    @Test
    void inscreverSemVagasLancaBusinessException() {
        Long eventoId = 1L;
        Long atividadeId = 10L;
        Long usuarioId = 100L;

        Atividade a = atividade(atividadeId, eventoId, StatusEvento.PUBLICADO, 5L,
                LocalDateTime.now().plusDays(5), 3);
        when(atividadeRepository.findById(atividadeId)).thenReturn(Optional.of(a));
        when(inscricaoRepository.existsByUsuarioIdAndAtividadeId(usuarioId, atividadeId))
                .thenReturn(false);
        when(inscricaoRepository.countByAtividadeId(atividadeId)).thenReturn(3L);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.inscrever(eventoId, atividadeId, usuarioId));
        assertTrue(ex.getMessage().toLowerCase().contains("vagas esgotadas"));
        verify(inscricaoRepository, never()).save(any(Inscricao.class));
    }

    @Test
    void inscreverComSucessoSalvaInscricao() {
        Long eventoId = 1L;
        Long atividadeId = 10L;
        Long usuarioId = 100L;

        Atividade a = atividade(atividadeId, eventoId, StatusEvento.PUBLICADO, 5L,
                LocalDateTime.now().plusDays(5), 3);
        when(atividadeRepository.findById(atividadeId)).thenReturn(Optional.of(a));
        when(inscricaoRepository.existsByUsuarioIdAndAtividadeId(usuarioId, atividadeId))
                .thenReturn(false);
        when(inscricaoRepository.countByAtividadeId(atividadeId)).thenReturn(1L);

        service.inscrever(eventoId, atividadeId, usuarioId);

        ArgumentCaptor<Inscricao> captor = ArgumentCaptor.forClass(Inscricao.class);
        verify(inscricaoRepository, times(1)).save(captor.capture());
        Inscricao salva = captor.getValue();
        assertNotNull(salva);
        assertFalse(salva.isPresente());
        assertNotNull(salva.getUsuario());
        assertEquals(usuarioId, salva.getUsuario().getId());
        assertNotNull(salva.getAtividade());
        assertEquals(atividadeId, salva.getAtividade().getId());
        assertNotNull(salva.getDataHora());
    }

    // ---------- cancelar ----------

    @Test
    void cancelarAntesDoInicioSucesso() {
        Long inscricaoId = 1L;
        Long usuarioId = 100L;

        Atividade a = new Atividade();
        a.setId(10L);
        a.setInicio(LocalDateTime.now().plusHours(1));

        Inscricao i = new Inscricao();
        i.setId(inscricaoId);
        i.setUsuario(usuario(usuarioId));
        i.setAtividade(a);

        when(inscricaoRepository.findById(inscricaoId)).thenReturn(Optional.of(i));

        service.cancelar(inscricaoId, usuarioId);

        verify(inscricaoRepository, times(1)).delete(i);
    }

    @Test
    void cancelarAposInicioLancaBusinessException() {
        Long inscricaoId = 1L;
        Long usuarioId = 100L;

        Atividade a = new Atividade();
        a.setId(10L);
        a.setInicio(LocalDateTime.now().minusHours(1));

        Inscricao i = new Inscricao();
        i.setId(inscricaoId);
        i.setUsuario(usuario(usuarioId));
        i.setAtividade(a);

        when(inscricaoRepository.findById(inscricaoId)).thenReturn(Optional.of(i));

        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.cancelar(inscricaoId, usuarioId));
        assertTrue(ex.getMessage().toLowerCase().contains("após o início"));
        verify(inscricaoRepository, never()).delete(any(Inscricao.class));
    }

    @Test
    void cancelarInscricaoDeOutroUsuarioLancaAcessoNegadoException() {
        Long inscricaoId = 1L;
        Long usuarioId = 1L;

        Inscricao i = new Inscricao();
        i.setId(inscricaoId);
        i.setUsuario(usuario(99L));

        when(inscricaoRepository.findById(inscricaoId)).thenReturn(Optional.of(i));

        assertThrows(AcessoNegadoException.class,
                () -> service.cancelar(inscricaoId, usuarioId));
        verify(inscricaoRepository, never()).delete(any(Inscricao.class));
    }

    // ---------- presenças ----------

    @Test
    void atualizarPresencasPersisteMarcadosEDesmarcados() {
        Long eventoId = 1L;
        Long atividadeId = 10L;
        Long organizadorId = 5L;

        Atividade a = atividade(atividadeId, eventoId, StatusEvento.PUBLICADO, organizadorId,
                LocalDateTime.now().plusDays(5), 5);
        when(atividadeRepository.findById(atividadeId)).thenReturn(Optional.of(a));

        Inscricao i1 = new Inscricao();
        i1.setId(1L);
        i1.setPresente(true);
        Inscricao i2 = new Inscricao();
        i2.setId(2L);
        i2.setPresente(true);
        Inscricao i3 = new Inscricao();
        i3.setId(3L);
        i3.setPresente(true);

        List<Inscricao> inscritos = new ArrayList<>(List.of(i1, i2, i3));
        when(inscricaoRepository.findByAtividadeIdOrderByDataHoraAsc(atividadeId))
                .thenReturn(inscritos);

        service.atualizarPresencas(eventoId, atividadeId, organizadorId, List.of(2L));

        assertFalse(i1.isPresente());
        assertTrue(i2.isPresente());
        assertFalse(i3.isPresente());

        verify(inscricaoRepository, times(1)).saveAll(inscritos);
    }
}