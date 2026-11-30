// src/main/java/br/edu/ifce/eventif/config/DataInitializer.java
package br.edu.ifce.eventif.config;

import java.time.LocalDate;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

import br.edu.ifce.eventif.domain.entity.Atividade;
import br.edu.ifce.eventif.domain.entity.Categoria;
import br.edu.ifce.eventif.domain.entity.Evento;
import br.edu.ifce.eventif.domain.entity.Perfil;
import br.edu.ifce.eventif.domain.entity.Usuario;
import br.edu.ifce.eventif.domain.enums.RoleNome;
import br.edu.ifce.eventif.domain.enums.StatusEvento;
import br.edu.ifce.eventif.domain.enums.TipoAtividade;
import br.edu.ifce.eventif.repository.CategoriaRepository;
import br.edu.ifce.eventif.repository.EventoRepository;
import br.edu.ifce.eventif.repository.PerfilRepository;
import br.edu.ifce.eventif.repository.UsuarioRepository;

@Configuration
@Profile("!test")
public class DataInitializer implements CommandLineRunner {

    private final PerfilRepository perfilRepository;
    private final UsuarioRepository usuarioRepository;
    private final CategoriaRepository categoriaRepository;
    private final EventoRepository eventoRepository;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(PerfilRepository perfilRepository,
                           UsuarioRepository usuarioRepository,
                           CategoriaRepository categoriaRepository,
                           EventoRepository eventoRepository,
                           PasswordEncoder passwordEncoder) {
        this.perfilRepository = perfilRepository;
        this.usuarioRepository = usuarioRepository;
        this.categoriaRepository = categoriaRepository;
        this.eventoRepository = eventoRepository;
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

        if (categoriaRepository.count() == 0) {
            categoriaRepository.save(new Categoria("Semana Acadêmica"));
            categoriaRepository.save(new Categoria("Workshop"));
        }

        if (!usuarioRepository.existsByEmail("organizador@eventif.local")) {
            Perfil org = perfilRepository.findByNome(RoleNome.ROLE_ORGANIZADOR.name())
                    .orElseThrow(() -> new IllegalStateException("Perfil ROLE_ORGANIZADOR não encontrado"));
            Perfil part = perfilRepository.findByNome(RoleNome.ROLE_PARTICIPANTE.name())
                    .orElseThrow(() -> new IllegalStateException("Perfil ROLE_PARTICIPANTE não encontrado"));
            Usuario u = new Usuario("Organizador EventIF", "organizador@eventif.local",
                    passwordEncoder.encode("organizador123"));
            u.setAtivo(true);
            u.getPerfis().add(org);
            u.getPerfis().add(part);
            usuarioRepository.save(u);
        }

        if (!usuarioRepository.existsByEmail("participante@eventif.local")) {
            Perfil part = perfilRepository.findByNome(RoleNome.ROLE_PARTICIPANTE.name())
                    .orElseThrow(() -> new IllegalStateException("Perfil ROLE_PARTICIPANTE não encontrado"));
            Usuario u = new Usuario("Participante EventIF", "participante@eventif.local",
                    passwordEncoder.encode("participante123"));
            u.setAtivo(true);
            u.getPerfis().add(part);
            usuarioRepository.save(u);
        }

        if (eventoRepository.count() == 0) {
            Usuario organizador = usuarioRepository.findByEmail("organizador@eventif.local")
                    .orElseThrow(() -> new IllegalStateException("Organizador não encontrado"));
            Categoria semana = categoriaRepository.findByNome("Semana Acadêmica")
                    .orElseThrow(() -> new IllegalStateException("Categoria 'Semana Acadêmica' não encontrada"));
            Categoria workshop = categoriaRepository.findByNome("Workshop")
                    .orElseThrow(() -> new IllegalStateException("Categoria 'Workshop' não encontrada"));

            LocalDate hoje = LocalDate.now();

            LocalDate inicio1 = hoje.plusDays(5);
            LocalDate fim1 = hoje.plusDays(7);

            Evento e1 = new Evento();
            e1.setTitulo("Semana de Tecnologia 2026");
            e1.setCategoria(semana);
            e1.setOrganizador(organizador);
            e1.setDataInicio(inicio1);
            e1.setDataFim(fim1);
            e1.setStatus(StatusEvento.PUBLICADO);
            e1.setLocal("Auditório Central");

            Atividade a11 = new Atividade();
            a11.setTitulo("Palestra: IA aplicada");
            a11.setTipo(TipoAtividade.PALESTRA);
            a11.setMinistrante("Prof. X");
            a11.setInicio(inicio1.atTime(19, 0));
            a11.setFim(inicio1.atTime(21, 0));
            a11.setCargaHoraria(2);
            a11.setVagas(3);
            a11.setEvento(e1);
            e1.getAtividades().add(a11);

            Atividade a12 = new Atividade();
            a12.setTitulo("Minicurso: Spring Boot");
            a12.setTipo(TipoAtividade.MINICURSO);
            a12.setMinistrante("Prof. Y");
            a12.setInicio(inicio1.plusDays(1).atTime(14, 0));
            a12.setFim(inicio1.plusDays(1).atTime(18, 0));
            a12.setCargaHoraria(4);
            a12.setVagas(2);
            a12.setEvento(e1);
            e1.getAtividades().add(a12);

            Atividade a13 = new Atividade();
            a13.setTitulo("Oficina: Thymeleaf");
            a13.setTipo(TipoAtividade.OFICINA);
            a13.setMinistrante("Prof. Z");
            a13.setInicio(inicio1.plusDays(2).atTime(9, 0));
            a13.setFim(inicio1.plusDays(2).atTime(12, 0));
            a13.setCargaHoraria(3);
            a13.setVagas(2);
            a13.setEvento(e1);
            e1.getAtividades().add(a13);

            eventoRepository.save(e1);

            LocalDate inicio2 = hoje.plusDays(10);
            LocalDate fim2 = hoje.plusDays(11);

            Evento e2 = new Evento();
            e2.setTitulo("Workshop de Arquitetura");
            e2.setCategoria(workshop);
            e2.setOrganizador(organizador);
            e2.setDataInicio(inicio2);
            e2.setDataFim(fim2);
            e2.setStatus(StatusEvento.PUBLICADO);
            e2.setLocal("Laboratório 3");

            Atividade a21 = new Atividade();
            a21.setTitulo("Palestra: Clean Architecture");
            a21.setTipo(TipoAtividade.PALESTRA);
            a21.setMinistrante("Prof. A");
            a21.setInicio(inicio2.atTime(19, 0));
            a21.setFim(inicio2.atTime(21, 0));
            a21.setCargaHoraria(2);
            a21.setVagas(1);
            a21.setEvento(e2);
            e2.getAtividades().add(a21);

            Atividade a22 = new Atividade();
            a22.setTitulo("Minicurso: DDD na prática");
            a22.setTipo(TipoAtividade.MINICURSO);
            a22.setMinistrante("Prof. B");
            a22.setInicio(inicio2.plusDays(1).atTime(14, 0));
            a22.setFim(inicio2.plusDays(1).atTime(17, 0));
            a22.setCargaHoraria(3);
            a22.setVagas(2);
            a22.setEvento(e2);
            e2.getAtividades().add(a22);

            eventoRepository.save(e2);
        }

        System.out.println("DataInitializer: perfis, usuários, categorias e eventos verificados/criados.");
    }
}