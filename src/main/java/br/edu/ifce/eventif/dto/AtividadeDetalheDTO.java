// src/main/java/br/edu/ifce/eventif/dto/AtividadeDetalheDTO.java
package br.edu.ifce.eventif.dto;

import java.time.LocalDateTime;

import br.edu.ifce.eventif.domain.enums.TipoAtividade;

public class AtividadeDetalheDTO {

    private Long id;
    private String titulo;
    private TipoAtividade tipo;
    private String ministrante;
    private LocalDateTime inicio;
    private LocalDateTime fim;
    private Integer cargaHoraria;
    private Integer vagas;
    private Integer vagasRestantes;
    private boolean jaInscrito;
    private Long inscricaoId;
    private boolean podeCancelar;
    private boolean emListaEspera;
    private Integer posicaoListaEspera;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getTitulo() {
        return titulo;
    }

    public void setTitulo(String titulo) {
        this.titulo = titulo;
    }

    public TipoAtividade getTipo() {
        return tipo;
    }

    public void setTipo(TipoAtividade tipo) {
        this.tipo = tipo;
    }

    public String getMinistrante() {
        return ministrante;
    }

    public void setMinistrante(String ministrante) {
        this.ministrante = ministrante;
    }

    public LocalDateTime getInicio() {
        return inicio;
    }

    public void setInicio(LocalDateTime inicio) {
        this.inicio = inicio;
    }

    public LocalDateTime getFim() {
        return fim;
    }

    public void setFim(LocalDateTime fim) {
        this.fim = fim;
    }

    public Integer getCargaHoraria() {
        return cargaHoraria;
    }

    public void setCargaHoraria(Integer cargaHoraria) {
        this.cargaHoraria = cargaHoraria;
    }

    public Integer getVagas() {
        return vagas;
    }

    public void setVagas(Integer vagas) {
        this.vagas = vagas;
    }

    public Integer getVagasRestantes() {
        return vagasRestantes;
    }

    public void setVagasRestantes(Integer vagasRestantes) {
        this.vagasRestantes = vagasRestantes;
    }

    public boolean isJaInscrito() {
        return jaInscrito;
    }

    public void setJaInscrito(boolean jaInscrito) {
        this.jaInscrito = jaInscrito;
    }

    public Long getInscricaoId() {
        return inscricaoId;
    }

    public void setInscricaoId(Long inscricaoId) {
        this.inscricaoId = inscricaoId;
    }

    public boolean isPodeCancelar() {
        return podeCancelar;
    }

    public void setPodeCancelar(boolean podeCancelar) {
        this.podeCancelar = podeCancelar;
    }

    public boolean isEmListaEspera() {
        return emListaEspera;
    }

    public void setEmListaEspera(boolean emListaEspera) {
        this.emListaEspera = emListaEspera;
    }

    public Integer getPosicaoListaEspera() {
        return posicaoListaEspera;
    }

    public void setPosicaoListaEspera(Integer posicaoListaEspera) {
        this.posicaoListaEspera = posicaoListaEspera;
    }
}