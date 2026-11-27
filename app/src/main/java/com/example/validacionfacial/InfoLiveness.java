package com.example.validacionfacial;

// Resultado de la prueba de vida de una sesión de captura: qué desafío se pidió y cómo terminó.
public final class InfoLiveness {

    public enum Resultado { SUPERADA, TIEMPO_AGOTADO, ROSTRO_NO_CONTINUO }

    private final TipoDesafio tipo;
    private final Resultado resultado;
    private final long msDesafio;
    private final int reinicios;

    public InfoLiveness(TipoDesafio tipo, Resultado resultado, long msDesafio, int reinicios) {
        if (tipo == null || resultado == null) {
            throw new IllegalArgumentException("Faltan el tipo de desafío o el resultado");
        }
        this.tipo = tipo;
        this.resultado = resultado;
        this.msDesafio = msDesafio;
        this.reinicios = reinicios;
    }

    public TipoDesafio tipo() {
        return tipo;
    }

    public Resultado resultado() {
        return resultado;
    }

    // Tiempo que tardó el desafío (si se agotó el plazo, el plazo completo)
    public long msDesafio() {
        return msDesafio;
    }

    // Veces que la sesión se reinició por un cambio de rostro
    public int reinicios() {
        return reinicios;
    }

    public boolean superada() {
        return resultado == Resultado.SUPERADA;
    }
}
