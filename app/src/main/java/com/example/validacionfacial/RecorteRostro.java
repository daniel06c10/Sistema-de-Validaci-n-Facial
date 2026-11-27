package com.example.validacionfacial;

import android.graphics.Bitmap;
import android.graphics.Matrix;
import android.graphics.Rect;

import androidx.camera.core.ImageProxy;

// Recorte común del rostro: cuadrado, con margen y a la resolución de entrada del modelo.
// Lo usan el registro de poses y la validación, para que ambos pasen por el mismo proceso.
public final class RecorteRostro {

    public static final int TAM_ENTRADA = 112;
    // Margen añadido a cada lado del recuadro (0.1 = 10 % por lado, 20 % en total)
    private static final float MARGEN = 0.1f;

    private RecorteRostro() {
    }

    // Convierte el fotograma en un Bitmap derecho y recorta el rostro indicado
    public static Bitmap desdeFotograma(ImageProxy fotograma, int rotacion, Rect caja) {
        Bitmap original = fotograma.toBitmap();
        Matrix matriz = new Matrix();
        matriz.postRotate(rotacion);
        Bitmap derecho = Bitmap.createBitmap(
                original, 0, 0, original.getWidth(), original.getHeight(), matriz, true);
        return recortar(derecho, caja);
    }

    public static Bitmap recortar(Bitmap fuente, Rect caja) {
        // Lado del cuadrado: el lado mayor del recuadro más el margen
        int lado = (int) (Math.max(caja.width(), caja.height()) * (1f + 2f * MARGEN));
        lado = Math.min(lado, Math.min(fuente.getWidth(), fuente.getHeight()));

        // Cuadrado centrado en el rostro, sin salirse de la imagen
        int x = caja.centerX() - lado / 2;
        int y = caja.centerY() - lado / 2;
        x = Math.max(0, Math.min(x, fuente.getWidth() - lado));
        y = Math.max(0, Math.min(y, fuente.getHeight() - lado));

        Bitmap recorte = Bitmap.createBitmap(fuente, x, y, lado, lado);
        return Bitmap.createScaledBitmap(recorte, TAM_ENTRADA, TAM_ENTRADA, true);
    }
}
