package br.edu.ifce.eventif.service;

import java.util.List;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.edu.ifce.eventif.domain.entity.Perfil;
import br.edu.ifce.eventif.domain.entity.Usuario;
import br.edu.ifce.eventif.domain.enums.RoleNome;
import br.edu.ifce.eventif.dto.CadastroForm;
import br.edu.ifce.eventif.repository.EventoRepository;
import br.edu.ifce.eventif.repository.PerfilRepository;
import br.edu.ifce.eventif.repository.UsuarioRepository;
import br.edu.ifce.eventif.service.exception.BusinessException;

@Service
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final PerfilRepository perfilRepository;
    private final PasswordEncoder passwordEncoder;
    private final EventoRepository eventoRepository;

    public UsuarioService(UsuarioRepository usuarioRepository,
                          PerfilRepository perfilRepository,
                          PasswordEncoder passwordEncoder,
                          EventoRepository eventoRepository) {
        this.usuarioRepository = usuarioRepository;
        this.perfilRepository = perfilRepository;
        this.passwordEncoder = passwordEncoder;
        this.eventoRepository = eventoRepository;
    }

    @Transactional
    public void cadastrar(CadastroForm form) {
        String emailNormalizado = form.getEmail().toLowerCase().trim();

        if (usuarioRepository.existsByEmail(emailNormalizado)) {
            throw new BusinessException("Já existe uma conta com este email");
        }

        Perfil participante = perfilRepository.findByNome(RoleNome.ROLE_PARTICIPANTE.name())
                .orElseThrow(() -> new IllegalStateException(
                        "Perfil ROLE_PARTICIPANTE não encontrado na base"));

        Usuario u = new Usuario(form.getNome().trim(),
                        emailNormalizado,
                        passwordEncoder.encode(form.getSenha()));
          u.setAtivo(true);
          u.getPerfis().add(participante);

        try {
            usuarioRepository.save(u);
        } catch (DataIntegrityViolationException e) {
            throw new BusinessException("Já existe uma conta com este email", e);
        }
    }

    @Transactional(readOnly = true)
    public List<Usuario> listar() {
        return usuarioRepository.findAll(Sort.by("nome"));
    }

    @Transactional
    public void concederOrganizador(Long usuarioId) {
        Usuario u = usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new BusinessException("Usuário não encontrado"));

        boolean isAdmin = u.getPerfis().stream()
                .anyMatch(p -> p.getNome().equals(RoleNome.ROLE_ADMIN.name()));
        if (isAdmin) {
            throw new BusinessException("Administrador não pode ser organizador");
        }

        boolean isOrg = u.getPerfis().stream()
                .anyMatch(p -> p.getNome().equals(RoleNome.ROLE_ORGANIZADOR.name()));
        if (isOrg) {
            return;
        }

        Perfil org = perfilRepository.findByNome(RoleNome.ROLE_ORGANIZADOR.name())
                .orElseThrow(() -> new IllegalStateException(
                        "Perfil ROLE_ORGANIZADOR não encontrado"));
        u.getPerfis().add(org);
        usuarioRepository.save(u);
    }

    @Transactional
    public void removerOrganizador(Long usuarioId) {
        Usuario u = usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new BusinessException("Usuário não encontrado"));

        Perfil org = u.getPerfis().stream()
                .filter(p -> p.getNome().equals(RoleNome.ROLE_ORGANIZADOR.name()))
                .findFirst().orElse(null);
        if (org == null) {
            return;
        }

        if (eventoRepository.existsByOrganizadorId(usuarioId)) {
            throw new BusinessException(
                    "Organizador possui eventos e não pode ser rebaixado");
        }

        u.getPerfis().remove(org);
        usuarioRepository.save(u);
    }
}