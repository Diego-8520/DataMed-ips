package com.clinica.medica.infrastructure.adapters.output.persistence.entities;

import com.clinica.medica.domain.model.EstadoAfiliacion;
import com.clinica.medica.domain.model.TipoDocumento;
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
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

import java.time.LocalDate;

@Entity
@Table(name = "pacientes")
public class PacienteEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_documento", nullable = false)
    private TipoDocumento tipoDocumento;
    @Column(name = "numero_documento", nullable = false)
    private String numeroDocumento;
    @Column(nullable = false)
    private String nombres;
    @Column(nullable = false)
    private String apellidos;
    @Column(name = "fecha_nacimiento", nullable = false)
    private LocalDate fechaNacimiento;
    private String telefono;
    private String direccion;
    private String email;
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "eps_id", nullable = false)
    private EpsEntity eps;
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "usuario_id", unique = true)
    private UsuarioEntity usuario;
    @Enumerated(EnumType.STRING)
    @Column(name = "estado_afiliacion", nullable = false)
    private EstadoAfiliacion estadoAfiliacion;
    @Column(nullable = false)
    private Boolean activo = true;

    protected PacienteEntity() {}

    public PacienteEntity(Long id, TipoDocumento tipoDocumento, String numeroDocumento,
            String nombres, String apellidos, LocalDate fechaNacimiento, String telefono,
            String direccion, String email, EpsEntity eps, UsuarioEntity usuario,
            EstadoAfiliacion estadoAfiliacion, Boolean activo) {
        this.id = id;
        this.tipoDocumento = tipoDocumento;
        this.numeroDocumento = numeroDocumento;
        this.nombres = nombres;
        this.apellidos = apellidos;
        this.fechaNacimiento = fechaNacimiento;
        this.telefono = telefono;
        this.direccion = direccion;
        this.email = email;
        this.eps = eps;
        this.usuario = usuario;
        this.estadoAfiliacion = estadoAfiliacion;
        this.activo = activo;
    }

    public Long getId() { return id; }
    public TipoDocumento getTipoDocumento() { return tipoDocumento; }
    public String getNumeroDocumento() { return numeroDocumento; }
    public String getNombres() { return nombres; }
    public String getApellidos() { return apellidos; }
    public LocalDate getFechaNacimiento() { return fechaNacimiento; }
    public String getTelefono() { return telefono; }
    public String getDireccion() { return direccion; }
    public String getEmail() { return email; }
    public EpsEntity getEps() { return eps; }
    public UsuarioEntity getUsuario() { return usuario; }
    public EstadoAfiliacion getEstadoAfiliacion() { return estadoAfiliacion; }
    public Boolean getActivo() { return activo; }
}
