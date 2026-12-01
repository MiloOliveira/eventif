package br.edu.ifce.eventif.dto;

import java.time.LocalDateTime;

public class ListaEsperaDTO {

    private Long atividadeId;
    private String atividadeTitulo;
    private Long eventoId;
    private String eventoTitulo;
    private LocalDateTime dataEntrada;
    private Integer posicao;

    public Long getAtividadeId() {
        return atividadeId;
    }

    public void setAtividadeId(Long atividadeId) {
        this.atividadeId = atividadeId;
    }

    public String getAtividadeTitulo() {
        return atividadeTitulo;
    }

    public void setAtividadeTitulo(String atividadeTitulo) {
        this.atividadeTitulo = atividadeTitulo;
    }

    public Long getEventoId() {
        return eventoId;
    }

    public void setEventoId(Long eventoId) {
        this.eventoId = eventoId;
    }

    public String getEventoTitulo() {
        return eventoTitulo;
    }

    public void setEventoTitulo(String eventoTitulo) {
        this.eventoTitulo = eventoTitulo;
    }

    public LocalDateTime getDataEntrada() {
        return dataEntrada;
    }

    public void setDataEntrada(LocalDateTime dataEntrada) {
        this.dataEntrada = dataEntrada;
    }

    public Integer getPosicao() {
        return posicao;
    }

    public void setPosicao(Integer posicao) {
        this.posicao = posicao;
    }
}