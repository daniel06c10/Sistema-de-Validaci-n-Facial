package com.example.validacionfacial;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.text.Editable;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.RadioButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SwitchCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

// Panel principal: captura de imágenes de prueba (una por pose, tras la prueba de vida)
// y validación contra las referencias.
public class MainActivity extends AppCompatActivity {

    private static final String TAG = "ValidacionFacial";

    private static final String TEXTO_INICIAL =
            "Pulsa Capturar Imágenes de Prueba: primero una prueba de vida y después tres poses (frontal, izquierda y derecha).";
    private static final String TEXTO_CAPTURADAS = "Imágenes de prueba capturadas. Pulsa Validar.";

    private TextView tvSaludo;
    private TextView tvEstado;
    private final ImageView[] miniaturas = new ImageView[Pose.values().length];
    private Button btnCapturarPrueba;
    private Button btnValidar;
    private Button btnCerrarSesion;
    private Button btnEliminarDatos;

    // Modo de pruebas
    private SwitchCompat swModoPruebas;
    private View panelPruebas;
    private RadioButton rbPropia;
    private RadioButton rbBuena;
    private RadioButton rbMedia;
    private RadioButton rbAtaqueImpresa;
    private RadioButton rbAtaquePantalla;
    private RadioButton rbAtaqueVideo;
    private EditText etIdPersona;
    private EditText etNota;
    private TextView tvConteoPruebas;
    private TextView tvInfoModelo;
    private Button btnExportarCsv;
    private Button btnBorrarCsv;

    // Excel en español: separador ';' y decimal ','. Para CSV estándar: new FormatoCsv(',', '.')
    private final FormatoCsv formatoCsv = new FormatoCsv(';', ',');
    private RegistroPruebas registroPruebas;

    private ExecutorService ejecutorTrabajo;

    // Cuenta y perfil cifrado
    private CuentaLocal cuenta;
    private AlmacenPerfil almacenPerfil;

    // Contadores independientes: contraseña (login) y validación facial
    private ControlIntentos controlLogin;
    private ControlIntentos controlFacial;
    private CountDownTimer temporizadorFacial;

    // true mientras hay una validación en proceso o un cuadro de resultado sin cerrar
    private final AtomicBoolean validacionEnCurso = new AtomicBoolean(false);
    private AlertDialog dialogoResultado;

    // Plantillas de referencia (frontal, izquierda, derecha), descifradas del perfil
    private volatile float[][] referencias;

