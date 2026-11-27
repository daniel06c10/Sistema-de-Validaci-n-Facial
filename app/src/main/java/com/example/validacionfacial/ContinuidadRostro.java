package com.example.validacionfacial;

// Comprueba que toda la sesión de captura la hace el mismo rostro, usando el identificador de
// seguimiento de ML Kit. ML Kit a veces cambia el identificador de un mismo rostro durante un
// instante (movimiento brusco, giro de cabeza, parpadeo). Para no penalizar a quien es honesto,
// un cambio solo cuenta si el nuevo identificador PERSISTE; los cambios breves se ignoran.
// Si el cambio es real, la sesión se reinicia (hasta un máximo de veces); pasado ese máximo se rechaza.
// Es Java puro, para poder probarla sin cámara.
public final class ContinuidadRostro {

    public enum Veredicto { CONTINUA, REINICIO, EXCEDIDO }

    // Un identificador debe verse al menos este tiempo para fijarse como referencia o para contar como cambio
    static final long PERSISTENCIA_MS = 400;
    // Si pasa más tiempo que esto sin ver el identificador candidato, se empieza a contar de nuevo
    static final long HUECO_MAX_MS = 300;

    private final int maxReinicios;
    private int reinicios;

    private Integer idReferencia;   // rostro fijado de la sesión (null hasta que persiste)

    private Integer idPendiente;    // candidato a ser la referencia
    private long inicioPendiente;
    private long ultimoPendiente;

    private Integer idCambio;       // candidato a "cambio de rostro"
    private long inicioCambio;
    private long ultimoCambio;

    public ContinuidadRostro(int maxReinicios) {
        if (maxReinicios < 0) {
            throw new IllegalArgumentException("El máximo de reinicios no puede ser negativo");
        }
        this.maxReinicios = maxReinicios;
    }

    // Se llama con el identificador del único rostro de cada fotograma (puede ser null) y la hora en ms
    public Veredicto observar(Integer idSeguimiento, long ahoraMs) {
        if (idSeguimiento == null) {
            return Veredicto.CONTINUA;
        }

        if (idReferencia == null) {
            if (idSeguimiento.equals(idPendiente) && ahoraMs - ultimoPendiente <= HUECO_MAX_MS) {
                ultimoPendiente = ahoraMs;
            } else {
                idPendiente = idSeguimiento;
                inicioPendiente = ahoraMs;
                ultimoPendiente = ahoraMs;
            }
            if (ahoraMs - inicioPendiente >= PERSISTENCIA_MS) {
                idReferencia = idPendiente;
                idCambio = null;
            }
            return Veredicto.CONTINUA;
        }

        if (idReferencia.equals(idSeguimiento)) {
            idCambio = null; // vuelve el rostro de referencia: el cambio fue un parpadeo del seguimiento
            return Veredicto.CONTINUA;
        }

        if (idSeguimiento.equals(idCambio) && ahoraMs - ultimoCambio <= HUECO_MAX_MS) {
            ultimoCambio = ahoraMs;
        } else {
            idCambio = idSeguimiento;
            inicioCambio = ahoraMs;
            ultimoCambio = ahoraMs;
        }
        if (ahoraMs - inicioCambio < PERSISTENCIA_MS) {
            return Veredicto.CONTINUA;
        }

        if (reinicios >= maxReinicios) {
            return Veredicto.EXCEDIDO;
        }
        reinicios++;
        idReferencia = null;
        idPendiente = null;
        idCambio = null;
        return Veredicto.REINICIO;
    }

    // Reinicios concedidos hasta ahora
    public int reinicios() {
        return reinicios;
    }
}