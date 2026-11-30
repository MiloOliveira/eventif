// src/main/java/br/edu/ifce/eventif/dto/CertificadoDTO.java
package br.edu.ifce.eventif.dto;

import java.time.LocalDate;
import java.util.List;

public class CertificadoDTO {

    private String nomeParticipante;
    private String emailParticipante;
    private String nomeEvento;
    private String localEvento;
    private LocalDate dataInicio;
    private LocalDate dataFim;
    private List<AtividadeCertificadoDTO> atividades;
    private int cargaHorariaTotal;
    private LocalDate dataEmissao;

    public CertificadoDTO() {
    }

    public CertificadoDTO(String nomeParticipante,
                          String emailParticipante,
                          String nomeEvento,
                          String localEvento,
                          LocalDate dataInicio,
                          LocalDate dataFim,
                          List<AtividadeCertificadoDTO> atividades,
                          int cargaHorariaTotal,
                          LocalDate dataEmissao) {
        this.nomeParticipante = nomeParticipante;
        this.emailParticipante = emailParticipante;
        this.nomeEvento = nomeEvento;
        this.localEvento = localEvento;
        this.dataInicio = dataInicio;
        this.dataFim = dataFim;
        this.atividades = atividades;
        this.cargaHorariaTotal = cargaHorariaTotal;
        this.dataEmissao = dataEmissao;
    }

    public String getNomeParticipante() {
        return nomeParticipante;
    }

    public void setNomeParticipante(String nomeParticipante) {
        this.nomeParticipante = nomeParticipante;
    }

    public String getEmailParticipante() {
        return emailParticipante;
    }

    public void setEmailParticipante(String emailParticipante) {
        this.emailParticipante = emailParticipante;
    }

    public String getNomeEvento() {
        return nomeEvento;
    }

    public void setNomeEvento(String nomeEvento) {
        this.nomeEvento = nomeEvento;
    }

    public String getLocalEvento() {
        return localEvento;
    }

    public void setLocalEvento(String localEvento) {
        this.localEvento = localEvento;
    }

    public LocalDate getDataInicio() {
        return dataInicio;
    }

    public void setDataInicio(LocalDate dataInicio) {
        this.dataInicio = dataInicio;
    }

    public LocalDate getDataFim() {
        return dataFim;
    }

    public void setDataFim(LocalDate dataFim) {
        this.dataFim = dataFim;
    }

    public List<AtividadeCertificadoDTO> getAtividades() {
        return atividades;
    }

    public void setAtividades(List<AtividadeCertificadoDTO> atividades) {
        this.atividades = atividades;
    }

    public int getCargaHorariaTotal() {
        return cargaHorariaTotal;
    }

    public void setCargaHorariaTotal(int cargaHorariaTotal) {
        this.cargaHorariaTotal = cargaHorariaTotal;
    }

    public LocalDate getDataEmissao() {
        return dataEmissao;
    }

    public void setDataEmissao(LocalDate dataEmissao) {
        this.dataEmissao = dataEmissao;
    }
}