    // Al volver de la captura guiada se refresca el panel con lo que haya quedado en memoria.
    // Si la prueba de vida no se superó, la sesión terminó sin imágenes y se rechaza la validación.
    private final ActivityResultLauncher<Intent> lanzadorCaptura = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            resultado -> {
                actualizarVistaDeCaptura();
                if (resultado.getResultCode() == RESULT_OK) {
                    revisarRechazoPorVida();
                }
            });

    // Destino elegido por el usuario para exportar el CSV
    private final ActivityResultLauncher<Intent> lanzadorExportar = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), resultado -> {
                Intent datos = resultado.getData();
                if (resultado.getResultCode() == RESULT_OK && datos != null && datos.getData() != null) {
                    escribirCsv(datos.getData());
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Sin sesión activa no se puede usar la pantalla principal
        if (!SesionUsuario.estaActiva()) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }

        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_main);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        tvSaludo = findViewById(R.id.tvSaludo);
        tvEstado = findViewById(R.id.tvEstado);
        int[] idsMiniaturas = {R.id.ivPrueba1, R.id.ivPrueba2, R.id.ivPrueba3};
        for (int i = 0; i < miniaturas.length; i++) {
            miniaturas[i] = findViewById(idsMiniaturas[i]);
        }
        btnCapturarPrueba = findViewById(R.id.btnCapturarPrueba);
        btnValidar = findViewById(R.id.btnValidar);
        btnCerrarSesion = findViewById(R.id.btnCerrarSesion);
        btnEliminarDatos = findViewById(R.id.btnEliminarDatos);

        swModoPruebas = findViewById(R.id.swModoPruebas);
        panelPruebas = findViewById(R.id.panelPruebas);
        rbPropia = findViewById(R.id.rbPropia);
        rbBuena = findViewById(R.id.rbBuena);
        rbMedia = findViewById(R.id.rbMedia);
        rbAtaqueImpresa = findViewById(R.id.rbAtaqueImpresa);
        rbAtaquePantalla = findViewById(R.id.rbAtaquePantalla);
        rbAtaqueVideo = findViewById(R.id.rbAtaqueVideo);
        etIdPersona = findViewById(R.id.etIdPersona);
        etNota = findViewById(R.id.etNota);
        tvConteoPruebas = findViewById(R.id.tvConteoPruebas);
        tvInfoModelo = findViewById(R.id.tvInfoModelo);
        btnExportarCsv = findViewById(R.id.btnExportarCsv);
        btnBorrarCsv = findViewById(R.id.btnBorrarCsv);
        btnCapturarPrueba.setOnClickListener(v -> abrirCaptura());
        btnValidar.setOnClickListener(v -> validar());
        btnCerrarSesion.setOnClickListener(v -> cerrarSesion());
        btnEliminarDatos.setOnClickListener(v -> pedirConfirmacionParaEliminar());

        ejecutorTrabajo = Executors.newSingleThreadExecutor();
        cuenta = new CuentaLocal(this);
        almacenPerfil = FabricaAlmacen.crearAlmacenPerfil(this);
        registroPruebas = new RegistroPruebas(this, formatoCsv);

        // Los contadores guardan su estado en el mismo archivo con claves distintas
        controlLogin = new ControlIntentos(
                new AlmacenPreferencias(this, "intentos"),
                System::currentTimeMillis,
                "login",
                ControlIntentos.MAX_INTENTOS_POR_DEFECTO,
                ControlIntentos.DURACION_BLOQUEO_POR_DEFECTO_MS);
        controlFacial = new ControlIntentos(
                new AlmacenPreferencias(this, "intentos"),
                System::currentTimeMillis,
                "facial",
                ControlIntentos.MAX_INTENTOS_POR_DEFECTO,
                ControlIntentos.DURACION_BLOQUEO_POR_DEFECTO_MS);

        if (ConfiguracionApp.MODO_PRUEBAS_DISPONIBLE) {
            swModoPruebas.setOnCheckedChangeListener((boton, activo) -> alCambiarModoPruebas(activo));
            btnExportarCsv.setOnClickListener(v -> exportarCsv());
            btnBorrarCsv.setOnClickListener(v -> confirmarBorradoDeResultados());
        } else {
            swModoPruebas.setVisibility(View.GONE);
        }

        // Primero el contenido normal del panel y después, si corresponde, el bloqueo vigente
        actualizarVistaDeCaptura();
        aplicarEstadoBloqueoFacial();

        // Las referencias se cargan siempre; los avisos, solo una vez (no al girar la pantalla)
        cargarPerfil(savedInstanceState == null);
    }

    // ---------------------------------------------------------------------
    // Sesión y perfil
    // ---------------------------------------------------------------------

    private void cerrarSesion() {
        CapturaDePrueba.limpiar();
        SesionUsuario.cerrar();
        startActivity(new Intent(this, LoginActivity.class));
        finish();
    }

    // Descifra el perfil: toma las tres plantillas de referencia y saluda por el nombre
    private void cargarPerfil(boolean avisar) {
        ejecutorTrabajo.execute(() -> {
            try {
                PerfilUsuario perfil = almacenPerfil.cargar();
                if (perfil != null && perfil.cantidadEmbeddings() == Pose.values().length) {
                    referencias = perfil.embeddings();
                }
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) {
                        return;
                    }
                    if (perfil == null) {
                        if (avisar) {
                            Toast.makeText(this,
                                    "Tu cuenta no tiene perfil guardado. Usa Eliminar mis datos y regístrate de nuevo.",
                                    Toast.LENGTH_LONG).show();
                        }
                        return;
                    }
                    tvSaludo.setText("Hola, " + perfil.nombreCompleto());
                    if (avisar && perfil.cantidadEmbeddings() != Pose.values().length) {
                        Toast.makeText(this,
                                "Tu perfil no tiene las tres referencias faciales. Usa Eliminar mis datos y regístrate de nuevo.",
                                Toast.LENGTH_LONG).show();
                    }
                });
            } catch (IOException e) {
                Log.e(TAG, "No se pudo leer el perfil", e);
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) {
                        return;
                    }
                    Toast.makeText(this, "No se pudo leer tu perfil cifrado", Toast.LENGTH_LONG).show();
                });
            }
        });
    }

    // ---------------------------------------------------------------------
    // Eliminar datos
    // ---------------------------------------------------------------------

    private void pedirConfirmacionParaEliminar() {
        if (controlLogin.estaBloqueado()) {
            avisarBloqueoDeContrasena();
            return;
        }

        new AlertDialog.Builder(this)
                .setTitle("Eliminar mis datos")
                .setMessage("Se borrarán de este dispositivo tu cuenta, tu perfil y tus referencias faciales. "
                        + "Esta acción no se puede deshacer.\n\nPara continuar, escribe tu contraseña.")
                .setView(R.layout.dialog_confirmar_contrasena)
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Eliminar", (dialogo, boton) -> {
                    EditText campo = ((AlertDialog) dialogo).findViewById(R.id.etContrasenaConfirmar);
                    char[] contrasena = campo == null ? new char[0] : leerCaracteres(campo.getText());
                    verificarYEliminar(contrasena);
                })
                .show();
    }

    private void avisarBloqueoDeContrasena() {
        long segundos = (controlLogin.milisegundosRestantes() + 999) / 1000;
        Toast.makeText(this,
                "Demasiados intentos con la contraseña. Espera " + segundos + " s.",
                Toast.LENGTH_LONG).show();
    }

    private void verificarYEliminar(char[] contrasena) {
        if (contrasena.length == 0) {
            Toast.makeText(this, "Escribe tu contraseña", Toast.LENGTH_SHORT).show();
            return;
        }
        if (controlLogin.estaBloqueado()) {
            Arrays.fill(contrasena, '\0');
            avisarBloqueoDeContrasena();
            return;
        }

        // El cálculo del hash es lento: va en un hilo aparte
        ejecutorTrabajo.execute(() -> {
            boolean correcta = cuenta.verificar(SesionUsuario.usuario(), contrasena);
            Arrays.fill(contrasena, '\0');

            if (!correcta) {
                // La contraseña es la misma del login: cuenta para el mismo contador
                boolean bloqueado = controlLogin.registrarFallo();
                int restantes = controlLogin.intentosRestantes();
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) {
                        return;
                    }
                    if (bloqueado) {
                        avisarBloqueoDeContrasena();
                    } else {
                        Toast.makeText(this,
                                "Contraseña incorrecta. Intentos restantes: " + restantes,
                                Toast.LENGTH_LONG).show();
                    }
                });
                return;
            }

            controlLogin.registrarExito();
            try {
                eliminarTodosLosDatos();
                CapturaDePrueba.limpiar();
                SesionUsuario.cerrar();
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) {
                        return;
                    }
                    Toast.makeText(this, "Tus datos fueron eliminados", Toast.LENGTH_LONG).show();
                    // Sin cuenta, la pantalla de acceso ofrecerá registrar una nueva
                    startActivity(new Intent(this, LoginActivity.class));
                    finish();
                });
            } catch (Exception e) {
                Log.e(TAG, "No se pudieron eliminar todos los datos", e);
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) {
                        return;
                    }
                    Toast.makeText(this,
                            "No se pudieron eliminar todos los datos. Inténtalo de nuevo.",
                            Toast.LENGTH_LONG).show();
                });
            }
        });
    }

    // Orden: primero el perfil, después la clave y por último la cuenta.
    // Si algo fallara a mitad, el usuario conserva su cuenta y puede reintentar.
    private void eliminarTodosLosDatos() throws IOException {
        almacenPerfil.eliminar();
        GestorClaveKeystore.eliminarClave(GestorClaveKeystore.ALIAS_PERFIL);
        cuenta.eliminar();
        // Ya no existe una identidad registrada: los contadores empiezan de cero
        controlLogin.registrarExito();
        controlFacial.registrarExito();
    }

    // ---------------------------------------------------------------------
    // Modo de pruebas
    // ---------------------------------------------------------------------

    private boolean modoPruebasActivo() {
        return ConfiguracionApp.MODO_PRUEBAS_DISPONIBLE && swModoPruebas.isChecked();
    }

    private void alCambiarModoPruebas(boolean activo) {
        panelPruebas.setVisibility(activo ? View.VISIBLE : View.GONE);
        if (activo) {
            actualizarConteoDePruebas();
            mostrarInformacionDelModelo();
        }
        // Con el modo activo no hay bloqueo; al apagarlo se restaura el que estuviera vigente
        actualizarVistaDeCaptura();
        aplicarEstadoBloqueoFacial();
    }

    private void actualizarConteoDePruebas() {
        ejecutorTrabajo.execute(() -> {
            int filas;
            try {
                filas = registroPruebas.contar();
            } catch (IOException e) {
                Log.e(TAG, "No se pudo contar los resultados", e);
                return;
            }
            final int total = filas;
            runOnUiThread(() -> {
                if (!isFinishing() && !isDestroyed()) {
                    tvConteoPruebas.setText("Resultados registrados: " + total);
                }
            });
        });
    }

    // Tamaño del modelo y del APK: valores constantes, se muestran una vez y no se repiten en cada fila
    private void mostrarInformacionDelModelo() {
        ejecutorTrabajo.execute(() -> {
            long bytesModelo = 0;
            try (InputStream entrada = getAssets().open("mobilefacenet.tflite")) {
                byte[] bloque = new byte[16 * 1024];
                int leidos;
                while ((leidos = entrada.read(bloque)) != -1) {
                    bytesModelo += leidos;
                }
            } catch (IOException e) {
                Log.e(TAG, "No se pudo medir el modelo", e);
            }
            long bytesApk = new File(getApplicationInfo().sourceDir).length();
            final String texto = String.format(Locale.US,
                    "Modelo: %.2f MB · APK instalado: %.2f MB (constantes: no se repiten en cada fila)",
                    bytesModelo / 1048576.0, bytesApk / 1048576.0);
            runOnUiThread(() -> {
                if (!isFinishing() && !isDestroyed()) {
                    tvInfoModelo.setText(texto);
                }
            });
        });
    }

    private void exportarCsv() {
        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("text/csv");
        intent.putExtra(Intent.EXTRA_TITLE, "pruebas_validacionfacial.csv");
        lanzadorExportar.launch(intent);
    }

    private void escribirCsv(Uri destino) {
        ejecutorTrabajo.execute(() -> {
            String mensaje;
            try (OutputStream salida = getContentResolver().openOutputStream(destino)) {
                if (salida == null) {
                    throw new IOException("No se pudo abrir el archivo de destino");
                }
                registroPruebas.exportar(salida);
                mensaje = "Resultados exportados";
            } catch (IOException e) {
                Log.e(TAG, "No se pudo exportar el CSV", e);
                mensaje = "No se pudo exportar el archivo";
            }
            final String texto = mensaje;
            runOnUiThread(() -> Toast.makeText(this, texto, Toast.LENGTH_LONG).show());
        });
    }

    private void confirmarBorradoDeResultados() {
        new AlertDialog.Builder(this)
                .setTitle("Borrar resultados")
                .setMessage("Se borrarán todos los resultados registrados en este dispositivo. "
                        + "Exporta antes el CSV si quieres conservarlos.")
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Borrar", (dialogo, boton) -> ejecutorTrabajo.execute(() -> {
                    try {
                        registroPruebas.borrar();
                    } catch (IOException e) {
                        Log.e(TAG, "No se pudieron borrar los resultados", e);
                    }
                    actualizarConteoDePruebas();
                }))
                .show();
    }

    // Lee los datos de la prueba desde las vistas (solo se puede hacer en el hilo principal)
    private FilaPrueba crearFilaDePrueba() {
        FilaPrueba fila = new FilaPrueba();
        fila.fechaHora = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(new Date());
        fila.tipoPersona = rbPropia.isChecked() ? "PROPIA" : "OTRA";
        fila.idPersona = etIdPersona.getText().toString().trim();
        fila.iluminacion = rbBuena.isChecked() ? "Buena" : rbMedia.isChecked() ? "Media" : "Baja";
        fila.nota = etNota.getText().toString().trim();
        fila.umbral = DecisionValidacion.UMBRAL_SIMILITUD;
        fila.tipoAtaque = rbAtaqueImpresa.isChecked() ? "FOTO_IMPRESA"
                : rbAtaquePantalla.isChecked() ? "FOTO_PANTALLA"
                : rbAtaqueVideo.isChecked() ? "VIDEO" : "NINGUNO";

        MetricasCaptura metricas = CapturaDePrueba.metricas();
        if (metricas != null) {
            fila.msCargaModelo = metricas.msCargaModelo;
            fila.msDeteccionProm = metricas.msDeteccionProm;
            fila.msEmbeddingProm = metricas.msEmbeddingProm;
            fila.msCapturaTotal = metricas.msCapturaTotal;
            fila.memCapturaPssKb = metricas.memPssKb;
            fila.memCapturaHeapKb = metricas.memHeapKb;
        }

        InfoLiveness vida = CapturaDePrueba.vida();
        if (vida != null) {
            fila.desafio = vida.tipo().name();
            fila.resultadoVida = vida.resultado().name();
            fila.msDesafio = vida.msDesafio();
            fila.reiniciosSesion = vida.reinicios();
        }
        return fila;
    }

    // ---------------------------------------------------------------------
    // Captura de imágenes de prueba
    // ---------------------------------------------------------------------

    private void abrirCaptura() {
        // Durante un bloqueo no se procesa nada (el modo de pruebas no tiene bloqueo)
        if (!modoPruebasActivo() && controlFacial.estaBloqueado()) {
            aplicarEstadoBloqueoFacial();
            return;
        }
        if (validacionEnCurso.get()) {
            return;
        }
        if (referencias == null) {
            Toast.makeText(this,
                    "Tu referencia facial aún no está disponible. Espera un momento o, si persiste, "
                            + "usa Eliminar mis datos y regístrate de nuevo.",
                    Toast.LENGTH_LONG).show();
            return;
        }

        // Cada captura reemplaza a la anterior
        CapturaDePrueba.limpiar();
        actualizarVistaDeCaptura();

        Intent intent = new Intent(this, CapturaPosesActivity.class);
        intent.putExtra(CapturaPosesActivity.EXTRA_MODO, CapturaPosesActivity.MODO_PRUEBA);
        lanzadorCaptura.launch(intent);
    }

    // Muestra las miniaturas y el botón Validar según lo que haya en memoria
    private void actualizarVistaDeCaptura() {
        boolean completa = CapturaDePrueba.estaCompleta();
        Pose[] poses = Pose.values();
        for (int i = 0; i < poses.length; i++) {
            miniaturas[i].setImageBitmap(completa ? CapturaDePrueba.recorte(poses[i]) : null);
        }
        btnValidar.setVisibility(completa ? View.VISIBLE : View.GONE);
        tvEstado.setText(completa ? TEXTO_CAPTURADAS : TEXTO_INICIAL);
    }

    // ---------------------------------------------------------------------
    // Validación: prueba de vida + similitud por pose + decisión (caso A) + bloqueo
    // ---------------------------------------------------------------------

    // Si la sesión de captura terminó porque la prueba de vida no se superó, no hay imágenes que
    // comparar: la validación queda RECHAZADA y cuenta como intento fallido
    private void revisarRechazoPorVida() {
        final InfoLiveness vida = CapturaDePrueba.vida();
        if (vida == null || vida.superada()) {
            return;
        }
        if (!validacionEnCurso.compareAndSet(false, true)) {
            return;
        }

        final FilaPrueba fila = modoPruebasActivo() ? crearFilaDePrueba() : null;
        if (fila != null) {
            // No hubo embeddings ni comparación: esas celdas quedan vacías en el CSV
            fila.msEmbeddingProm = Float.NaN;
            fila.msComparacion = Float.NaN;
            fila.memPanelPssKb = MedidorMemoria.memoriaPssKb();
        }
        registrarYMostrar(DecisionValidacion.rechazadaPorVida(), vida, fila);
    }

    private void validar() {
        final boolean pruebas = modoPruebasActivo();

        // Durante un bloqueo no se procesa nada (el modo de pruebas no tiene bloqueo)
        if (!pruebas && controlFacial.estaBloqueado()) {
            aplicarEstadoBloqueoFacial();
            return;
        }
        final float[][] refs = referencias;
        if (refs == null) {
            Toast.makeText(this, "Tu referencia facial aún no está disponible", Toast.LENGTH_LONG).show();
            return;
        }
        // Este aviso no es un resultado de verificación: no cuenta como intento
        if (!CapturaDePrueba.estaCompleta()) {
            Toast.makeText(this, "Primero captura las tres imágenes de prueba", Toast.LENGTH_LONG).show();
            return;
        }

        // Solo una validación a la vez: mientras se procesa y hasta que se cierre el cuadro
        // de resultado no se acepta otra, así pulsar varias veces seguidas no consume varios intentos
        if (!validacionEnCurso.compareAndSet(false, true)) {
            return;
        }

        // Datos de la prueba, leídos ahora porque las vistas solo se tocan en el hilo principal
        final FilaPrueba fila = pruebas ? crearFilaDePrueba() : null;
        final InfoLiveness vida = CapturaDePrueba.vida();

        final float[] similitudes = new float[Pose.values().length];
        final long inicioComparacion = System.nanoTime();
        try {
            for (Pose pose : Pose.values()) {
                similitudes[pose.ordinal()] = ModeloFacial.similitudCoseno(
                        refs[pose.ordinal()], CapturaDePrueba.embedding(pose));
            }
        } catch (Exception e) {
            Log.e(TAG, "Error al comparar", e);
            validacionEnCurso.set(false);
            Toast.makeText(this, "Error al validar: " + e.getMessage(), Toast.LENGTH_LONG).show();
            return;
        }
        if (fila != null) {
            fila.msComparacion = (System.nanoTime() - inicioComparacion) / 1_000_000f;
            // Memoria del panel en reposo (sin cámara), para compararla con la de la captura
            fila.memPanelPssKb = MedidorMemoria.memoriaPssKb();
        }

        // La prueba de vida es condición necesaria. Si por algún motivo faltara su resultado,
        // se rechaza (por defecto, lo más seguro).
        boolean vidaSuperada = vida != null && vida.superada();
        registrarYMostrar(DecisionValidacion.evaluarConVida(similitudes, vidaSuperada), vida, fila);
    }

    // Registra el resultado (CSV en modo de pruebas; contador de intentos en modo normal)
    // y muestra el cuadro de decisión. Escribir en disco va en un hilo aparte.
    private void registrarYMostrar(DecisionValidacion.ResultadoPoses resultado, InfoLiveness vida,
                                   FilaPrueba fila) {
        btnValidar.setEnabled(false);
        btnCapturarPrueba.setEnabled(false);

        ejecutorTrabajo.execute(() -> {
            // El resultado se registra siempre, aunque la pantalla ya no exista
            boolean quedoBloqueado = false;
            int filasRegistradas = -1;
            if (fila != null) {
                // Modo de pruebas: se guarda la fila y el resultado no cuenta para el bloqueo
                fila.simFrontal = resultado.similitud(Pose.FRONTAL);
                fila.simIzquierda = resultado.similitud(Pose.IZQUIERDA);
                fila.simDerecha = resultado.similitud(Pose.DERECHA);
                fila.aprobada = resultado.aprobada;
                try {
                    filasRegistradas = registroPruebas.agregar(fila);
                } catch (IOException e) {
                    Log.e(TAG, "No se pudo registrar el resultado de la prueba", e);
                }
            } else if (resultado.aprobada) {
                controlFacial.registrarExito();
            } else {
                quedoBloqueado = controlFacial.registrarFallo();
            }
            final boolean bloqueado = quedoBloqueado;
            final int intentosRestantes = controlFacial.intentosRestantes();
            final int filas = filasRegistradas;

            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                if (filas >= 0) {
                    tvConteoPruebas.setText("Resultados registrados: " + filas);
                }
                mostrarDecision(resultado, vida, bloqueado, intentosRestantes, fila != null, filas);
            });
        });
    }

    private void mostrarDecision(DecisionValidacion.ResultadoPoses resultado, InfoLiveness vida,
                                 boolean bloqueado, int intentosRestantes, boolean modoPruebas, int filas) {
        String titulo = resultado.aprobada ? "Validación APROBADA" : "Validación RECHAZADA";

        StringBuilder mensaje = new StringBuilder(resultado.motivo).append("\n");
        if (!resultado.vidaSuperada) {
            // Rechazo por la prueba de vida: no hay similitudes que mostrar
            if (vida != null) {
                mensaje.append("\nDesafío solicitado: ").append(vida.tipo().instruccion());
                if (vida.resultado() == InfoLiveness.Resultado.TIEMPO_AGOTADO) {
                    mensaje.append("\nMotivo: no se completó en ")
                            .append(DesafioLiveness.PLAZO_MS / 1000).append(" s.");
                } else {
                    mensaje.append("\nMotivo: no se pudo confirmar que fuera el mismo rostro durante toda la captura.");
                }
            }
        } else {
            for (Pose pose : Pose.values()) {
                mensaje.append("\n").append(pose.nombre()).append(": ")
                        .append(String.format(Locale.US, "%.3f", resultado.similitud(pose)))
                        .append(resultado.poseAprobada(pose) ? "  (cumple)" : "  (no cumple)");
            }
            mensaje.append("\n\nUmbral por pose: ")
                    .append(String.format(Locale.US, "%.2f", DecisionValidacion.UMBRAL_SIMILITUD))
                    .append("\nRegla: las tres poses deben alcanzar el umbral.");
            if (vida != null) {
                mensaje.append("\n\nPrueba de vida: superada (")
                        .append(vida.tipo().instruccion()).append(", ")
                        .append(String.format(Locale.US, "%.1f", vida.msDesafio() / 1000f))
                        .append(" s)");
            }
        }
        if (vida != null && vida.reinicios() > 0) {
            mensaje.append("\nReinicios por cambio de rostro: ").append(vida.reinicios());
        }

        if (modoPruebas) {
            mensaje.append("\n\nMODO DE PRUEBAS: resultado registrado en el CSV");
            if (filas >= 0) {
                mensaje.append(" (").append(filas).append(" filas)");
            }
            mensaje.append(". No cuenta para el bloqueo.");
        } else if (!resultado.aprobada) {
            if (bloqueado) {
                mensaje.append("\n\nSe alcanzó el máximo de rechazos consecutivos. La validación queda bloqueada durante ")
                        .append(ControlIntentos.DURACION_BLOQUEO_POR_DEFECTO_MS / 1000)
                        .append(" s.");
            } else {
                mensaje.append("\n\nIntentos restantes: ").append(intentosRestantes);
            }
        }
        Log.i(TAG, titulo + " | " + resultado.motivo + " | bloqueado=" + bloqueado);

        dialogoResultado = new AlertDialog.Builder(this)
                .setTitle(titulo)
                .setMessage(mensaje.toString())
                .setCancelable(false) // solo se cierra con Aceptar
                .setPositiveButton("Aceptar", null)
                .setOnDismissListener(dialogo -> {
                    // Cada validación necesita capturas nuevas: las de este intento se descartan
                    CapturaDePrueba.limpiar();
                    validacionEnCurso.set(false);
                    actualizarVistaDeCaptura();
                    // Reactiva los botones o inicia la cuenta regresiva si quedó bloqueado
                    aplicarEstadoBloqueoFacial();
                })
                .show();
    }

    // Aplica el estado de bloqueo: botones desactivados y cuenta regresiva, o botones activos
    private void aplicarEstadoBloqueoFacial() {
        if (temporizadorFacial != null) {
            temporizadorFacial.cancel();
        }
        // En el modo de pruebas no hay bloqueo
        if (modoPruebasActivo()) {
            establecerBotonesDeValidacion(true);
            return;
        }

        long restante = controlFacial.milisegundosRestantes();
        if (restante <= 0) {
            establecerBotonesDeValidacion(true);
            return;
        }

        establecerBotonesDeValidacion(false);
        temporizadorFacial = new CountDownTimer(restante, 1000) {
            @Override
            public void onTick(long milisegundosHastaFin) {
                long segundos = (milisegundosHastaFin + 999) / 1000;
                tvEstado.setText("Validación bloqueada, demasiados intentos fallidos. "
                        + "Intenta de nuevo en " + segundos + " s.");
            }

            @Override
            public void onFinish() {
                establecerBotonesDeValidacion(true);
                actualizarVistaDeCaptura();
                Toast.makeText(MainActivity.this, "Ya puedes realizar la validación de nuevo. Después de tres rechazos consecutivos se volverá a aplicar un bloqueo de 60s", Toast.LENGTH_SHORT).show();
            }
        }.start();
    }

    private void establecerBotonesDeValidacion(boolean habilitados) {
        btnCapturarPrueba.setEnabled(habilitados);
        btnValidar.setEnabled(habilitados);
    }

    private static char[] leerCaracteres(Editable texto) {
        char[] caracteres = new char[texto.length()];
        texto.getChars(0, texto.length(), caracteres, 0);
        return caracteres;
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        // Si el usuario sale de la pantalla (atrás o cierre de sesión), la sesión termina y las
        // capturas de prueba se descartan. Al girar la tablet la Activity se recrea y no es así.
        if (isFinishing()) {
            SesionUsuario.cerrar();
            CapturaDePrueba.limpiar();
        }
        if (dialogoResultado != null && dialogoResultado.isShowing()) {
            dialogoResultado.setOnDismissListener(null);
            dialogoResultado.dismiss();
        }
        // Comprobaciones de null: si no había sesión, onCreate terminó antes de crear estos objetos
        if (temporizadorFacial != null) {
            temporizadorFacial.cancel();
        }
        if (ejecutorTrabajo != null) {
            ejecutorTrabajo.shutdown();
        }
    }
}