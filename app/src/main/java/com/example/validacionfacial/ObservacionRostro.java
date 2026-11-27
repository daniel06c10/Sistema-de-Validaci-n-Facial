package com.example.validacionfacial;

// Lo que se observa en un fotograma, ya separado de ML Kit para poder probar la lógica sin cámara
public final class ObservacionRostro {

    public final int cantidadRostros;
    public final Integer idSeguimiento;   // null si no hay seguimiento
    public final float giroIzquierda;     // positivo = hacia la izquierda del usuario
    public final Float probOjoIzquierdo;  // null si ML Kit no la entrega
    public final Float probOjoDerecho;

    public ObservacionRostro(int cantidadRostros, Integer idSeguimiento, float giroIzquierda,
                             Float probOjoIzquierdo, Float probOjoDerecho) {
        this.cantidadRostros = cantidadRostros;
        this.idSeguimiento = idSeguimiento;
        this.giroIzquierda = giroIzquierda;
        this.probOjoIzquierdo = probOjoIzquierdo;
        this.probOjoDerecho = probOjoDerecho;
    }

    public static ObservacionRostro sinRostro() {
        return new ObservacionRostro(0, null, 0f, null, null);
    }
}