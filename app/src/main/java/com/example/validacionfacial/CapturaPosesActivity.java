package com.example.validacionfacial;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Rect;
import android.os.Bundle;
import android.os.SystemClock;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.OptIn;
import androidx.appcompat.app.AppCompatActivity;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ExperimentalGetImage;
import androidx.camera.core.ImageAnalysis;
import androidx.camera.core.ImageProxy;
import androidx.camera.core.Preview;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.common.util.concurrent.ListenableFuture;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.face.Face;
import com.google.mlkit.vision.face.FaceDetection;
import com.google.mlkit.vision.face.FaceDetector;
import com.google.mlkit.vision.face.FaceDetectorOptions;

import java.io.IOException;
import java.security.SecureRandom;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

// Captura guiada de las tres poses (frontal, izquierda y derecha), con captura automática.
// Dos modos:
//  - MODO_REGISTRO: guarda las tres plantillas como referencias en el perfil cifrado.
//  - MODO_PRUEBA: primero un desafío de prueba de vida (parpadear o girar la cabeza) y después las
//    tres poses; deja imágenes, plantillas y resultado de la prueba de vida en memoria, para validar.
//    Toda la sesión debe hacerla el mismo rostro (identificador de seguimiento de ML Kit).
public class CapturaPosesActivity extends AppCompatActivity {

    public static final String EXTRA_MODO = "modo";
    public static final String MODO_REGISTRO = "registro";
    public static final String MODO_PRUEBA = "prueba";

    // Solo en el modo registro: true si se llega justo después de crear la cuenta (sin sesión
    // iniciada); false si se llega tras iniciar sesión con el registro incompleto.
    public static final String EXTRA_DESDE_REGISTRO = "desde_registro";

    private static final String TAG = "ValidacionFacial";

    private static final long DURACION_ESTABILIDAD_MS = 1000L;
    private static final long PAUSA_ENTRE_POSES_MS = 1200L;
    private static final long MS_PARA_MOSTRAR_CONSEJO = 12_000L;

    // Veces que se permite reiniciar la sesión porque cambió el rostro detectado
    private static final int MAX_REINICIOS_ROSTRO = 2;

    private static final Pose[] POSES = Pose.values();

    private boolean modoPrueba;
    private boolean desdeRegistro;

    private View panelIntro;
    private View panelCaptura;
    private PreviewView previewView;
    private TextView tvPose;
    private TextView tvInstruccion;
    private TextView tvConsejo;
    private ProgressBar pbTiempo;
    private final ProgressBar[] barras = new ProgressBar[POSES.length];

    private FaceDetector detector;
    private ModeloFacial modeloFacial;
    private AlmacenPerfil almacenPerfil;
    private ExecutorService ejecutorAnalisis;
    private ExecutorService ejecutorTrabajo;

    private final ValidadorPose validador = new ValidadorPose();
    private final EstabilizadorPose estabilizador = new EstabilizadorPose(DURACION_ESTABILIDAD_MS);

    // Prueba de vida (solo en MODO_PRUEBA)
    private final SecureRandom azar = new SecureRandom();
    private DesafioLiveness desafio;
    private TipoDesafio tipoDesafio;
    private ContinuidadRostro continuidad;
    private boolean faseVida;
    private long inicioDesafioMs;
    private long msDesafioSuperado;

    private volatile PerfilUsuario perfil;
    private final float[][] embeddings = new float[POSES.length][];
    private final Bitmap[] recortes = new Bitmap[POSES.length];
    private int indicePose = 0;
    private long inicioPoseMs;
    private float msCargaModelo;
    private long inicioCapturaMs;
    private long sumaDeteccionMs;
    private int cuentaDeteccion;
    private final long[] msEmbedding = new long[POSES.length];

    private volatile long ignorarHastaMs = 0;
    private volatile boolean capturaActiva = false;
    private volatile boolean ocupado = false;
    private boolean saliendo = false;

