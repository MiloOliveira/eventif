// src/test/java/br/edu/ifce/eventif/service/CertificadoServiceTest.java
package br.edu.ifce.eventif.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import br.edu.ifce.eventif.domain.entity.Atividade;
import br.edu.ifce.eventif.domain.entity.Evento;
import br.edu.ifce.eventif.domain.entity.Inscricao;
import br.edu.ifce.eventif.domain.entity.Usuario;
import br.edu.ifce.eventif.domain.enums.StatusEvento;
import br.edu.ifce.eventif.domain.enums.TipoAtividade;
import br.edu.ifce.eventif.dto.CertificadoDTO;
import br.edu.ifce.eventif.repository.EventoRepository;
import br.edu.ifce.eventif.repository.InscricaoRepository;
import br.edu.ifce.eventif.repository.UsuarioRepository;

@ExtendWith(MockitoExtension.class)
class CertificadoServiceTest {

    @Mock
    private InscricaoRepository inscricaoRepository;
    @Mock
    private EventoRepository eventoRepository;
    @Mock
    private UsuarioRepository usuarioRepository;

    @InjectMocks
    private CertificadoService service;

    // ---------- helpers ----------

    private Evento evento(Long id, StatusEvento status, String titulo, String local,
                          LocalDate inicio, LocalDate fim) {
        Evento e = new Evento();
        e.setId(id);
        e.setStatus(status);
        e.setTitulo(titulo);
        e.setLocal(local);
        e.setDataInicio(inicio);
        e.setDataFim(fim);
        return e;
    }

    private Usuario usuario(Long id, String nome, String email) {
        Usuario u = new Usuario();
        u.setId(id);
        u.setNome(nome);
        u.setEmail(email);
        return u;
    }

    private Atividade atividade(Long id, String titulo, TipoAtividade tipo,
                                String ministrante, Integer cargaHoraria) {
        Atividade a = new Atividade();
        a.setId(id);
        a.setTitulo(titulo);
        a.setTipo(tipo);
        a.setMinistrante(ministrante);
        a.setCargaHoraria(cargaHoraria);
        return a;
    }

    private Inscricao inscricao(Atividade atividade) {
        Inscricao i = new Inscricao();
        i.setAtividade(atividade);
        i.setPresente(true);
        return i;
    }

    // ---------- testes ----------

    @Test
    void gerarCertificadoEmEventoInexistenteLancaResponseStatusNotFound() {
        when(eventoRepository.findById(1L)).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.gerar(1L, 100L));
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    @Test
    void gerarCertificadoEmEventoPublicadoLancaResponseStatusNotFound() {
        Evento e = evento(1L, StatusEvento.PUBLICADO, "Semana X", "Auditório",
                LocalDate.of(2026, 11, 26), LocalDate.of(2026, 11, 28));
        when(eventoRepository.findById(1L)).thenReturn(Optional.of(e));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.gerar(1L, 100L));
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    @Test
    void gerarCertificadoEmEventoRascunhoLancaResponseStatusNotFound() {
        Evento e = evento(1L, StatusEvento.RASCUNHO, "Semana X", "Auditório",
                LocalDate.of(2026, 11, 26), LocalDate.of(2026, 11, 28));
        when(eventoRepository.findById(1L)).thenReturn(Optional.of(e));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.gerar(1L, 100L));
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    @Test
    void gerarCertificadoSemPresencaEmNenhumaAtividadeLancaResponseStatusNotFound() {
        Evento e = evento(1L, StatusEvento.ENCERRADO, "Semana X", "Auditório",
                LocalDate.of(2026, 11, 26), LocalDate.of(2026, 11, 28));
        when(eventoRepository.findById(1L)).thenReturn(Optional.of(e));
        when(inscricaoRepository.findByUsuarioIdAndAtividadeEventoIdAndPresenteTrue(100L, 1L))
                .thenReturn(List.of());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.gerar(1L, 100L));
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    @Test
    void gerarCertificadoComPresencaRetornaDTOComCargaHorariaSomada() {
        Evento e = evento(1L, StatusEvento.ENCERRADO, "Semana X", "Auditório",
                LocalDate.of(2026, 11, 26), LocalDate.of(2026, 11, 28));
        when(eventoRepository.findById(1L)).thenReturn(Optional.of(e));

        Atividade a1 = atividade(10L, "Palestra", TipoAtividade.PALESTRA, "Prof X", 2);
        Atividade a2 = atividade(11L, "Minicurso", TipoAtividade.MINICURSO, "Prof Y", 4);
        List<Inscricao> comPresenca = List.of(inscricao(a1), inscricao(a2));
        when(inscricaoRepository.findByUsuarioIdAndAtividadeEventoIdAndPresenteTrue(100L, 1L))
                .thenReturn(comPresenca);

        Usuario u = usuario(100L, "João Silva", "joao@x.com");
        when(usuarioRepository.findById(100L)).thenReturn(Optional.of(u));

        CertificadoDTO dto = service.gerar(1L, 100L);

        assertEquals("João Silva", dto.getNomeParticipante());
        assertEquals("joao@x.com", dto.getEmailParticipante());
        assertEquals("Semana X", dto.getNomeEvento());
        assertEquals("Auditório", dto.getLocalEvento());
        assertEquals(6, dto.getCargaHorariaTotal());
        assertEquals(2, dto.getAtividades().size());
        assertEquals("Palestra", dto.getAtividades().get(0).getTitulo());
        assertEquals("Minicurso", dto.getAtividades().get(1).getTitulo());
        assertNotNull(dto.getDataEmissao());
    }
}