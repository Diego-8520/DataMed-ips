package com.clinica.medica.infrastructure.adapters.output.persistence.entities;

import com.clinica.medica.domain.model.EstadoCita;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.LocalDateTime;

/**
 * bloque_medico y bloque_paciente valen fecha_hora mientras la cita ocupa el bloque
 * (PROGRAMADA o ATENDIDA) y NULL cuando está CANCELADA. Las restricciones únicas sobre
 * ellas impiden la doble reserva en la base de datos sin chocar con citas canceladas.
 */
@Entity
@Table(name = "citas", uniqueConstraints = {
        @UniqueConstraint(name = "uk_cita_bloque_medico", columnNames = {"medico_id", "bloque_medico"}),
        @UniqueConstraint(name = "uk_cita_bloque_paciente", columnNames = {"paciente_id", "bloque_paciente"})
})
public class CitaEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "paciente_id", nullable = false)
    private PacienteEntity paciente;
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "medico_id", nullable = false)
    private MedicoEntity medico;
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "especialidad_id", nullable = false)
    private EspecialidadEntity especialidad;
    @Column(name = "fecha_hora", nullable = false)
    private LocalDateTime fechaHora;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EstadoCita estado;
    @Column(name = "motivo_cancelacion")
    private String motivoCancelacion;
    @Column(name = "bloque_medico")
    private LocalDateTime bloqueMedico;
    @Column(name = "bloque_paciente")
    private LocalDateTime bloquePaciente;

    protected CitaEntity() {}

    public CitaEntity(Long id, PacienteEntity paciente, MedicoEntity medico, EspecialidadEntity especialidad,
            LocalDateTime fechaHora, EstadoCita estado, String motivoCancelacion) {
        this.id = id;
        this.paciente = paciente;
        this.medico = medico;
        this.especialidad = especialidad;
        this.fechaHora = fechaHora;
        this.estado = estado;
        this.motivoCancelacion = motivoCancelacion;
        LocalDateTime bloque = estado == EstadoCita.CANCELADA ? null : fechaHora;
        this.bloqueMedico = bloque;
        this.bloquePaciente = bloque;
    }

    public Long getId() { return id; }
    public PacienteEntity getPaciente() { return paciente; }
    public MedicoEntity getMedico() { return medico; }
    public EspecialidadEntity getEspecialidad() { return especialidad; }
    public LocalDateTime getFechaHora() { return fechaHora; }
    public EstadoCita getEstado() { return estado; }
    public String getMotivoCancelacion() { return motivoCancelacion; }
    public LocalDateTime getBloqueMedico() { return bloqueMedico; }
    public LocalDateTime getBloquePaciente() { return bloquePaciente; }
}
