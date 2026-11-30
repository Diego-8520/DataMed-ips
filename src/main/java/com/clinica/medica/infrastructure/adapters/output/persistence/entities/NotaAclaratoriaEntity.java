package com.clinica.medica.infrastructure.adapters.output.persistence.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import org.hibernate.annotations.Immutable;

import java.time.LocalDateTime;

@Entity
@Immutable
@Table(name = "notas_aclaratorias")
public class NotaAclaratoriaEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "registro_id", nullable = false)
    private RegistroClinicoEntity registro;
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "medico_id", nullable = false)
    private MedicoEntity medico;
    @Column(nullable = false, columnDefinition = "text")
    private String contenido;
    @Column(name = "creado_en", nullable = false)
    private LocalDateTime creadoEn;

    protected NotaAclaratoriaEntity() {}

    public NotaAclaratoriaEntity(Long id, RegistroClinicoEntity registro, MedicoEntity medico, String contenido,
            LocalDateTime creadoEn) {
        this.id = id;
        this.registro = registro;
        this.medico = medico;
        this.contenido = contenido;
        this.creadoEn = creadoEn;
    }

    public Long getId() { return id; }
    public RegistroClinicoEntity getRegistro() { return registro; }
    public MedicoEntity getMedico() { return medico; }
    public String getContenido() { return contenido; }
    public LocalDateTime getCreadoEn() { return creadoEn; }
}
