package br.edu.ifce.eventif.service;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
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
import org.springframework.security.crypto.password.PasswordEncoder;

import br.edu.ifce.eventif.domain.entity.Perfil;
import br.edu.ifce.eventif.domain.entity.Usuario;
import br.edu.ifce.eventif.dto.CadastroForm;
import br.edu.ifce.eventif.repository.EventoRepository;
import br.edu.ifce.eventif.repository.PerfilRepository;
import br.edu.ifce.eventif.repository.UsuarioRepository;
import br.edu.ifce.eventif.service.exception.BusinessException;

@ExtendWith(MockitoExtension.class)
class UsuarioServiceTest {

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private PerfilRepository perfilRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private EventoRepository eventoRepository;

    @InjectMocks
    private UsuarioService usuarioService;

    private CadastroForm formValido() {
        CadastroForm form = new CadastroForm();
        form.setNome("Fulano de Tal");
        form.setEmail("fulano@teste.com");
        form.setSenha("senha123");
        form.setConfirmacaoSenha("senha123");
        return form;
    }

    private Perfil perfilParticipante() {
        return new Perfil("ROLE_PARTICIPANTE");
    }

    @Test
    void cadastrarComEmailDuplicadoLancaBusinessException() {
        CadastroForm form = formValido();
        when(usuarioRepository.existsByEmail("fulano@teste.com")).thenReturn(true);

        assertThrows(BusinessException.class, () -> usuarioService.cadastrar(form));

        verify(usuarioRepository, never()).save(any());
        verify(passwordEncoder, never()).encode(any());
    }

    @Test
    void cadastrarNovoUsuarioSalvaComPerfilParticipanteESenhaHasheada() {
        CadastroForm form = formValido();
        when(usuarioRepository.existsByEmail("fulano@teste.com")).thenReturn(false);
        when(perfilRepository.findByNome("ROLE_PARTICIPANTE"))
                .thenReturn(Optional.of(perfilParticipante()));
        when(passwordEncoder.encode("senha123")).thenReturn("$2a$10$hashfake");

        usuarioService.cadastrar(form);

        ArgumentCaptor<Usuario> captor = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarioRepository).save(captor.capture());
        Usuario salvo = captor.getValue();

        assertEquals("Fulano de Tal", salvo.getNome());
        assertEquals("fulano@teste.com", salvo.getEmail());
        assertEquals("$2a$10$hashfake", salvo.getSenha());
        assertTrue(salvo.isAtivo());
        assertEquals(1, salvo.getPerfis().size());
        assertEquals("ROLE_PARTICIPANTE", salvo.getPerfis().iterator().next().getNome());
    }

    @Test
    void cadastrarComEmailEmCaixaAltaNormalizaParaMinusculas() {
        CadastroForm form = formValido();
        form.setEmail("Fulano@Teste.COM");
        when(usuarioRepository.existsByEmail("fulano@teste.com")).thenReturn(false);
        when(perfilRepository.findByNome("ROLE_PARTICIPANTE"))
                .thenReturn(Optional.of(perfilParticipante()));
        when(passwordEncoder.encode(any())).thenReturn("$2a$10$hashfake");

        usuarioService.cadastrar(form);

        ArgumentCaptor<Usuario> captor = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarioRepository).save(captor.capture());
        assertEquals("fulano@teste.com", captor.getValue().getEmail());
    }

    @Test
    void concederOrganizadorEmUsuarioAdminLancaBusinessException() {
        Usuario admin = new Usuario("Admin", "admin@teste.com", "hash");
        admin.setAtivo(true);
        Perfil perfilAdmin = new Perfil("ROLE_ADMIN");
        admin.getPerfis().add(perfilAdmin);

        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(admin));

        assertThrows(BusinessException.class,
                () -> usuarioService.concederOrganizador(1L));

        verify(usuarioRepository, never()).save(any());
    }

    @Test
    void removerOrganizadorComEventosLancaBusinessException() {
        Usuario org = new Usuario("Org", "org@teste.com", "hash");
        org.setAtivo(true);
        Perfil perfilOrg = new Perfil("ROLE_ORGANIZADOR");
        org.getPerfis().add(perfilOrg);

        when(usuarioRepository.findById(2L)).thenReturn(Optional.of(org));
        when(eventoRepository.existsByOrganizadorId(2L)).thenReturn(true);

        assertThrows(BusinessException.class,
                () -> usuarioService.removerOrganizador(2L));

        verify(usuarioRepository, never()).save(any());
    }
}