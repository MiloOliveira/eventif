package br.edu.ifce.eventif.config;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

import br.edu.ifce.eventif.domain.entity.Perfil;
import br.edu.ifce.eventif.domain.entity.Usuario;
import br.edu.ifce.eventif.domain.enums.RoleNome;
import br.edu.ifce.eventif.repository.PerfilRepository;
import br.edu.ifce.eventif.repository.UsuarioRepository;

@Configuration
@Profile("!test")
public class DataInitializer implements CommandLineRunner {

    private final PerfilRepository perfilRepository;
    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(PerfilRepository perfilRepository,
                           UsuarioRepository usuarioRepository,
                           PasswordEncoder passwordEncoder) {
        this.perfilRepository = perfilRepository;
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        for (RoleNome role : RoleNome.values()) {
            if (perfilRepository.findByNome(role.name()).isEmpty()) {
                perfilRepository.save(new Perfil(role.name()));
            }
        }

        if (!usuarioRepository.existsByEmail("admin@eventif.local")) {
            Perfil admin = perfilRepository.findByNome(RoleNome.ROLE_ADMIN.name())
                    .orElseThrow(() -> new IllegalStateException("Perfil ROLE_ADMIN não encontrado"));
            Usuario u = new Usuario("Administrador", "admin@eventif.local",
                    passwordEncoder.encode("admin123"));
            u.setAtivo(true);
            u.getPerfis().add(admin);
            usuarioRepository.save(u);
        }

        System.out.println("DataInitializer: perfis e admin verificados/criados.");
    }
}