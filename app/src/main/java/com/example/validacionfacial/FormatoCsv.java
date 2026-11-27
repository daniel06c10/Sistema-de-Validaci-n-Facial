package com.example.validacionfacial;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

// Convierte filas de prueba a líneas de CSV. Es Java puro, para poder probarlo.
public final class FormatoCsv {

    private static final String[] COLUMNAS = {
            "fecha_hora", "tipo_persona", "id_persona", "iluminacion",
            "sim_frontal", "sim_izquierda", "sim_derecha", "umbral", "decision",
            "ms_carga_modelo", "ms_deteccion_prom", "ms_embedding_prom", "ms_captura_total",
            "ms_comparacion", "mem_captura_pss_kb", "mem_captura_heap_kb", "mem_panel_pss_kb",
            "nota",
            "tipo_ataque", "desafio", "resultado_vida", "ms_desafio", "reinicios_sesion"
    };

    private final char separador;
    private final char decimal;

    // Excel en español: new FormatoCsv(';', ',')  |  CSV estándar: new FormatoCsv(',', '.')
    public FormatoCsv(char separador, char decimal) {
        if (separador == decimal) {
            throw new IllegalArgumentException("El separador de columnas y el decimal deben ser distintos");
        }
        this.separador = separador;
        this.decimal = decimal;
    }

    public String encabezado() {
        return String.join(String.valueOf(separador), COLUMNAS);
    }

    public String linea(FilaPrueba f) {
        List<String> campos = new ArrayList<>();
        campos.add(campo(f.fechaHora));
        campos.add(campo(f.tipoPersona));
        campos.add(campo(f.idPersona));
        campos.add(campo(f.iluminacion));
        campos.add(numero(f.simFrontal, 3));
        campos.add(numero(f.simIzquierda, 3));
        campos.add(numero(f.simDerecha, 3));
        campos.add(numero(f.umbral, 2));
        campos.add(f.aprobada ? "ACEPTADA" : "RECHAZADA");
        campos.add(numero(f.msCargaModelo, 1));
        campos.add(numero(f.msDeteccionProm, 1));
        campos.add(numero(f.msEmbeddingProm, 1));
        campos.add(numero(f.msCapturaTotal, 1));
        campos.add(numero(f.msComparacion, 3));
        campos.add(String.valueOf(f.memCapturaPssKb));
        campos.add(String.valueOf(f.memCapturaHeapKb));
        campos.add(String.valueOf(f.memPanelPssKb));
        campos.add(campo(f.nota));
        campos.add(campo(f.tipoAtaque));
        campos.add(campo(f.desafio));
        campos.add(campo(f.resultadoVida));
        campos.add(numero(f.msDesafio, 0));
        campos.add(String.valueOf(f.reiniciosSesion));
        return String.join(String.valueOf(separador), campos);
    }

    // true si el encabezado de un archivo ya existente es una versión anterior de este
    // (le faltan columnas al final): sus filas se pueden completar sin perder nada
    public boolean esEncabezadoAnterior(String encabezadoDelArchivo) {
        return encabezadoDelArchivo != null
                && !encabezado().equals(encabezadoDelArchivo)
                && encabezado().startsWith(encabezadoDelArchivo + separador);
    }

    // Añade al final de una fila antigua los separadores de las columnas nuevas (quedan vacías)
    public String completarLinea(String linea, String encabezadoDelArchivo) {
        int faltan = contarSeparadores(encabezado()) - contarSeparadores(encabezadoDelArchivo);
        StringBuilder completa = new StringBuilder(linea);
        for (int i = 0; i < faltan; i++) {
            completa.append(separador);
        }
        return completa.toString();
    }

    private int contarSeparadores(String texto) {
        int cuenta = 0;
        for (int i = 0; i < texto.length(); i++) {
            if (texto.charAt(i) == separador) {
                cuenta++;
            }
        }
        return cuenta;
    }

    // Un valor no medido (NaN) queda como celda vacía
    private String numero(float valor, int decimales) {
        if (Float.isNaN(valor) || Float.isInfinite(valor)) {
            return "";
        }
        return String.format(Locale.US, "%." + decimales + "f", valor).replace('.', decimal);
    }

    // Los saltos de línea se sustituyen por espacios para que cada fila ocupe una sola línea
    private String campo(String valor) {
        if (valor == null) {
            return "";
        }
        String limpio = valor.replace('\r', ' ').replace('\n', ' ');
        boolean requiereComillas = limpio.indexOf(separador) >= 0 || limpio.indexOf('"') >= 0;
        if (requiereComillas) {
            return "\"" + limpio.replace("\"", "\"\"") + "\"";
        }
        return limpio;
    }
}