package com.example.validacionfacial;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.Base64;

// Cuenta local única del dispositivo.
// Guarda el usuario, la sal y el hash de la contraseña; nunca la contraseña.
public class CuentaLocal {

    private static final String ARCHIVO = "cuenta";
    private static final String CLAVE_USUARIO = "usuario";
    private static final String CLAVE_SAL = "sal";
    private static final String CLAVE_HASH = "hash";
    private static final String CLAVE_ITERACIONES = "iteraciones";

    private final SharedPreferences preferencias;

    public CuentaLocal(Context contexto) {
        preferencias = contexto.getApplicationContext()
                .getSharedPreferences(ARCHIVO, Context.MODE_PRIVATE);
    }

    public boolean existe() {
        return preferencias.contains(CLAVE_HASH);
    }

    public String usuario() {
        return preferencias.getString(CLAVE_USUARIO, "");
    }

    public void eliminar() {
        preferencias.edit().clear().commit();
    }

    // Operación lenta (calcula el hash): llamar desde un hilo secundario
    public void crear(String usuario, char[] contrasena) {
        byte[] sal = HashContrasena.generarSal();
        int iteraciones = HashContrasena.ITERACIONES_POR_DEFECTO;
        byte[] hash = HashContrasena.calcular(contrasena, sal, iteraciones);

        preferencias.edit()
                .putString(CLAVE_USUARIO, usuario.trim())
                .putString(CLAVE_SAL, Base64.getEncoder().encodeToString(sal))
                .putString(CLAVE_HASH, Base64.getEncoder().encodeToString(hash))
                .putInt(CLAVE_ITERACIONES, iteraciones)
                .commit();
    }

    // Operación lenta: llamar desde un hilo secundario
    public boolean verificar(String usuario, char[] contrasena) {
        if (!existe()) {
            return false;
        }
        byte[] sal = Base64.getDecoder().decode(preferencias.getString(CLAVE_SAL, ""));
        byte[] hash = Base64.getDecoder().decode(preferencias.getString(CLAVE_HASH, ""));
        int iteraciones = preferencias.getInt(CLAVE_ITERACIONES, HashContrasena.ITERACIONES_POR_DEFECTO);

        // Se evalúan siempre las dos comprobaciones, para que el tiempo no revele cuál falló
        boolean claveCorrecta = HashContrasena.verificar(contrasena, sal, iteraciones, hash);
        boolean usuarioCorrecto = usuario.trim().equalsIgnoreCase(preferencias.getString(CLAVE_USUARIO, ""));
        return claveCorrecta && usuarioCorrecto;
    }
}