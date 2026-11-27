package com.example.validacionfacial;

// Exige que la pose se mantenga válida de forma continua durante un tiempo antes de capturar.
// Es Java puro: el instante actual se recibe como parámetro, para poder probarlo sin reloj real.
public class EstabilizadorPose {

    private final long duracionRequeridaMs;
    private long inicioMs = -1;

    public EstabilizadorPose(long duracionRequeridaMs) {
        if (duracionRequeridaMs <= 0) {
            throw new IllegalArgumentException("La duración debe ser positiva");
        }
        this.duracionRequeridaMs = duracionRequeridaMs;
    }

    // Devuelve true cuando la pose ha estado válida de forma continua el tiempo requerido.
    // Cualquier fotograma no válido reinicia la cuenta.
    public boolean actualizar(boolean poseValida, long ahoraMs) {
        if (!poseValida) {
            inicioMs = -1;
            return false;
        }
        if (inicioMs < 0) {
            inicioMs = ahoraMs;
        }
        return ahoraMs - inicioMs >= duracionRequeridaMs;
    }

    // Avance de 0 a 1, para mostrarlo en la barra de progreso
    public float progreso(long ahoraMs) {
        if (inicioMs < 0) {
            return 0f;
        }
        return Math.min(1f, (ahoraMs - inicioMs) / (float) duracionRequeridaMs);
    }

    public void reiniciar() {
        inicioMs = -1;
    }
}
