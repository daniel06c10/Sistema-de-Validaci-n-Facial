package com.example.validacionfacial;

// Los desafíos activos que puede pedir la prueba de vida
public enum TipoDesafio {
    PARPADEO("Parpadea una vez"),
    GIRO_IZQUIERDA("Gira la cabeza hacia tu izquierda"),
    GIRO_DERECHA("Gira la cabeza hacia tu derecha");

    private final String instruccion;

    TipoDesafio(String instruccion) {
        this.instruccion = instruccion;
    }

    public String instruccion() {
        return instruccion;
    }
}
