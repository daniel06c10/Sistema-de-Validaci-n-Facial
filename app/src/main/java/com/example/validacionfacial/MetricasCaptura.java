package com.example.validacionfacial;

// Tiempos y memoria medidos durante una captura guiada de imágenes de prueba
public final class MetricasCaptura {

    public final float msCargaModelo;
    public final float msDeteccionProm;   // promedio por fotograma analizado
    public final float msEmbeddingProm;   // promedio por pose
    public final float msCapturaTotal;    // incluye el movimiento del usuario
    public final int memPssKb;            // memoria real del proceso, incluida la nativa
    public final int memHeapKb;           // montón de Java

    public MetricasCaptura(float msCargaModelo, float msDeteccionProm, float msEmbeddingProm,
                           float msCapturaTotal, int memPssKb, int memHeapKb) {
        this.msCargaModelo = msCargaModelo;
        this.msDeteccionProm = msDeteccionProm;
        this.msEmbeddingProm = msEmbeddingProm;
        this.msCapturaTotal = msCapturaTotal;
        this.memPssKb = memPssKb;
        this.memHeapKb = memHeapKb;
    }
}
