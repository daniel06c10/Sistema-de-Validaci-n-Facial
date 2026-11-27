package com.example.validacionfacial;

import android.content.Context;
import android.graphics.Bitmap;
import android.util.Log;

import org.tensorflow.lite.DataType;
import org.tensorflow.lite.Interpreter;
import org.tensorflow.lite.Tensor;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Arrays;

// Carga el modelo de reconocimiento facial y genera embeddings.
public class ModeloFacial {

    private static final String TAG = "ModeloFacial";

    // Normalización de píxeles: (valor - MEDIA) / DESVIACION.
    // Valores provisionales: se validan con pruebas reales.
    // Alternativa si los resultados no tienen sentido: MEDIA = 0 y DESVIACION = 255.
    private static final float MEDIA_PIXEL = 128f;
    private static final float DESVIACION_PIXEL = 128f;

    private final Interpreter interprete;
    private final String descripcion;
    private final int tamEntrada;
    private final int dimEmbedding;
    private final ByteBuffer bufferEntrada;

    public ModeloFacial(Context contexto, String archivoModelo) throws IOException {
        ByteBuffer modelo = cargarModelo(contexto, archivoModelo);

        Interpreter.Options opciones = new Interpreter.Options();
        opciones.setNumThreads(2);
        interprete = new Interpreter(modelo, opciones);

        Tensor entrada = interprete.getInputTensor(0);
        Tensor salida = interprete.getOutputTensor(0);
        int[] formaEntrada = entrada.shape();
        int[] formaSalida = salida.shape();

        descripcion = "Modelo cargado\n"
                + "Entrada: " + Arrays.toString(formaEntrada) + " " + entrada.dataType() + "\n"
                + "Salida: " + Arrays.toString(formaSalida) + " " + salida.dataType();
        Log.i(TAG, descripcion);

        // Validaciones: [1, alto, ancho, 3] con alto = ancho, valores float, salida [1, N]
        boolean entradaValida = formaEntrada.length == 4
                && formaEntrada[0] == 1
                && formaEntrada[1] == formaEntrada[2]
                && formaEntrada[3] == 3;
        if (!entradaValida) {
            interprete.close();
            throw new IllegalStateException("Forma de entrada inesperada: " + Arrays.toString(formaEntrada));
        }
        if (entrada.dataType() != DataType.FLOAT32) {
            interprete.close();
            throw new IllegalStateException("Tipo de entrada no soportado: " + entrada.dataType());
        }
        if (formaSalida.length != 2 || formaSalida[0] != 1) {
            interprete.close();
            throw new IllegalStateException("Forma de salida inesperada: " + Arrays.toString(formaSalida));
        }

        tamEntrada = formaEntrada[1];
        dimEmbedding = formaSalida[1];

        // Buffer reutilizable: 1 imagen x alto x ancho x 3 canales x 4 bytes por float
        bufferEntrada = ByteBuffer.allocateDirect(tamEntrada * tamEntrada * 3 * 4);
        bufferEntrada.order(ByteOrder.nativeOrder());
    }

    public String descripcion() {
        return descripcion;
    }

    public void cerrar() {
        interprete.close();
    }

    // Convierte un rostro recortado en su embedding (vector normalizado de longitud 1).
    // Debe llamarse desde un solo hilo a la vez.
    public synchronized float[] generarEmbedding(Bitmap rostro) {
        Bitmap imagen = rostro;
        if (rostro.getWidth() != tamEntrada || rostro.getHeight() != tamEntrada) {
            imagen = Bitmap.createScaledBitmap(rostro, tamEntrada, tamEntrada, true);
        }

        // Píxeles -> números normalizados, en orden R, G, B por cada píxel
        int[] pixeles = new int[tamEntrada * tamEntrada];
        imagen.getPixels(pixeles, 0, tamEntrada, 0, 0, tamEntrada, tamEntrada);

        bufferEntrada.rewind();
        for (int pixel : pixeles) {
            float r = (pixel >> 16) & 0xFF;
            float g = (pixel >> 8) & 0xFF;
            float b = pixel & 0xFF;
            bufferEntrada.putFloat((r - MEDIA_PIXEL) / DESVIACION_PIXEL);
            bufferEntrada.putFloat((g - MEDIA_PIXEL) / DESVIACION_PIXEL);
            bufferEntrada.putFloat((b - MEDIA_PIXEL) / DESVIACION_PIXEL);
        }
        bufferEntrada.rewind();

        // Inferencia
        float[][] salida = new float[1][dimEmbedding];
        interprete.run(bufferEntrada, salida);

        return normalizarL2(salida[0]);
    }

    // Similitud coseno entre dos embeddings: 1 = idénticos, 0 = sin relación
    public static float similitudCoseno(float[] a, float[] b) {
        if (a.length != b.length) {
            throw new IllegalArgumentException("Los embeddings tienen distinta dimensión");
        }
        double producto = 0, normaA = 0, normaB = 0;
        for (int i = 0; i < a.length; i++) {
            producto += a[i] * b[i];
            normaA += a[i] * a[i];
            normaB += b[i] * b[i];
        }
        double denominador = Math.sqrt(normaA) * Math.sqrt(normaB);
        return denominador == 0 ? 0f : (float) (producto / denominador);
    }

    private static float[] normalizarL2(float[] v) {
        double suma = 0;
        for (float x : v) {
            suma += x * x;
        }
        double norma = Math.sqrt(suma);
        if (norma == 0) {
            return v;
        }
        float[] resultado = new float[v.length];
        for (int i = 0; i < v.length; i++) {
            resultado[i] = (float) (v[i] / norma);
        }
        return resultado;
    }

    // Lee el archivo desde assets a un buffer directo, que es lo que exige el intérprete
    private static ByteBuffer cargarModelo(Context contexto, String nombreArchivo) throws IOException {
        try (InputStream entrada = contexto.getAssets().open(nombreArchivo)) {
            ByteArrayOutputStream salida = new ByteArrayOutputStream();
            byte[] bloque = new byte[16 * 1024];
            int leidos;
            while ((leidos = entrada.read(bloque)) != -1) {
                salida.write(bloque, 0, leidos);
            }
            byte[] bytes = salida.toByteArray();

            ByteBuffer buffer = ByteBuffer.allocateDirect(bytes.length);
            buffer.order(ByteOrder.nativeOrder());
            buffer.put(bytes);
            buffer.rewind();
            return buffer;
        }
    }
}
