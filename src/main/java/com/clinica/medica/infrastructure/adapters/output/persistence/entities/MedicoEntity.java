package com.clinica.medica.infrastructure.adapters.output.persistence.entities;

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
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "medicos")
public class MedicoEntity {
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
    @Column(name = "tarjeta_profesional", nullable = false)
    private String tarjetaProfesional;
    private String telefono;
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "usuario_id", nullable = false)
    private UsuarioEntity usuario;
    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(
            name = "medico_especialidades",
            joinColumns = @JoinColumn(name = "medico_id"),
            inverseJoinColumns = @JoinColumn(name = "especialidad_id"))
    private Set<EspecialidadEntity> especialidades = new HashSet<>();
    @Column(nullable = false)
    private Boolean activo = true;

    protected MedicoEntity() {}

    public MedicoEntity(Long id, TipoDocumento tipoDocumento, String numeroDocumento, String nombres,
            String apellidos, String tarjetaProfesional, String telefono, UsuarioEntity usuario,
            Set<EspecialidadEntity> especialidades, Boolean activo) {
        this.id = id;
        this.tipoDocumento = tipoDocumento;
        this.numeroDocumento = numeroDocumento;
        this.nombres = nombres;
        this.apellidos = apellidos;
        this.tarjetaProfesional = tarjetaProfesional;
        this.telefono = telefono;
        this.usuario = usuario;
        this.especialidades = new HashSet<>(especialidades);
        this.activo = activo;
    }

    public Long getId() { return id; }
    public TipoDocumento getTipoDocumento() { return tipoDocumento; }
    public String getNumeroDocumento() { return numeroDocumento; }
    public String getNombres() { return nombres; }
    public String getApellidos() { return apellidos; }
    public String getTarjetaProfesional() { return tarjetaProfesional; }
    public String getTelefono() { return telefono; }
    public UsuarioEntity getUsuario() { return usuario; }
    public Set<EspecialidadEntity> getEspecialidades() { return especialidades; }
    public Boolean getActivo() { return activo; }
}
