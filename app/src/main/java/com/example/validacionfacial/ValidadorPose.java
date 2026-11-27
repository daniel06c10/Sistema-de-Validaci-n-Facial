package com.example.validacionfacial;

// Decide si el rostro detectado cumple las condiciones de una pose.
// Es Java puro: recibe los ángulos ya medidos, para poder probarlo sin cámara.
public class ValidadorPose {

    // Convierte el ángulo Y de ML Kit en "giro hacia la izquierda del usuario" (positivo = izquierda).
    // Si en la calibración resulta que el sentido es el contrario, cambiar a -1f.
    public static final float SIGNO_YAW_IZQUIERDA = 1f;

    // Valores por defecto (grados, salvo el tamaño). Se ajustan con la calibración.
    public static final float FRONTAL_GIRO_MAX = 10f;
    public static final float LATERAL_GIRO_MIN = 30f;
    public static final float LATERAL_GIRO_MAX = 45f;
    public static final float INCLINACION_MAX = 15f;   // cabeza arriba o abajo
    public static final float ROTACION_MAX = 15f;      // cabeza inclinada hacia un hombro
    public static final float TAMANO_MIN = 0.25f;      // ancho del rostro / ancho de la imagen
    public static final float TAMANO_MAX = 0.65f;

    public enum Motivo {
        CORRECTA, SIN_ROSTRO, VARIOS_ROSTROS, ROSTRO_PEQUENO, ROSTRO_GRANDE,
        INCLINACION_EXCESIVA, ROTACION_EXCESIVA, MIRAR_DE_FRENTE,
        GIRAR_MAS, GIRAR_MENOS, SENTIDO_CONTRARIO
    }

    public static final class Evaluacion {
        public final boolean valida;
        public final Motivo motivo;
        public final String mensaje; // instrucción para mostrar al usuario

        Evaluacion(Motivo motivo, String mensaje) {
            this.valida = motivo == Motivo.CORRECTA;
            this.motivo = motivo;
            this.mensaje = mensaje;
        }
    }

    private final float frontalGiroMax;
    private final float lateralGiroMin;
    private final float lateralGiroMax;
    private final float inclinacionMax;
    private final float rotacionMax;
    private final float tamanoMin;
    private final float tamanoMax;

    public ValidadorPose() {
        this(FRONTAL_GIRO_MAX, LATERAL_GIRO_MIN, LATERAL_GIRO_MAX,
                INCLINACION_MAX, ROTACION_MAX, TAMANO_MIN, TAMANO_MAX);
    }

    public ValidadorPose(float frontalGiroMax, float lateralGiroMin, float lateralGiroMax,
                         float inclinacionMax, float rotacionMax, float tamanoMin, float tamanoMax) {
        if (frontalGiroMax <= 0 || lateralGiroMin <= 0 || lateralGiroMin >= lateralGiroMax
                || inclinacionMax <= 0 || rotacionMax <= 0 || tamanoMin <= 0 || tamanoMin >= tamanoMax) {
            throw new IllegalArgumentException("Umbrales de pose no válidos");
        }
        this.frontalGiroMax = frontalGiroMax;
        this.lateralGiroMin = lateralGiroMin;
        this.lateralGiroMax = lateralGiroMax;
        this.inclinacionMax = inclinacionMax;
        this.rotacionMax = rotacionMax;
        this.tamanoMin = tamanoMin;
        this.tamanoMax = tamanoMax;
    }

    public static float giroHaciaIzquierda(float yawMlKit) {
        return SIGNO_YAW_IZQUIERDA * yawMlKit;
    }

    // giroIzquierda: positivo si el usuario gira hacia su izquierda, negativo si hacia su derecha
    public Evaluacion evaluar(Pose pose, int cantidadRostros, float giroIzquierda,
                              float inclinacion, float rotacion, float proporcionTamano) {
        if (cantidadRostros == 0) {
            return new Evaluacion(Motivo.SIN_ROSTRO, "No se detecta tu rostro. Colócate frente a la cámara.");
        }
        if (cantidadRostros > 1) {
            return new Evaluacion(Motivo.VARIOS_ROSTROS, "Debe aparecer una sola persona.");
        }
        if (proporcionTamano < tamanoMin) {
            return new Evaluacion(Motivo.ROSTRO_PEQUENO, "Acércate un poco a la cámara.");
        }
        if (proporcionTamano > tamanoMax) {
            return new Evaluacion(Motivo.ROSTRO_GRANDE, "Aléjate un poco de la cámara.");
        }
        if (Math.abs(inclinacion) > inclinacionMax) {
            return new Evaluacion(Motivo.INCLINACION_EXCESIVA,
                    "Mantén la cabeza a la altura de la cámara, sin subir ni bajar el mentón.");
        }
        if (Math.abs(rotacion) > rotacionMax) {
            return new Evaluacion(Motivo.ROTACION_EXCESIVA, "No inclines la cabeza hacia un hombro.");
        }

        if (pose == Pose.FRONTAL) {
            if (Math.abs(giroIzquierda) > frontalGiroMax) {
                return new Evaluacion(Motivo.MIRAR_DE_FRENTE, "Mira de frente a la cámara.");
            }
            return correcta();
        }
        return evaluarLateral(pose, giroIzquierda);
    }

    private Evaluacion evaluarLateral(Pose pose, float giroIzquierda) {
        // Para la pose derecha se invierte el signo, y así la lógica es la misma para los dos lados
        float giro = pose == Pose.IZQUIERDA ? giroIzquierda : -giroIzquierda;
        String lado = pose == Pose.IZQUIERDA ? "izquierda" : "derecha";

        if (giro < 0) {
            return new Evaluacion(Motivo.SENTIDO_CONTRARIO, "Gira la cabeza hacia tu " + lado + ".");
        }
        if (giro < lateralGiroMin) {
            return new Evaluacion(Motivo.GIRAR_MAS, "Gira un poco más la cabeza hacia tu " + lado + ".");
        }
        if (giro > lateralGiroMax) {
            return new Evaluacion(Motivo.GIRAR_MENOS, "Gira un poco menos.");
        }
        return correcta();
    }

    private static Evaluacion correcta() {
        return new Evaluacion(Motivo.CORRECTA, "Pose correcta. No te muevas.");
    }
}