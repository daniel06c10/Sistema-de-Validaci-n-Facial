package com.example.validacionfacial;

import android.os.Debug;

// Mide la memoria de la app en el momento de la llamada
public final class MedidorMemoria {

    private MedidorMemoria() {
    }

    // PSS: la parte de memoria que el proceso usa realmente (incluye la nativa: TensorFlow, cámara)
    public static int memoriaPssKb() {
        Debug.MemoryInfo info = new Debug.MemoryInfo();
        Debug.getMemoryInfo(info);
        return info.getTotalPss();
    }

    // Memoria del montón de Java en uso
    public static int memoriaHeapKb() {
        Runtime runtime = Runtime.getRuntime();
        return (int) ((runtime.totalMemory() - runtime.freeMemory()) / 1024);
    }
}