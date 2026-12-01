// src/main/java/br/edu/ifce/eventif/config/DataInitializer.java
package br.edu.ifce.eventif.config;

import java.time.LocalDate;
import java.time.LocalDateTime;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

import br.edu.ifce.eventif.domain.entity.Atividade;
import br.edu.ifce.eventif.domain.entity.Categoria;
import br.edu.ifce.eventif.domain.entity.Evento;
import br.edu.ifce.eventif.domain.entity.Inscricao;
import br.edu.ifce.eventif.domain.entity.Perfil;
import br.edu.ifce.eventif.domain.entity.Usuario;
import br.edu.ifce.eventif.domain.enums.RoleNome;
import br.edu.ifce.eventif.domain.enums.StatusEvento;
import br.edu.ifce.eventif.domain.enums.TipoAtividade;
import br.edu.ifce.eventif.repository.CategoriaRepository;
import br.edu.ifce.eventif.repository.EventoRepository;
import br.edu.ifce.eventif.repository.InscricaoRepository;
import br.edu.ifce.eventif.repository.PerfilRepository;
import br.edu.ifce.eventif.repository.UsuarioRepository;

@Configuration
@Profile("!test")
public class DataInitializer implements CommandLineRunner {

    private final PerfilRepository perfilRepository;
    private final UsuarioRepository usuarioRepository;
    private final CategoriaRepository categoriaRepository;
    private final EventoRepository eventoRepository;
    private final InscricaoRepository inscricaoRepository;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(PerfilRepository perfilRepository,
                           UsuarioRepository usuarioRepository,
                           CategoriaRepository categoriaRepository,
                           EventoRepository eventoRepository,
                           InscricaoRepository inscricaoRepository,
                           PasswordEncoder passwordEncoder) {
        this.perfilRepository = perfilRepository;
        this.usuarioRepository = usuarioRepository;
        this.categoriaRepository = categoriaRepository;
        this.eventoRepository = eventoRepository;
        this.inscricaoRepository = inscricaoRepository;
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

        criarUsuarioSeNaoExiste(
                "Administrador", "admin@eventif.local", "admin123",
                RoleNome.ROLE_ADMIN);

        criarCategoriaSeNaoExiste("Semana Acadêmica");
        criarCategoriaSeNaoExiste("Workshop");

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

        criarUsuarioSeNaoExiste(
                "Participante EventIF", "participante@eventif.local", "participante123",
                RoleNome.ROLE_PARTICIPANTE);

        criarEventoSeNaoExiste("Semana de Tecnologia 2026");
        criarEventoSeNaoExiste("Workshop de Arquitetura");

        System.out.println("DataInitializer: seed verificado (dados existentes preservados, faltantes criados).");
    }

    private void criarUsuarioSeNaoExiste(String nome, String email, String senha, RoleNome role) {
        if (usuarioRepository.existsByEmail(email)) {
            return;
        }
        Perfil p = perfilRepository.findByNome(role.name())
                .orElseThrow(() -> new IllegalStateException("Perfil " + role.name() + " não encontrado"));
        Usuario u = new Usuario(nome, email, passwordEncoder.encode(senha));
        u.setAtivo(true);
        u.getPerfis().add(p);
        usuarioRepository.save(u);
    }

    private void criarCategoriaSeNaoExiste(String nome) {
        if (categoriaRepository.findByNome(nome).isPresent()) {
            return;
        }
        categoriaRepository.save(new Categoria(nome));
    }

    private void criarEventoSeNaoExiste(String titulo) {
        if (eventoRepository.existsByTitulo(titulo)) {
            return;
        }

        Usuario organizador = usuarioRepository.findByEmail("organizador@eventif.local")
                .orElseThrow(() -> new IllegalStateException("Organizador não encontrado"));

        if ("Semana de Tecnologia 2026".equals(titulo)) {
            criarSemanaTecnologia(organizador);
        } else if ("Workshop de Arquitetura".equals(titulo)) {
            criarWorkshopArquitetura(organizador);
        }
    }

