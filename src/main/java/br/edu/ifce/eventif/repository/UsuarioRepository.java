package br.edu.ifce.eventif.repository;

import br.edu.ifce.eventif.domain.entity.Usuario;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    @EntityGraph(attributePaths = "perfis")
    Optional<Usuario> findByEmail(String email);

    boolean existsByEmail(String email);
}