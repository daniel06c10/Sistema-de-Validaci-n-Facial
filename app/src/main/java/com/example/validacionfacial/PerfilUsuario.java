package com.example.validacionfacial;

// Datos del usuario que se guardan cifrados. Es inmutable: los arreglos se copian al entrar y al salir.
public final class PerfilUsuario {

    private final String nombreCompleto;
    private final int versionConsentimiento;
    private final long fechaConsentimientoMs;
    private final float[][] embeddings; // vacío hasta que se capturan las referencias

    public PerfilUsuario(String nombreCompleto, int versionConsentimiento,
                         long fechaConsentimientoMs, float[][] embeddings) {
        if (nombreCompleto == null || nombreCompleto.trim().isEmpty()) {
            throw new IllegalArgumentException("El nombre completo es obligatorio");
        }
        this.nombreCompleto = nombreCompleto.trim();
        this.versionConsentimiento = versionConsentimiento;
        this.fechaConsentimientoMs = fechaConsentimientoMs;
        this.embeddings = copiar(embeddings == null ? new float[0][] : embeddings);
    }

    public String nombreCompleto() {
        return nombreCompleto;
    }

    public int versionConsentimiento() {
        return versionConsentimiento;
    }

    public long fechaConsentimientoMs() {
        return fechaConsentimientoMs;
    }

    public int cantidadEmbeddings() {
        return embeddings.length;
    }

    public float[][] embeddings() {
        return copiar(embeddings);
    }

    // Devuelve un perfil nuevo con los embeddings indicados (se usará al registrar las referencias)
    public PerfilUsuario conEmbeddings(float[][] nuevosEmbeddings) {
        return new PerfilUsuario(nombreCompleto, versionConsentimiento, fechaConsentimientoMs, nuevosEmbeddings);
    }

    private static float[][] copiar(float[][] origen) {
        float[][] copia = new float[origen.length][];
        for (int i = 0; i < origen.length; i++) {
            copia[i] = origen[i].clone();
        }
        return copia;
    }
}
