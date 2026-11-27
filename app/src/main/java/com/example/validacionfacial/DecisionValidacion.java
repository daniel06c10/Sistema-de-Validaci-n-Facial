package com.example.validacionfacial;

// Decide si la persona capturada coincide con la registrada.
// Regla vigente (caso A): las tres poses deben alcanzar individualmente el umbral.
// Además, la prueba de vida debe haberse superado (etapa 12B).
public class DecisionValidacion {

    // Umbral de similitud coseno por pose. Se ajustará con los datos de otras personas.
    public static final float UMBRAL_SIMILITUD = 0.55f;

    public static final String MENSAJE_VIDA_NO_VALIDADA = "La prueba de vida no ha sido validada.";

    // Decisión sobre una sola similitud (versión de una pose, se conserva)
    public static class Resultado {
        public final boolean aprobada;
        public final float similitud;
        public final String motivo;

        Resultado(boolean aprobada, float similitud, String motivo) {
            this.aprobada = aprobada;
            this.similitud = similitud;
            this.motivo = motivo;
        }
    }

    public static Resultado evaluar(float similitud) {
        boolean aprobada = similitud >= UMBRAL_SIMILITUD;
        String motivo = aprobada
                ? "La similitud alcanza el umbral: es la misma persona."
                : "La similitud no alcanza el umbral: no coincide con la referencia.";
        return new Resultado(aprobada, similitud, motivo);
    }

    // Decisión sobre las tres poses, en el orden de Pose.values()
    public static final class ResultadoPoses {
        public final boolean aprobada;
        public final String motivo;
        // false si la decisión es un rechazo por no haber superado la prueba de vida
        public final boolean vidaSuperada;
        private final float[] similitudes;
        private final boolean[] posesAprobadas;

        ResultadoPoses(boolean aprobada, float[] similitudes, boolean[] posesAprobadas,
                       String motivo, boolean vidaSuperada) {
            this.aprobada = aprobada;
            this.similitudes = similitudes.clone();
            this.posesAprobadas = posesAprobadas.clone();
            this.motivo = motivo;
            this.vidaSuperada = vidaSuperada;
        }

        public float similitud(Pose pose) {
            return similitudes[pose.ordinal()];
        }

        public boolean poseAprobada(Pose pose) {
            return posesAprobadas[pose.ordinal()];
        }
    }

    // Caso A: se aprueba solo si TODAS las poses alcanzan el umbral (sin considerar la prueba de vida)
    public static ResultadoPoses evaluarPoses(float[] similitudes) {
        Pose[] poses = Pose.values();
        if (similitudes == null || similitudes.length != poses.length) {
            throw new IllegalArgumentException(
                    "Se esperaban " + poses.length + " similitudes, una por pose");
        }

        boolean[] aprobadas = new boolean[poses.length];
        StringBuilder fallidas = new StringBuilder();
        boolean todas = true;
        for (int i = 0; i < poses.length; i++) {
            // Una similitud no válida (NaN) nunca alcanza el umbral
            aprobadas[i] = similitudes[i] >= UMBRAL_SIMILITUD;
            if (!aprobadas[i]) {
                todas = false;
                if (fallidas.length() > 0) {
                    fallidas.append(", ");
                }
                fallidas.append(poses[i].nombre());
            }
        }

        String motivo = todas
                ? "Las tres poses alcanzan el umbral: es la misma persona."
                : "No coincide con la referencia en: " + fallidas + ".";
        return new ResultadoPoses(todas, similitudes, aprobadas, motivo, true);
    }

    // Decisión completa: la prueba de vida es condición necesaria, aunque las similitudes sean altas
    public static ResultadoPoses evaluarConVida(float[] similitudes, boolean vidaSuperada) {
        ResultadoPoses poses = evaluarPoses(similitudes);
        if (vidaSuperada) {
            return poses;
        }
        return new ResultadoPoses(false, similitudes, poses.posesAprobadas,
                MENSAJE_VIDA_NO_VALIDADA, false);
    }

    // Rechazo por prueba de vida fallida: la sesión terminó antes de tomar las imágenes de prueba,
    // así que no hay similitudes (NaN) y ninguna pose cuenta como aprobada
    public static ResultadoPoses rechazadaPorVida() {
        int total = Pose.values().length;
        float[] sinDatos = new float[total];
        java.util.Arrays.fill(sinDatos, Float.NaN);
        return new ResultadoPoses(false, sinDatos, new boolean[total], MENSAJE_VIDA_NO_VALIDADA, false);
    }
}