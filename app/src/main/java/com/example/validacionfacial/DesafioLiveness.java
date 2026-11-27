package com.example.validacionfacial;

// Máquina de estados de un desafío de prueba de vida: parpadear o girar la cabeza hacia un lado.
// Es Java puro: recibe observaciones ya medidas y el instante actual, para poder probarla sin cámara.
public class DesafioLiveness {

    public enum Estado { EN_CURSO, SUPERADO, TIEMPO_AGOTADO }

    // Valores de partida; se ajustan con la calibración
    public static final long PLAZO_MS = 20_000L;
    public static final float GIRO_BASE_MAX = 15f;        // rostro "de frente" al empezar
    public static final float GIRO_DESAFIO_MIN = 25f;     // giro que cuenta como superado
    public static final int FOTOGRAMAS_GIRO = 2;          // seguidos, para descartar un fotograma erróneo
    public static final long TOLERANCIA_SIN_ROSTRO_MS = 1500L;

    private final DetectorParpadeo detectorParpadeo;

    private TipoDesafio tipo;
    private Estado estado = Estado.EN_CURSO;
    private long inicioMs;
    private long ultimoRostroValidoMs;
    private boolean ausenciaProcesada;
    private boolean baseVista;
    private int fotogramasGiro;
    private Integer idRostro;
    private int reinicios;

    public DesafioLiveness() {
        this(new DetectorParpadeo());
    }

    public DesafioLiveness(DetectorParpadeo detectorParpadeo) {
        this.detectorParpadeo = detectorParpadeo;
    }

    public void iniciar(TipoDesafio nuevoTipo, long ahoraMs) {
        tipo = nuevoTipo;
        estado = Estado.EN_CURSO;
        inicioMs = ahoraMs;
        ultimoRostroValidoMs = ahoraMs;
        reinicios = 0;
        limpiarAccion();
    }

    public Estado actualizar(ObservacionRostro obs, long ahoraMs) {
        if (tipo == null || estado != Estado.EN_CURSO) {
            return estado;
        }
        if (ahoraMs - inicioMs >= PLAZO_MS) {
            estado = Estado.TIEMPO_AGOTADO;
            return estado;
        }

        if (obs.cantidadRostros != 1) {
            // Sin un rostro único durante demasiado tiempo, la acción empieza de nuevo (el plazo sigue corriendo)
            if (ahoraMs - ultimoRostroValidoMs > TOLERANCIA_SIN_ROSTRO_MS && !ausenciaProcesada) {
                reiniciarAccion();
                ausenciaProcesada = true;
            }
            return estado;
        }
        ausenciaProcesada = false;
        ultimoRostroValidoMs = ahoraMs;

        // La acción debe completarla un único rostro, de principio a fin
        if (obs.idSeguimiento != null) {
            if (idRostro == null) {
                idRostro = obs.idSeguimiento;
            } else if (!idRostro.equals(obs.idSeguimiento)) {
                reiniciarAccion();
                idRostro = obs.idSeguimiento;
                return estado;
            }
        }

        boolean superado = tipo == TipoDesafio.PARPADEO
                ? evaluarParpadeo(obs, ahoraMs)
                : evaluarGiro(obs);
        if (superado) {
            estado = Estado.SUPERADO;
        }
        return estado;
    }

    private boolean evaluarGiro(ObservacionRostro obs) {
        // Para el giro a la derecha se invierte el signo, y así la lógica es la misma para los dos lados
        float giro = tipo == TipoDesafio.GIRO_IZQUIERDA ? obs.giroIzquierda : -obs.giroIzquierda;

        // Primero el rostro debe verse de frente: así un giro que ya estaba hecho no cuenta
        if (!baseVista) {
            if (Math.abs(obs.giroIzquierda) <= GIRO_BASE_MAX) {
                baseVista = true;
            }
            return false;
        }

        fotogramasGiro = giro >= GIRO_DESAFIO_MIN ? fotogramasGiro + 1 : 0;
        return fotogramasGiro >= FOTOGRAMAS_GIRO;
    }

    private boolean evaluarParpadeo(ObservacionRostro obs, long ahoraMs) {
        if (obs.probOjoIzquierdo == null || obs.probOjoDerecho == null) {
            return false;
        }
        float izquierdo = obs.probOjoIzquierdo;
        float derecho = obs.probOjoDerecho;
        boolean deFrente = Math.abs(obs.giroIzquierda) <= GIRO_BASE_MAX;

        if (!baseVista) {
            if (deFrente && Math.min(izquierdo, derecho) >= DetectorParpadeo.UMBRAL_ABIERTO) {
                baseVista = true;
            } else {
                return false;
            }
        }
        // Con la cabeza girada los ojos se ven parcialmente: esos fotogramas no se usan
        if (!deFrente) {
            return false;
        }
        return detectorParpadeo.actualizar(izquierdo, derecho, ahoraMs);
    }

    private void limpiarAccion() {
        baseVista = false;
        fotogramasGiro = 0;
        idRostro = null;
        ausenciaProcesada = false;
        detectorParpadeo.reiniciar();
    }

    private void reiniciarAccion() {
        limpiarAccion();
        reinicios++;
    }

    // Instrucción para mostrar al usuario
    public String mensaje() {
        if (tipo == null) {
            return "";
        }
        return baseVista ? tipo.instruccion() : "Mira de frente a la cámara";
    }

    public int segundosRestantes(long ahoraMs) {
        long restante = PLAZO_MS - (ahoraMs - inicioMs);
        return (int) Math.max(0L, (restante + 999) / 1000);
    }

    public Estado estado() {
        return estado;
    }

    public TipoDesafio tipo() {
        return tipo;
    }

    public int reinicios() {
        return reinicios;
    }
}