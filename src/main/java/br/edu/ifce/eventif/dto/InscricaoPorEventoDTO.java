// src/main/java/br/edu/ifce/eventif/dto/InscricaoPorEventoDTO.java
package br.edu.ifce.eventif.dto;

import java.util.List;

import br.edu.ifce.eventif.domain.entity.Evento;
import br.edu.ifce.eventif.domain.entity.Inscricao;

public class InscricaoPorEventoDTO {

    private Evento evento;
    private List<Inscricao> inscricoes;
    private int cargaHorariaTotalComPresenca;
    private boolean podeEmitirCertificado;

    public InscricaoPorEventoDTO() {
    }

    public InscricaoPorEventoDTO(Evento evento,
                                 List<Inscricao> inscricoes,
                                 int cargaHorariaTotalComPresenca,
                                 boolean podeEmitirCertificado) {
        this.evento = evento;
        this.inscricoes = inscricoes;
        this.cargaHorariaTotalComPresenca = cargaHorariaTotalComPresenca;
        this.podeEmitirCertificado = podeEmitirCertificado;
    }

    public Evento getEvento() {
        return evento;
    }

    public void setEvento(Evento evento) {
        this.evento = evento;
    }

    public List<Inscricao> getInscricoes() {
        return inscricoes;
    }

    public void setInscricoes(List<Inscricao> inscricoes) {
        this.inscricoes = inscricoes;
    }

    public int getCargaHorariaTotalComPresenca() {
        return cargaHorariaTotalComPresenca;
    }

    public void setCargaHorariaTotalComPresenca(int cargaHorariaTotalComPresenca) {
        this.cargaHorariaTotalComPresenca = cargaHorariaTotalComPresenca;
    }

    public boolean isPodeEmitirCertificado() {
        return podeEmitirCertificado;
    }

    public void setPodeEmitirCertificado(boolean podeEmitirCertificado) {
        this.podeEmitirCertificado = podeEmitirCertificado;
    }
}