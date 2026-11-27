package com.example.validacionfacial;

// Detecta un parpadeo a partir de la probabilidad de ojos abiertos de cada fotograma:
// ojos abiertos, luego cerrados (con un descenso rápido) y luego abiertos otra vez.
// Es Java puro: el tiempo se recibe como parámetro.
public class DetectorParpadeo {

    // Valores ajustados con la calibración de la etapa 12A
    public static final float UMBRAL_ABIERTO = 0.60f;
    public static final float UMBRAL_CERRADO = 0.20f;
    public static final long DURACION_MAX_CERRADO_MS = 1000L;
    // Tiempo máximo entre el último fotograma con ojos abiertos y el primero con ojos cerrados.
    // Un cierre lento y gradual de los ojos no es un parpadeo.
    public static final long DESCENSO_MAX_MS = 500L;

    private enum Fase { ESPERANDO_OJOS_ABIERTOS, OJOS_ABIERTOS, OJOS_CERRADOS }

    private final float umbralAbierto;
    private final float umbralCerrado;
    private final long duracionMaxCerradoMs;
    private final long descensoMaxMs;

    private Fase fase = Fase.ESPERANDO_OJOS_ABIERTOS;
    private long ultimoAbiertoMs;
    private long inicioCerradoMs;

    public DetectorParpadeo() {
        this(UMBRAL_ABIERTO, UMBRAL_CERRADO, DURACION_MAX_CERRADO_MS, DESCENSO_MAX_MS);
    }

    public DetectorParpadeo(float umbralAbierto, float umbralCerrado, long duracionMaxCerradoMs) {
        this(umbralAbierto, umbralCerrado, duracionMaxCerradoMs, DESCENSO_MAX_MS);
    }

    public DetectorParpadeo(float umbralAbierto, float umbralCerrado, long duracionMaxCerradoMs,
                            long descensoMaxMs) {
        if (umbralCerrado <= 0 || umbralAbierto >= 1 || umbralCerrado >= umbralAbierto
                || duracionMaxCerradoMs <= 0 || descensoMaxMs <= 0) {
            throw new IllegalArgumentException("Umbrales de parpadeo no válidos");
        }
        this.umbralAbierto = umbralAbierto;
        this.umbralCerrado = umbralCerrado;
        this.duracionMaxCerradoMs = duracionMaxCerradoMs;
        this.descensoMaxMs = descensoMaxMs;
    }

    // Devuelve true en el fotograma en que se completa un parpadeo
    public boolean actualizar(float probOjoIzquierdo, float probOjoDerecho, long ahoraMs) {
        // Los dos ojos deben coincidir: un guiño (un solo ojo) no es un parpadeo
        boolean abiertos = Math.min(probOjoIzquierdo, probOjoDerecho) >= umbralAbierto;
        boolean cerrados = Math.max(probOjoIzquierdo, probOjoDerecho) <= umbralCerrado;

        switch (fase) {
            case ESPERANDO_OJOS_ABIERTOS:
                if (abiertos) {
                    fase = Fase.OJOS_ABIERTOS;
                    ultimoAbiertoMs = ahoraMs;
                }
                return false;

            case OJOS_ABIERTOS:
                if (abiertos) {
                    ultimoAbiertoMs = ahoraMs;
                } else if (cerrados) {
                    if (ahoraMs - ultimoAbiertoMs <= descensoMaxMs) {
                        fase = Fase.OJOS_CERRADOS;
                        inicioCerradoMs = ahoraMs;
                    } else {
                        // Cierre gradual: no cuenta; hay que volver a ver los ojos abiertos
                        fase = Fase.ESPERANDO_OJOS_ABIERTOS;
                    }
                }
                return false;

            default: // OJOS_CERRADOS
                if (abiertos) {
                    boolean parpadeoValido = ahoraMs - inicioCerradoMs <= duracionMaxCerradoMs;
                    fase = Fase.OJOS_ABIERTOS;
                    ultimoAbiertoMs = ahoraMs;
                    return parpadeoValido;
                }
                if (ahoraMs - inicioCerradoMs > duracionMaxCerradoMs) {
                    // Ojos cerrados demasiado tiempo: no es un parpadeo
                    fase = Fase.ESPERANDO_OJOS_ABIERTOS;
                }
                return false;
        }
    }

    public void reiniciar() {
        fase = Fase.ESPERANDO_OJOS_ABIERTOS;
    }
}