    private final ActivityResultLauncher<String> solicitudPermisoCamara =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), concedido -> {
                if (concedido) {
                    comenzarCaptura();
                } else {
                    Toast.makeText(this, "Se necesita la cámara para capturar tu rostro",
                            Toast.LENGTH_LONG).show();
                    if (modoPrueba) {
                        cancelar();
                    }
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        modoPrueba = MODO_PRUEBA.equals(getIntent().getStringExtra(EXTRA_MODO));
        desdeRegistro = getIntent().getBooleanExtra(EXTRA_DESDE_REGISTRO, false);

        // Solo el registro inicial (justo tras crear la cuenta) se hace sin sesión iniciada
        if ((modoPrueba || !desdeRegistro) && !SesionUsuario.estaActiva()) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }

        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_registro_poses);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.registro_root), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        panelIntro = findViewById(R.id.panelIntro);
        panelCaptura = findViewById(R.id.panelCaptura);
        previewView = findViewById(R.id.previewView);
        tvPose = findViewById(R.id.tvPose);
        tvInstruccion = findViewById(R.id.tvInstruccion);
        tvConsejo = findViewById(R.id.tvConsejo);
        pbTiempo = findViewById(R.id.pbTiempo);
        int[] idsBarras = {R.id.pbPose1, R.id.pbPose2, R.id.pbPose3};
        for (int i = 0; i < barras.length; i++) {
            barras[i] = findViewById(idsBarras[i]);
        }

        Button btnComenzar = findViewById(R.id.btnComenzar);
        Button btnCancelarIntro = findViewById(R.id.btnCancelarIntro);
        Button btnCancelarCaptura = findViewById(R.id.btnCancelarCaptura);
        btnComenzar.setOnClickListener(v -> alPulsarComenzar());
        btnCancelarIntro.setOnClickListener(v -> cancelar());
        btnCancelarCaptura.setOnClickListener(v -> cancelar());

        // El botón Atrás cancela, igual que Cancelar
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                cancelar();
            }
        });

        almacenPerfil = FabricaAlmacen.crearAlmacenPerfil(this);
        ejecutorAnalisis = Executors.newSingleThreadExecutor();
        ejecutorTrabajo = Executors.newSingleThreadExecutor();

        // El detector y el modelo se crean una sola vez para toda la app y se reutilizan
        detector = RecursosFaciales.detector(modoPrueba);

        try {
            modeloFacial = RecursosFaciales.modelo(this);
            msCargaModelo = RecursosFaciales.msCargaModelo();
        } catch (Exception e) {
            Log.e(TAG, "No se pudo cargar el modelo", e);
            Toast.makeText(this, "No se pudo cargar el modelo facial", Toast.LENGTH_LONG).show();
            cancelar();
            return;
        }

        if (modoPrueba) {
            // Las imágenes de prueba se piden directamente, sin pantalla de introducción
            panelIntro.setVisibility(View.GONE);
            alPulsarComenzar();
        } else {
            cargarPerfilInicial();
        }
    }

    // En el modo registro, el perfil (nombre y consentimiento) ya existe: solo se le añaden las referencias
    private void cargarPerfilInicial() {
        ejecutorTrabajo.execute(() -> {
            try {
                PerfilUsuario cargado = almacenPerfil.cargar();
                if (cargado == null) {
                    throw new IOException("No hay perfil");
                }
                perfil = cargado;
            } catch (IOException e) {
                Log.e(TAG, "No se pudo cargar el perfil para el registro", e);
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) {
                        return;
                    }
                    Toast.makeText(this, "No se pudo leer tu perfil. Vuelve a iniciar sesión.",
                            Toast.LENGTH_LONG).show();
                    cancelar();
                });
            }
        });
    }

    // ---------------------------------------------------------------------
    // Inicio de la captura
    // ---------------------------------------------------------------------

    private void alPulsarComenzar() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED) {
            comenzarCaptura();
        } else {
            solicitudPermisoCamara.launch(Manifest.permission.CAMERA);
        }
    }

    private void comenzarCaptura() {
        panelIntro.setVisibility(View.GONE);
        panelCaptura.setVisibility(View.VISIBLE);
        reiniciarProceso();
        iniciarCamara();
    }

    // Empieza de cero: también los contadores de la sesión y el control de continuidad del rostro
    private void reiniciarProceso() {
        inicioCapturaMs = SystemClock.elapsedRealtime();
        sumaDeteccionMs = 0;
        cuentaDeteccion = 0;
        continuidad = new ContinuidadRostro(MAX_REINICIOS_ROSTRO);
        reiniciarSesion();
    }

    // Vuelve al principio de la sesión (con un desafío nuevo en el modo prueba), sin perder
    // los contadores de tiempo ni el número de reinicios por cambio de rostro
    private void reiniciarSesion() {
        for (int i = 0; i < embeddings.length; i++) {
            embeddings[i] = null;
            recortes[i] = null;
            msEmbedding[i] = 0;
        }
        indicePose = 0;
        estabilizador.reiniciar();
        inicioPoseMs = SystemClock.elapsedRealtime();
        ignorarHastaMs = 0;
        ocupado = false;
        actualizarEncabezado();
        actualizarProgreso(0f);
        tvConsejo.setVisibility(View.GONE);
        tvInstruccion.setText("Colócate frente a la cámara");

        if (modoPrueba) {
            iniciarVida();
        } else {
            faseVida = false;
            pbTiempo.setVisibility(View.GONE);
        }
        capturaActiva = true;
    }

    // ---------------------------------------------------------------------
    // Prueba de vida
    // ---------------------------------------------------------------------

    private TipoDesafio elegirDesafio() {
        TipoDesafio[] tipos = TipoDesafio.values();
        return tipos[azar.nextInt(tipos.length)];
    }

    private void iniciarVida() {
        tipoDesafio = elegirDesafio();
        desafio = new DesafioLiveness();
        long ahora = SystemClock.elapsedRealtime();
        inicioDesafioMs = ahora;
        msDesafioSuperado = 0;
        desafio.iniciar(tipoDesafio, ahora);
        faseVida = true;

        pbTiempo.setProgress(100);
        pbTiempo.setVisibility(View.VISIBLE);
        tvPose.setText("Prueba de vida");
        tvInstruccion.setText(desafio.mensaje());
    }

    // Un fotograma durante el desafío. El rostro (o su ausencia) se pasa a la máquina de estados.
    private void procesarVida(List<Face> rostros, Face rostro, float giroIzquierda, long ahora) {
        ObservacionRostro observacion = rostro == null
                ? ObservacionRostro.sinRostro()
                : new ObservacionRostro(1, null, giroIzquierda, rostro.getLeftEyeOpenProbability(), rostro.getRightEyeOpenProbability());

        DesafioLiveness.Estado estado = desafio.actualizar(observacion, ahora);

        if (estado == DesafioLiveness.Estado.SUPERADO) {
            msDesafioSuperado = ahora - inicioDesafioMs;
            faseVida = false;
            pbTiempo.setVisibility(View.GONE);

            // Ahora empiezan las tres poses
            estabilizador.reiniciar();
            inicioPoseMs = ahora;
            ignorarHastaMs = ahora + PAUSA_ENTRE_POSES_MS;
            actualizarEncabezado();
            actualizarProgreso(0f);
            tvInstruccion.setText("¡Prueba de vida superada! Ahora, de frente a la cámara.");
            return;
        }
        if (estado == DesafioLiveness.Estado.TIEMPO_AGOTADO) {
            finalizarSinVida(InfoLiveness.Resultado.TIEMPO_AGOTADO, ahora);
            return;
        }

        int segundos = desafio.segundosRestantes(ahora);
        tvPose.setText("Prueba de vida · " + segundos + " s");
        pbTiempo.setProgress(segundos * 100 / (int) (DesafioLiveness.PLAZO_MS / 1000));
        if (rostros.size() > 1) {
            tvInstruccion.setText("Solo debe aparecer un rostro");
        } else if (rostros.isEmpty()) {
            tvInstruccion.setText("No se detecta tu rostro");
        } else {
            tvInstruccion.setText(desafio.mensaje());
        }
    }

    // El rostro cambió durante la sesión: se empieza de nuevo con un desafío nuevo
    private void reiniciarPorCambioDeRostro() {
        Log.i(TAG, "Cambio de rostro detectado: reinicio " + continuidad.reinicios()
                + " de " + MAX_REINICIOS_ROSTRO);
        Toast.makeText(this, "Se detectó un cambio de rostro: se reinicia la prueba",
                Toast.LENGTH_SHORT).show();
        reiniciarSesion();
    }

    // La prueba de vida no se superó: no se piden más poses y se vuelve al panel con el resultado
    private void finalizarSinVida(InfoLiveness.Resultado motivo, long ahora) {
        capturaActiva = false;
        saliendo = true;

        long ms = faseVida ? ahora - inicioDesafioMs : msDesafioSuperado;
        if (motivo == InfoLiveness.Resultado.TIEMPO_AGOTADO) {
            ms = DesafioLiveness.PLAZO_MS;
        }
        InfoLiveness vida = new InfoLiveness(tipoDesafio, motivo, ms, continuidad.reinicios());
        CapturaDePrueba.guardarSoloVida(vida, crearMetricas(0f));
        Log.i(TAG, "Prueba de vida no superada: " + motivo + " (" + tipoDesafio + ")");
        setResult(RESULT_OK);
        finish();
    }

    private void iniciarCamara() {
        ListenableFuture<ProcessCameraProvider> futuro = ProcessCameraProvider.getInstance(this);

        futuro.addListener(() -> {
            try {
                ProcessCameraProvider proveedor = futuro.get();

                Preview preview = new Preview.Builder().build();
                preview.setSurfaceProvider(previewView.getSurfaceProvider());

                ImageAnalysis analisis = new ImageAnalysis.Builder()
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build();
                analisis.setAnalyzer(ejecutorAnalisis, this::analizarFotograma);

                proveedor.unbindAll();
                proveedor.bindToLifecycle(this, CameraSelector.DEFAULT_FRONT_CAMERA, preview, analisis);
            } catch (Exception e) {
                Log.e(TAG, "No se pudo iniciar la cámara", e);
                tvInstruccion.setText("No se pudo iniciar la cámara");
            }
        }, ContextCompat.getMainExecutor(this));
    }

    // ---------------------------------------------------------------------
    // Análisis de cada fotograma
    // ---------------------------------------------------------------------

    @OptIn(markerClass = ExperimentalGetImage.class)
    private void analizarFotograma(ImageProxy fotograma) {
        android.media.Image imagenMedia = fotograma.getImage();
        // Mientras se genera una plantilla, se guarda o se espera entre poses, se ignoran los fotogramas
        if (imagenMedia == null || !capturaActiva || ocupado
                || SystemClock.elapsedRealtime() < ignorarHastaMs) {
            fotograma.close();
            return;
        }

        int rotacion = fotograma.getImageInfo().getRotationDegrees();
        // Con rotación de 90 o 270 grados, ancho y alto se intercambian
        boolean sinGiro = rotacion % 180 == 0;
        int ancho = sinGiro ? fotograma.getWidth() : fotograma.getHeight();
        int alto = sinGiro ? fotograma.getHeight() : fotograma.getWidth();
        int ladoMenor = Math.min(ancho, alto);

        final long inicioDeteccion = SystemClock.elapsedRealtime();
        InputImage imagen = InputImage.fromMediaImage(imagenMedia, rotacion);
        detector.process(imagen)
                .addOnSuccessListener(rostros -> {
                    registrarTiempoDeDeteccion(SystemClock.elapsedRealtime() - inicioDeteccion);
                    procesarRostros(rostros, fotograma, rotacion, ladoMenor);
                })
                .addOnFailureListener(e -> Log.e(TAG, "Fallo la detección facial", e))
                // Siempre liberar el fotograma, con éxito o con error
                .addOnCompleteListener(tarea -> fotograma.close());
    }

    // Se llama en el hilo principal: acumula el tiempo de cada detección para sacar el promedio
    private void registrarTiempoDeDeteccion(long milisegundos) {
        sumaDeteccionMs += milisegundos;
        cuentaDeteccion++;
    }

    // Se ejecuta en el hilo principal, con el fotograma aún abierto
    private void procesarRostros(List<Face> rostros, ImageProxy fotograma, int rotacion, int ladoMenor) {
        if (!capturaActiva || ocupado) {
            return;
        }
        Pose pose = POSES[indicePose];
        long ahora = SystemClock.elapsedRealtime();

        Face rostro = null;
        float giroIzquierda = 0f;
        float inclinacion = 0f;
        float rotacionCabeza = 0f;
        float proporcion = 0f;
        if (rostros.size() == 1) {
            rostro = rostros.get(0);
            giroIzquierda = ValidadorPose.giroHaciaIzquierda(rostro.getHeadEulerAngleY());
            inclinacion = rostro.getHeadEulerAngleX();
            rotacionCabeza = rostro.getHeadEulerAngleZ();
            proporcion = rostro.getBoundingBox().width() / (float) ladoMenor;
        }

        // Toda la sesión (desafío y poses) debe hacerla el mismo rostro
        if (modoPrueba && rostro != null) {
            ContinuidadRostro.Veredicto veredicto = continuidad.observar(rostro.getTrackingId(), ahora);
            if (veredicto == ContinuidadRostro.Veredicto.REINICIO) {
                reiniciarPorCambioDeRostro();
                return;
            }
            if (veredicto == ContinuidadRostro.Veredicto.EXCEDIDO) {
                finalizarSinVida(InfoLiveness.Resultado.ROSTRO_NO_CONTINUO, ahora);
                return;
            }
        }

        // Primero el desafío de la prueba de vida; las poses empiezan cuando se supera
        if (faseVida) {
            procesarVida(rostros, rostro, giroIzquierda, ahora);
            return;
        }

        ValidadorPose.Evaluacion evaluacion = validador.evaluar(
                pose, rostros.size(), giroIzquierda, inclinacion, rotacionCabeza, proporcion);

        tvInstruccion.setText(evaluacion.mensaje);
        boolean estable = estabilizador.actualizar(evaluacion.valida, ahora);
        actualizarProgreso(estabilizador.progreso(ahora));
        actualizarConsejo(evaluacion.valida, ahora);

        if (estable && rostro != null) {
            capturarPose(pose, fotograma, rotacion, rostro.getBoundingBox());
        }
    }

    private void capturarPose(Pose pose, ImageProxy fotograma, int rotacion, Rect caja) {
        ocupado = true;

        Bitmap rostro;
        try {
            // Se hace aquí porque el fotograma debe seguir abierto
            rostro = RecorteRostro.desdeFotograma(fotograma, rotacion, caja);
        } catch (Exception e) {
            Log.e(TAG, "Error al recortar el rostro", e);
            Toast.makeText(this, "No se pudo capturar. Inténtalo de nuevo.", Toast.LENGTH_SHORT).show();
            estabilizador.reiniciar();
            ocupado = false;
            return;
        }

        tvInstruccion.setText("¡Listo! Generando tu plantilla…");
        final int indice = indicePose;
        ejecutorTrabajo.execute(() -> {
            try {
                long inicioEmbedding = SystemClock.elapsedRealtime();
                float[] embedding = modeloFacial.generarEmbedding(rostro);
                long msEmbeddingPose = SystemClock.elapsedRealtime() - inicioEmbedding;
                runOnUiThread(() -> alCapturarPose(indice, embedding, rostro, msEmbeddingPose));
            } catch (Exception e) {
                Log.e(TAG, "Error al generar el embedding de la pose " + pose.nombre(), e);
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) {
                        return;
                    }
                    Toast.makeText(this, "No se pudo procesar la captura. Inténtalo de nuevo.",
                            Toast.LENGTH_SHORT).show();
                    estabilizador.reiniciar();
                    ocupado = false;
                });
            }
        });
    }

    private void alCapturarPose(int indice, float[] embedding, Bitmap recorte, long msEmbeddingPose) {
        if (isFinishing() || isDestroyed()) {
            return;
        }
        embeddings[indice] = embedding;
        recortes[indice] = recorte;
        msEmbedding[indice] = msEmbeddingPose;

        if (indice + 1 < POSES.length) {
            indicePose = indice + 1;
            estabilizador.reiniciar();
            inicioPoseMs = SystemClock.elapsedRealtime();
            // Pausa breve para que el usuario vea el avance y se prepare para la siguiente pose
            ignorarHastaMs = inicioPoseMs + PAUSA_ENTRE_POSES_MS;
            actualizarEncabezado();
            actualizarProgreso(0f);
            tvConsejo.setVisibility(View.GONE);
            tvInstruccion.setText("¡Pose registrada! Prepárate para la siguiente.");
            ocupado = false;
        } else if (modoPrueba) {
            finalizarPrueba();
        } else {
            guardarPerfil();
        }
    }

    // Las métricas de la sesión. La memoria se mide ahora: con la cámara, el detector y el modelo
    // activos es el momento más pesado.
    private MetricasCaptura crearMetricas(float embeddingProm) {
        float deteccionProm = cuentaDeteccion > 0 ? sumaDeteccionMs / (float) cuentaDeteccion : 0f;
        return new MetricasCaptura(
                msCargaModelo, deteccionProm, embeddingProm,
                SystemClock.elapsedRealtime() - inicioCapturaMs,
                MedidorMemoria.memoriaPssKb(), MedidorMemoria.memoriaHeapKb());
    }

    // Modo prueba: las imágenes, plantillas, métricas y resultado de la prueba de vida quedan en
    // memoria y se vuelve al panel
    private void finalizarPrueba() {
        capturaActiva = false;
        saliendo = true;

        float sumaEmbedding = 0f;
        for (long ms : msEmbedding) {
            sumaEmbedding += ms;
        }
        float embeddingProm = sumaEmbedding / msEmbedding.length;

        InfoLiveness vida = new InfoLiveness(tipoDesafio, InfoLiveness.Resultado.SUPERADA,
                msDesafioSuperado, continuidad.reinicios());
        CapturaDePrueba.guardar(recortes, embeddings, crearMetricas(embeddingProm), vida);
        setResult(RESULT_OK);
        finish();
    }

    // Modo registro: las plantillas se guardan cifradas en el perfil
    private void guardarPerfil() {
        indicePose = POSES.length;
        actualizarProgreso(0f);
        tvPose.setText("Registro completo");
        tvInstruccion.setText("Guardando tus referencias de forma cifrada…");
        tvConsejo.setVisibility(View.GONE);

        ejecutorTrabajo.execute(() -> {
            try {
                PerfilUsuario actual = perfil;
                if (actual == null) {
                    throw new IOException("El perfil aún no está cargado");
                }
                almacenPerfil.guardar(actual.conEmbeddings(embeddings));
                runOnUiThread(this::alGuardar);
            } catch (IOException e) {
                Log.e(TAG, "No se pudo guardar el registro", e);
                runOnUiThread(this::alFallarElGuardado);
            }
        });
    }

    private void alGuardar() {
        if (isFinishing() || isDestroyed() || saliendo) {
            return;
        }
        capturaActiva = false;
        saliendo = true;
        Toast.makeText(this, "Registro completo", Toast.LENGTH_LONG).show();

        if (desdeRegistro) {
            // Se vuelve al acceso para que el usuario inicie sesión
            Intent intent = new Intent(this, LoginActivity.class);
            intent.putExtra(LoginActivity.EXTRA_MENSAJE, "Registro completo. Inicia sesión.");
            startActivity(intent);
        } else {
            // La sesión ya estaba iniciada: se continúa a la pantalla principal
            startActivity(new Intent(this, MainActivity.class));
        }
        finish();
    }

    private void alFallarElGuardado() {
        if (isFinishing() || isDestroyed()) {
            return;
        }
        Toast.makeText(this, "No se pudo guardar el registro. Inténtalo de nuevo.",
                Toast.LENGTH_LONG).show();
        reiniciarProceso();
    }

    private void cancelar() {
        if (saliendo) {
            return;
        }
        saliendo = true;
        capturaActiva = false;

        if (modoPrueba) {
            // Cancelar no cuenta como intento: se vuelve al panel sin imágenes de prueba
            CapturaDePrueba.limpiar();
            setResult(RESULT_CANCELED);
            finish();
            return;
        }

        Intent intent = new Intent(this, LoginActivity.class);
        if (desdeRegistro) {
            intent.putExtra(LoginActivity.EXTRA_MENSAJE,
                    "Registro incompleto: se te pedirá al iniciar sesión.");
        } else {
            SesionUsuario.cerrar();
            intent.putExtra(LoginActivity.EXTRA_MENSAJE,
                    "Debes completar el registro de tu rostro para usar la aplicación.");
        }
        startActivity(intent);
        finish();
    }

    // ---------------------------------------------------------------------
    // Interfaz
    // ---------------------------------------------------------------------

    private void actualizarEncabezado() {
        tvPose.setText("Pose " + (indicePose + 1) + " de " + POSES.length
                + ": " + POSES[indicePose].nombre());
    }

    // Poses completadas: barra llena. Pose actual: se llena mientras se mantiene. Siguientes: vacías.
    private void actualizarProgreso(float progresoPoseActual) {
        for (int i = 0; i < barras.length; i++) {
            int valor;
            if (i < indicePose) {
                valor = 100;
            } else if (i == indicePose) {
                valor = Math.round(progresoPoseActual * 100f);
            } else {
                valor = 0;
            }
            barras[i].setProgress(valor);
        }
    }

    // Si pasan unos segundos sin conseguir la pose, se muestra un consejo breve
    private void actualizarConsejo(boolean poseValida, long ahora) {
        boolean mostrar = !poseValida && ahora - inicioPoseMs >= MS_PARA_MOSTRAR_CONSEJO;
        tvConsejo.setVisibility(mostrar ? View.VISIBLE : View.GONE);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        capturaActiva = false;
        // Comprobaciones de null   : si se salió en onCreate, estos objetos no llegaron a crearse.
        // El detector y el modelo son compartidos (RecursosFaciales): no se cierran aquí.
        if (ejecutorAnalisis != null) {
            ejecutorAnalisis.shutdown();
        }
        if (ejecutorTrabajo != null) {
            ejecutorTrabajo.shutdown();
        }
    }
}