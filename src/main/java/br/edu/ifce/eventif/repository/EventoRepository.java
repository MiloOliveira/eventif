package br.edu.ifce.eventif.repository;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import br.edu.ifce.eventif.domain.entity.Evento;
import br.edu.ifce.eventif.domain.enums.StatusEvento;

public interface EventoRepository extends JpaRepository<Evento, Long> {

    Page<Evento> findByStatus(StatusEvento status, Pageable pageable);

    Page<Evento> findByStatusAndCategoriaId(StatusEvento status, Long categoriaId, Pageable pageable);

    Page<Evento> findByOrganizadorId(Long organizadorId, Pageable pageable);

    long countByCategoriaId(Long categoriaId);

    boolean existsByOrganizadorId(Long organizadorId);

    List<Evento> findByOrganizadorIdOrderByDataInicioDesc(Long organizadorId);

    List<Evento> findByOrganizadorIdAndStatusNotOrderByDataInicioDesc(
            Long organizadorId, StatusEvento status);

    boolean existsByTitulo(String titulo);
}