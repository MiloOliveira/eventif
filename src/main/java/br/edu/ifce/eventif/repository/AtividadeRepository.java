package br.edu.ifce.eventif.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import br.edu.ifce.eventif.domain.entity.Atividade;

public interface AtividadeRepository extends JpaRepository<Atividade, Long> {

    List<Atividade> findByEventoIdOrderByInicioAsc(Long eventoId);
}