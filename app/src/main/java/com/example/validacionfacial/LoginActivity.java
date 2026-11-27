package com.example.validacionfacial;

import android.content.Intent;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.text.Editable;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import java.io.IOException;
import java.util.Arrays;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class LoginActivity extends AppCompatActivity {

    // Mensaje opcional que otra pantalla quiere mostrar al llegar aquí
    public static final String EXTRA_MENSAJE = "mensaje";

    private static final String TAG = "ValidacionFacial";

    private static final int LONGITUD_MINIMA_USUARIO = 3;
    private static final int LONGITUD_MINIMA_NOMBRE = 3;
    private static final int LONGITUD_MINIMA_CONTRASENA = 8;

    private CuentaLocal cuenta;
    private AlmacenPerfil almacenPerfil;
    private ControlIntentos controlLogin;
    private ExecutorService ejecutor;
    private CountDownTimer temporizador;

    private TextView tvTitulo;
    private EditText etUsuario;
    private EditText etNombre;
    private EditText etContrasena;
    private EditText etConfirmar;
    private View layoutConsentimiento;
    private CheckBox cbConsentimiento;
    private Button btnLeerConsentimiento;
    private Button btnAccion;
    private TextView tvMensaje;

    // true: no hay cuenta y la pantalla sirve para registrarla
    private boolean modoRegistro;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_login);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.login_root), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        tvTitulo = findViewById(R.id.tvTitulo);
        etUsuario = findViewById(R.id.etUsuario);
        etNombre = findViewById(R.id.etNombre);
        etContrasena = findViewById(R.id.etContrasena);
        etConfirmar = findViewById(R.id.etConfirmar);
        layoutConsentimiento = findViewById(R.id.layoutConsentimiento);
        cbConsentimiento = findViewById(R.id.cbConsentimiento);
        btnLeerConsentimiento = findViewById(R.id.btnLeerConsentimiento);
        btnAccion = findViewById(R.id.btnAccion);
        tvMensaje = findViewById(R.id.tvMensaje);

        cuenta = new CuentaLocal(this);
        almacenPerfil = FabricaAlmacen.crearAlmacenPerfil(this);
        controlLogin = new ControlIntentos(
                new AlmacenPreferencias(this, "intentos"),
                System::currentTimeMillis,
                "login",
                ControlIntentos.MAX_INTENTOS_POR_DEFECTO,
                ControlIntentos.DURACION_BLOQUEO_POR_DEFECTO_MS);
        ejecutor = Executors.newSingleThreadExecutor();

        configurarModo(!cuenta.existe());
        btnAccion.setOnClickListener(v -> alPulsarAccion());
        btnLeerConsentimiento.setOnClickListener(v -> mostrarConsentimiento());

        // Mensaje enviado por otra pantalla (por ejemplo, "Registro completo. Inicia sesión.")
        String mensajeInicial = getIntent().getStringExtra(EXTRA_MENSAJE);
        if (!modoRegistro && mensajeInicial != null && !mensajeInicial.isEmpty()) {
            tvMensaje.setText(mensajeInicial);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Si la app se cerró y se reabrió durante un bloqueo, este sigue vigente
        if (!modoRegistro && controlLogin.estaBloqueado()) {
            mostrarBloqueo();
        }
    }

    private void configurarModo(boolean registro) {
        modoRegistro = registro;
        tvTitulo.setText(registro ? "Crear cuenta" : "Iniciar sesión");
        btnAccion.setText(registro ? "Crear cuenta" : "Iniciar sesión");
        int visibilidadRegistro = registro ? View.VISIBLE : View.GONE;
        etNombre.setVisibility(visibilidadRegistro);
        etConfirmar.setVisibility(visibilidadRegistro);
        layoutConsentimiento.setVisibility(visibilidadRegistro);
        tvMensaje.setText(registro
                ? "No hay una cuenta en este dispositivo. Crea una para continuar."
                : "");
    }

    private void mostrarConsentimiento() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.consentimiento_titulo)
                .setView(R.layout.dialog_consentimiento)
                .setPositiveButton("Entendido", null)
                .show();
    }

    private void alPulsarAccion() {
        String usuario = etUsuario.getText().toString().trim();
        char[] contrasena = leerCaracteres(etContrasena.getText());

        if (modoRegistro) {
            String nombre = etNombre.getText().toString().trim();
            registrar(usuario, nombre, contrasena);
        } else {
            iniciarSesion(usuario, contrasena);
        }
    }

    private void registrar(String usuario, String nombre, char[] contrasena) {
        char[] confirmacion = leerCaracteres(etConfirmar.getText());

        String error = null;
        if (usuario.length() < LONGITUD_MINIMA_USUARIO) {
            error = "El usuario debe tener al menos " + LONGITUD_MINIMA_USUARIO + " caracteres.";
        } else if (nombre.length() < LONGITUD_MINIMA_NOMBRE) {
            error = "Escribe tu nombre completo.";
        } else if (contrasena.length < LONGITUD_MINIMA_CONTRASENA) {
            error = "La contraseña debe tener al menos " + LONGITUD_MINIMA_CONTRASENA + " caracteres.";
        } else if (!Arrays.equals(contrasena, confirmacion)) {
            error = "Las contraseñas no coinciden.";
        } else if (!cbConsentimiento.isChecked()) {
            error = "Debes aceptar el consentimiento informado para registrarte.";
        }
        Arrays.fill(confirmacion, '\0');

        if (error != null) {
            Arrays.fill(contrasena, '\0');
            tvMensaje.setText(error);
            return;
        }

        establecerOcupado(true);
        final long fechaConsentimiento = System.currentTimeMillis();
        ejecutor.execute(() -> {
            String errorRegistro = null;
            try {
                cuenta.crear(usuario, contrasena);
                almacenPerfil.guardar(new PerfilUsuario(
                        nombre, Consentimiento.VERSION_ACTUAL, fechaConsentimiento, null));
            } catch (Exception e) {
                Log.e(TAG, "No se pudo completar el registro", e);
                // Si algo falla no debe quedar una cuenta a medias
                cuenta.eliminar();
                try {
                    almacenPerfil.eliminar();
                } catch (IOException ignorada) {
                    Log.e(TAG, "No se pudo limpiar el perfil tras el fallo", ignorada);
                }
                errorRegistro = "No se pudo completar el registro. Inténtalo de nuevo.";
            } finally {
                Arrays.fill(contrasena, '\0');
            }
            final String mensajeError = errorRegistro;

            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                establecerOcupado(false);
                if (mensajeError != null) {
                    tvMensaje.setText(mensajeError);
                    return;
                }
                // Cuenta y perfil guardados: ahora se registran las tres referencias faciales
                Intent intent = new Intent(this, CapturaPosesActivity.class);
                intent.putExtra(CapturaPosesActivity.EXTRA_DESDE_REGISTRO, true);
                startActivity(intent);
                finish();
            });
        });
    }

    private void iniciarSesion(String usuario, char[] contrasena) {
        // Durante un bloqueo no se procesa nada, ni siquiera se calcula el hash
        if (controlLogin.estaBloqueado()) {
            Arrays.fill(contrasena, '\0');
            mostrarBloqueo();
            return;
        }

        // Campos vacíos: es un error de uso, no cuenta como intento fallido
        if (usuario.isEmpty() || contrasena.length == 0) {
            Arrays.fill(contrasena, '\0');
            tvMensaje.setText("Ingresa tu usuario y contraseña.");
            return;
        }

        establecerOcupado(true);
        ejecutor.execute(() -> {
            boolean correcto = cuenta.verificar(usuario, contrasena);
            Arrays.fill(contrasena, '\0');

            // El resultado se registra siempre, aunque la pantalla ya no exista
            boolean quedoBloqueado = false;
            boolean registroCompleto = true;
            if (correcto) {
                controlLogin.registrarExito();
                registroCompleto = registroDeRostroCompleto();
            } else {
                quedoBloqueado = controlLogin.registrarFallo();
            }
            final boolean bloqueado = quedoBloqueado;
            final boolean completo = registroCompleto;

            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                establecerOcupado(false);
                if (correcto) {
                    SesionUsuario.iniciar(cuenta.usuario());
                    if (completo) {
                        irAPrincipal();
                    } else {
                        irARegistroDeRostro();
                    }
                } else {
                    etContrasena.setText("");
                    if (bloqueado) {
                        mostrarBloqueo();
                    } else {
                        // Mismo mensaje para usuario o contraseña incorrectos
                        tvMensaje.setText("Usuario o contraseña incorrectos. Intentos restantes: "
                                + controlLogin.intentosRestantes());
                    }
                }
            });
        });
    }

    // Si el perfil existe pero todavía no tiene las tres referencias faciales, hay que completarlo
    private boolean registroDeRostroCompleto() {
        try {
            PerfilUsuario perfil = almacenPerfil.cargar();
            return perfil == null || perfil.cantidadEmbeddings() >= Pose.values().length;
        } catch (IOException e) {
            Log.e(TAG, "No se pudo leer el perfil al iniciar sesión", e);
            return true; // la pantalla principal informará del problema
        }
    }

    // Deshabilita el botón y muestra la cuenta regresiva hasta que termine el bloqueo
    private void mostrarBloqueo() {
        if (temporizador != null) {
            temporizador.cancel();
        }
        long restante = controlLogin.milisegundosRestantes();
        if (restante <= 0) {
            btnAccion.setEnabled(true);
            return;
        }

        btnAccion.setEnabled(false);
        temporizador = new CountDownTimer(restante, 1000) {
            @Override
            public void onTick(long milisegundosHastaFin) {
                long segundos = (milisegundosHastaFin + 999) / 1000;
                tvMensaje.setText("Demasiados intentos fallidos. Intenta de nuevo en " + segundos + " s.");
            }

            @Override
            public void onFinish() {
                tvMensaje.setText("Ya puedes intentarlo de nuevo.");
                btnAccion.setEnabled(true);
            }
        }.start();
    }

    private void establecerOcupado(boolean ocupado) {
        btnAccion.setEnabled(!ocupado);
        if (ocupado) {
            tvMensaje.setText("Procesando…");
        }
    }

    private void irAPrincipal() {
        startActivity(new Intent(this, MainActivity.class));
        finish();
    }

    private void irARegistroDeRostro() {
        Intent intent = new Intent(this, CapturaPosesActivity.class);
        intent.putExtra(CapturaPosesActivity.EXTRA_DESDE_REGISTRO, false);
        startActivity(intent);
        finish();
    }

    private static char[] leerCaracteres(Editable texto) {
        char[] caracteres = new char[texto.length()];
        texto.getChars(0, texto.length(), caracteres, 0);
        return caracteres;
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (temporizador != null) {
            temporizador.cancel();
        }
        ejecutor.shutdown();
    }
}
