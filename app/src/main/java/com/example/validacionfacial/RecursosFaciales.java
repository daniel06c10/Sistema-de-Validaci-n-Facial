package com.example.validacionfacial;

import android.content.Context;
import android.os.SystemClock;

import com.google.mlkit.vision.face.FaceDetection;
import com.google.mlkit.vision.face.FaceDetector;
import com.google.mlkit.vision.face.FaceDetectorOptions;

import java.io.IOException;

// Recursos pesados de la app (modelo de embeddings y detectores de rostro): se crean una sola vez
// y se reutilizan en todas las sesiones de captura. Crearlos y cerrarlos en cada sesión dejaba
// memoria nativa sin liberar (unos 20 MB por sesión, medido con dumpsys meminfo).
public final class RecursosFaciales {

    private static final String ARCHIVO_MODELO = "mobilefacenet.tflite";

    private static ModeloFacial modelo;
    private static float msCargaModelo;
    private static FaceDetector detectorRegistro;
    private static FaceDetector detectorValidacion;

    private RecursosFaciales() {
    }

    // El modelo se carga la primera vez que se pide; después se devuelve el mismo
    public static synchronized ModeloFacial modelo(Context contexto) throws IOException {
        if (modelo == null) {
            long inicio = SystemClock.elapsedRealtime();
            modelo = new ModeloFacial(contexto.getApplicationContext(), ARCHIVO_MODELO);
            msCargaModelo = SystemClock.elapsedRealtime() - inicio;
        }
        return modelo;
    }

    // Tiempo de carga en frío del modelo (medido una sola vez, la primera carga)
    public static synchronized float msCargaModelo() {
        return msCargaModelo;
    }

    // Mismo modo preciso calibrado en la etapa 10A. En la validación se añade la probabilidad
    // de ojos abiertos (parpadeo) y el seguimiento del rostro (continuidad de la sesión).
    public static synchronized FaceDetector detector(boolean paraValidacion) {
        if (paraValidacion) {
            if (detectorValidacion == null) {
                detectorValidacion = FaceDetection.getClient(new FaceDetectorOptions.Builder()
                        .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_ACCURATE)
                        .setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_ALL)
                        .enableTracking()
                        .build());
            }
            return detectorValidacion;
        }
        if (detectorRegistro == null) {
            detectorRegistro = FaceDetection.getClient(new FaceDetectorOptions.Builder()
                    .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_ACCURATE)
                    .build());
        }
        return detectorRegistro;
    }
}