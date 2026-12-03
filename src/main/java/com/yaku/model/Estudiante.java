package com.yaku.model;

public class Estudiante {

    private String id;
    private String nombre;
    private String apellido;
    private String telefono;
    /** Nivel (id del nodo en el arbol de programas), o null si aun no tiene. */
    private Integer nivelId;

    public Estudiante(String id, String nombre, String apellido, String telefono) {
        this(id, nombre, apellido, telefono, null);
    }

    public Estudiante(String id, String nombre, String apellido, String telefono, Integer nivelId) {
        this.id = id;
        this.nombre = nombre;
        this.apellido = apellido;
        this.telefono = telefono;
        this.nivelId = nivelId;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public String getApellido() { return apellido; }
    public void setApellido(String apellido) { this.apellido = apellido; }

    public String getTelefono() { return telefono; }
    public void setTelefono(String telefono) { this.telefono = telefono; }

    public Integer getNivelId() { return nivelId; }
    public void setNivelId(Integer nivelId) { this.nivelId = nivelId; }

    @Override
    public String toString() {
        return String.format("[%s] %s %s | Tel: %s", id, nombre, apellido, telefono);
    }
}
