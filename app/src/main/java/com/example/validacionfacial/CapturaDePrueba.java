package com.example.validacionfacial;

import android.graphics.Bitmap;

// Imágenes, plantillas, métricas y resultado de la prueba de vida de la sesión de captura actual.
// Solo viven en memoria: nunca se guardan en disco y se descartan al validar,
// al cancelar, al cerrar sesión y al salir de la aplicación.
public final class CapturaDePrueba {

    private static Bitmap[] recortes;
    private static float[][] embeddings;
    private static MetricasCaptura metricas;
    private static InfoLiveness vida;

    private CapturaDePrueba() {
    }

    // Sesión completa: la prueba de vida se superó y hay una imagen y una plantilla por pose
    public static synchronized void guardar(Bitmap[] nuevosRecortes, float[][] nuevosEmbeddings,
                                            MetricasCaptura nuevasMetricas, InfoLiveness nuevaVida) {
        recortes = nuevosRecortes.clone();
        embeddings = nuevosEmbeddings.clone();
        metricas = nuevasMetricas;
        vida = nuevaVida;
    }

    // Sesión interrumpida por la prueba de vida: no hay imágenes ni plantillas
    public static synchronized void guardarSoloVida(InfoLiveness nuevaVida, MetricasCaptura nuevasMetricas) {
        recortes = null;
        embeddings = null;
        metricas = nuevasMetricas;
        vida = nuevaVida;
    }

    // true si hay una imagen y una plantilla para cada pose
    public static synchronized boolean estaCompleta() {
        int total = Pose.values().length;
        if (recortes == null || embeddings == null
                || recortes.length != total || embeddings.length != total) {
            return false;
        }
        for (int i = 0; i < total; i++) {
            if (recortes[i] == null || embeddings[i] == null) {
                return false;
            }
        }
        return true;
    }

    public static synchronized Bitmap recorte(Pose pose) {
        return recortes == null ? null : recortes[pose.ordinal()];
    }

    public static synchronized float[] embedding(Pose pose) {
        return embeddings == null ? null : embeddings[pose.ordinal()];
    }

    public static synchronized MetricasCaptura metricas() {
        return metricas;
    }

    public static synchronized InfoLiveness vida() {
        return vida;
    }

    public static synchronized void limpiar() {
        recortes = null;
        embeddings = null;
        metricas = null;
        vida = null;
    }
}