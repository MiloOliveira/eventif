package br.edu.ifce.eventif.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import br.edu.ifce.eventif.domain.entity.ListaEspera;

public interface ListaEsperaRepository extends JpaRepository<ListaEspera, Long> {

    List<ListaEspera> findByAtividadeIdOrderByDataHoraAsc(Long atividadeId);

    List<ListaEspera> findByUsuarioIdOrderByDataHoraDesc(Long usuarioId);

    boolean existsByUsuarioIdAndAtividadeId(Long usuarioId, Long atividadeId);

    Optional<ListaEspera> findByUsuarioIdAndAtividadeId(Long usuarioId, Long atividadeId);
}