package com.example.validacionfacial;

// Las tres poses del registro y de la validación, en el orden en que se piden
public enum Pose {
    FRONTAL("Frontal"),
    IZQUIERDA("Izquierda"),
    DERECHA("Derecha");

    private final String nombre;

    Pose(String nombre) {
        this.nombre = nombre;
    }

    public String nombre() {
        return nombre;
    }
}
