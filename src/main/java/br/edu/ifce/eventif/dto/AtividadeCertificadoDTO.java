// src/main/java/br/edu/ifce/eventif/dto/AtividadeCertificadoDTO.java
package br.edu.ifce.eventif.dto;

import br.edu.ifce.eventif.domain.enums.TipoAtividade;

public class AtividadeCertificadoDTO {

    private Long id;
    private String titulo;
    private TipoAtividade tipo;
    private String ministrante;
    private Integer cargaHoraria;

    public AtividadeCertificadoDTO() {
    }

    public AtividadeCertificadoDTO(Long id,
                                   String titulo,
                                   TipoAtividade tipo,
                                   String ministrante,
                                   Integer cargaHoraria) {
        this.id = id;
        this.titulo = titulo;
        this.tipo = tipo;
        this.ministrante = ministrante;
        this.cargaHoraria = cargaHoraria;
    }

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

    public Integer getCargaHoraria() {
        return cargaHoraria;
    }

    public void setCargaHoraria(Integer cargaHoraria) {
        this.cargaHoraria = cargaHoraria;
    }
}