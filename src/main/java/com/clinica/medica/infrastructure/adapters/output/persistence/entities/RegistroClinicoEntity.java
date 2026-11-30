package com.clinica.medica.infrastructure.adapters.output.persistence.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import org.hibernate.annotations.Immutable;

import java.time.LocalDateTime;

@Entity
@Immutable
@Table(name = "registros_clinicos")
public class RegistroClinicoEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    /** Un registro por cita; los registros nunca se borran, así que el índice único no choca. */
    @OneToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "cita_id", nullable = false, unique = true)
    private CitaEntity cita;
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "paciente_id", nullable = false)
    private PacienteEntity paciente;
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "medico_id", nullable = false)
    private MedicoEntity medico;
    @Column(name = "fecha_atencion", nullable = false)
    private LocalDateTime fechaAtencion;
    @Column(name = "motivo_consulta", nullable = false, columnDefinition = "text")
    private String motivoConsulta;
    @Column(name = "examen_fisico", columnDefinition = "text")
    private String examenFisico;
    @Column(nullable = false, columnDefinition = "text")
    private String diagnostico;
    @Column(name = "codigo_cie10", length = 10)
    private String codigoCie10;
    @Column(nullable = false, columnDefinition = "text")
    private String tratamiento;
    @Column(columnDefinition = "text")
    private String observaciones;
    @Column(name = "creado_en", nullable = false)
    private LocalDateTime creadoEn;

    protected RegistroClinicoEntity() {}

    public RegistroClinicoEntity(Long id, CitaEntity cita, PacienteEntity paciente, MedicoEntity medico,
            LocalDateTime fechaAtencion, String motivoConsulta, String examenFisico, String diagnostico,
            String codigoCie10, String tratamiento, String observaciones, LocalDateTime creadoEn) {
        this.id = id;
        this.cita = cita;
        this.paciente = paciente;
        this.medico = medico;
        this.fechaAtencion = fechaAtencion;
        this.motivoConsulta = motivoConsulta;
        this.examenFisico = examenFisico;
        this.diagnostico = diagnostico;
        this.codigoCie10 = codigoCie10;
        this.tratamiento = tratamiento;
        this.observaciones = observaciones;
        this.creadoEn = creadoEn;
    }

    public Long getId() { return id; }
    public CitaEntity getCita() { return cita; }
    public PacienteEntity getPaciente() { return paciente; }
    public MedicoEntity getMedico() { return medico; }
    public LocalDateTime getFechaAtencion() { return fechaAtencion; }
    public String getMotivoConsulta() { return motivoConsulta; }
    public String getExamenFisico() { return examenFisico; }
    public String getDiagnostico() { return diagnostico; }
    public String getCodigoCie10() { return codigoCie10; }
    public String getTratamiento() { return tratamiento; }
    public String getObservaciones() { return observaciones; }
    public LocalDateTime getCreadoEn() { return creadoEn; }
}
