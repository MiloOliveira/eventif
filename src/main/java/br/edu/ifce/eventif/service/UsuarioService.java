package br.edu.ifce.eventif.service;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.edu.ifce.eventif.domain.entity.Perfil;
import br.edu.ifce.eventif.domain.entity.Usuario;
import br.edu.ifce.eventif.domain.enums.RoleNome;
import br.edu.ifce.eventif.dto.CadastroForm;
import br.edu.ifce.eventif.repository.PerfilRepository;
import br.edu.ifce.eventif.repository.UsuarioRepository;
import br.edu.ifce.eventif.service.exception.BusinessException;

@Service
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final PerfilRepository perfilRepository;
    private final PasswordEncoder passwordEncoder;

    public UsuarioService(UsuarioRepository usuarioRepository,
                          PerfilRepository perfilRepository,
                          PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.perfilRepository = perfilRepository;
        this.passwordEncoder = passwordEncoder;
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
}
