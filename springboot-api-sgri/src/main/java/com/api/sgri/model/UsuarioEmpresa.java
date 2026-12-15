package com.api.sgri.model;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnore;

import jakarta.persistence.*;


import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

@Entity
@Data
@Table(name = "UsuarioEmpresa", uniqueConstraints = {
        @UniqueConstraint(name = "uk_usuario_email", columnNames = "email"),
        @UniqueConstraint(name = "uk_usuario_nombre_usuario", columnNames = "nombre_usuario"),
        @UniqueConstraint(name = "uk_usuario_legajo", columnNames = "legajo")
})
public class UsuarioEmpresa {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "nombre")
    private String nombre;
    @Column(name = "apellido")
    private String apellido;
    @Column(name = "email")
    private String email;

    @ToString.Exclude
    @JsonIgnore
    @Column(name = "password")
    private String password;
    @Column(name = "nombre_usuario")
    private String userName;

    @JsonIgnore
    @Column(name = "legajo")
    private int legajo;
    
    @Column(name = "cargo")
    private String cargo;
    @Column(name = "departamento")
    private String departamento;
    @Column(name = "foto_perfil")
    private String fotoPerfil;

    @JsonIgnore
    @Column(name = "tokens_validos_desde")
    private Instant tokensValidosDesde;


    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    @JsonIgnore
    @OneToMany(mappedBy = "usuarioEmisor", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<Requerimiento> requerimientosEmitidos;


    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    @JsonIgnore
    @OneToMany(mappedBy = "usuarioDestinatario", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<Requerimiento> requerimientosPropietario;


    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    @JsonIgnore
    @OneToMany(mappedBy = "usuarioEmisorComentario", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<Comentario> comentarios;

    public UsuarioEmpresa(){}

    public UsuarioEmpresa(String nombre, String apellido, String email, String password, String userName, int legajo,
            String cargo, String departamento, List<Requerimiento> requerimientosEmitidos,
            List<Requerimiento> requerimientosPropietario, List<Comentario> comentarios) {
        this.nombre = nombre;
        this.apellido = apellido;
        this.email = email;
        this.password = password;
        this.userName = userName;
        this.legajo = legajo;
        this.cargo = cargo;
        this.departamento = departamento;
        this.requerimientosEmitidos = new ArrayList<Requerimiento>();
        this.requerimientosPropietario = new ArrayList<Requerimiento>();
        this.comentarios = new ArrayList<Comentario>();
    };

    public UsuarioEmpresa(String nombre, String apellido, String email, String password, String userName,
        int legajo, String cargo, String departamento) {
        this.nombre = nombre;
        this.apellido = apellido;
        this.email = email;
        this.password = password;
        this.userName = userName;
        this.legajo = legajo;
        this.cargo = cargo;
        this.departamento = departamento;
    }

    
}
