package com.example.validacionfacial;

// Una fila del CSV: el resultado de una validación en modo de pruebas
public final class FilaPrueba {

    public String fechaHora;
    public String tipoPersona;      // "PROPIA" u "OTRA"
    public String idPersona;
    public String iluminacion;      // "Buena", "Media" o "Baja"
    public float simFrontal;
    public float simIzquierda;
    public float simDerecha;
    public float umbral;
    public boolean aprobada;
    public float msCargaModelo;
    public float msDeteccionProm;
    public float msEmbeddingProm;
    public float msCapturaTotal;
    public float msComparacion;
    public int memCapturaPssKb;
    public int memCapturaHeapKb;
    public int memPanelPssKb;
    public String nota;

    // Etapa 12B (al final, para no mover las columnas anteriores)
    public String tipoAtaque;       // "NINGUNO", "FOTO_IMPRESA", "FOTO_PANTALLA" o "VIDEO"
    public String desafio;          // nombre del TipoDesafio pedido
    public String resultadoVida;    // "SUPERADA", "TIEMPO_AGOTADO" o "ROSTRO_NO_CONTINUO"
    public float msDesafio;
    public int reiniciosSesion;     // reinicios de la sesión por cambio de rostro
}