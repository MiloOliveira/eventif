// src/main/java/br/edu/ifce/eventif/repository/InscricaoRepository.java
package br.edu.ifce.eventif.repository;

import java.util.List;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import br.edu.ifce.eventif.domain.entity.Inscricao;

public interface InscricaoRepository extends JpaRepository<Inscricao, Long> {

    List<Inscricao> findByUsuarioId(Long usuarioId);

    boolean existsByUsuarioIdAndAtividadeId(Long usuarioId, Long atividadeId);

    long countByAtividadeId(Long atividadeId);

    List<Inscricao> findByAtividadeId(Long atividadeId);

    List<Inscricao> findByAtividadeIdOrderByDataHoraAsc(Long atividadeId);

    List<Inscricao> findByUsuarioIdAndAtividadeEventoId(Long usuarioId, Long eventoId);

    @EntityGraph(attributePaths = {"atividade", "atividade.evento"})
    List<Inscricao> findByUsuarioIdOrderByDataHoraDesc(Long usuarioId);

    @EntityGraph(attributePaths = {"atividade"})
    List<Inscricao> findByUsuarioIdAndAtividadeEventoIdAndPresenteTrue(Long usuarioId, Long eventoId);
}