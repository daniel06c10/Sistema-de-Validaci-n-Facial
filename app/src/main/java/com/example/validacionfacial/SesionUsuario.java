package com.example.validacionfacial;

// Estado de la sesión, solo en memoria: al cerrar la app se pierde
// y se vuelve a pedir el inicio de sesión.
public final class SesionUsuario {

    private static volatile String usuarioActivo = null;

    private SesionUsuario() {
    }

    public static void iniciar(String usuario) {
        usuarioActivo = usuario;
    }

    public static void cerrar() {
        usuarioActivo = null;
    }

    public static boolean estaActiva() {
        return usuarioActivo != null;
    }

    public static String usuario() {
        return usuarioActivo == null ? "" : usuarioActivo;
    }
}