    private void criarSemanaTecnologia(Usuario organizador) {
        Categoria semana = categoriaRepository.findByNome("Semana Acadêmica")
                .orElseThrow(() -> new IllegalStateException("Categoria 'Semana Acadêmica' não encontrada"));

        LocalDate hoje = LocalDate.now();
        LocalDate inicio = hoje.plusDays(5);

        Evento e = new Evento();
        e.setTitulo("Semana de Tecnologia 2026");
        e.setCategoria(semana);
        e.setOrganizador(organizador);
        e.setDataInicio(inicio);
        e.setDataFim(inicio.plusDays(2));
        e.setStatus(StatusEvento.PUBLICADO);
        e.setLocal("Auditório Central");

        e.getAtividades().add(criarAtividade(
                "Palestra: IA aplicada", TipoAtividade.PALESTRA, "Prof. X",
                inicio.atTime(19, 0), inicio.atTime(21, 0), 2, 3, e));

        e.getAtividades().add(criarAtividade(
                "Minicurso: Spring Boot", TipoAtividade.MINICURSO, "Prof. Y",
                inicio.plusDays(1).atTime(14, 0), inicio.plusDays(1).atTime(18, 0), 4, 2, e));

        e.getAtividades().add(criarAtividade(
                "Oficina: Thymeleaf", TipoAtividade.OFICINA, "Prof. Z",
                inicio.plusDays(2).atTime(9, 0), inicio.plusDays(2).atTime(12, 0), 3, 2, e));

        eventoRepository.save(e);
    }

    private void criarWorkshopArquitetura(Usuario organizador) {
        Categoria workshop = categoriaRepository.findByNome("Workshop")
                .orElseThrow(() -> new IllegalStateException("Categoria 'Workshop' não encontrada"));

        LocalDate hoje = LocalDate.now();
        LocalDate inicio = hoje.minusDays(10);

        Evento e = new Evento();
        e.setTitulo("Workshop de Arquitetura");
        e.setCategoria(workshop);
        e.setOrganizador(organizador);
        e.setDataInicio(inicio);
        e.setDataFim(inicio.plusDays(2));
        e.setStatus(StatusEvento.ENCERRADO);
        e.setLocal("Laboratório 3");

        Atividade a1 = criarAtividade(
                "Palestra: Clean Architecture", TipoAtividade.PALESTRA, "Prof. A",
                inicio.atTime(14, 0), inicio.atTime(16, 0), 2, 1, e);
        Atividade a2 = criarAtividade(
                "Minicurso: DDD na prática", TipoAtividade.MINICURSO, "Prof. B",
                inicio.plusDays(1).atTime(14, 0), inicio.plusDays(1).atTime(17, 0), 3, 2, e);

        e.getAtividades().add(a1);
        e.getAtividades().add(a2);

        eventoRepository.save(e);

        // Inscrição do participante com presença na atividade a1
        Usuario participante = usuarioRepository.findByEmail("participante@eventif.local")
                .orElseThrow(() -> new IllegalStateException("Participante não encontrado"));

        if (!inscricaoRepository.existsByUsuarioIdAndAtividadeId(
                participante.getId(), a1.getId())) {
            Inscricao i = new Inscricao();
            i.setUsuario(participante);
            i.setAtividade(a1);
            i.setDataHora(LocalDateTime.now().minusDays(9));
            i.setPresente(true);
            inscricaoRepository.save(i);
        }
    }

    private Atividade criarAtividade(String titulo, TipoAtividade tipo, String ministrante,
                                     LocalDateTime inicio, LocalDateTime fim,
                                     int carga, int vagas, Evento evento) {
        Atividade a = new Atividade();
        a.setTitulo(titulo);
        a.setTipo(tipo);
        a.setMinistrante(ministrante);
        a.setInicio(inicio);
        a.setFim(fim);
        a.setCargaHoraria(carga);
        a.setVagas(vagas);
        a.setEvento(evento);
        return a;
    }
}