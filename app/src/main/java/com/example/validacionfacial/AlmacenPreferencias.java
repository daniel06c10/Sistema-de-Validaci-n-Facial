package com.example.validacionfacial;

import android.content.Context;
import android.content.SharedPreferences;

// Guarda los contadores de intentos en SharedPreferences privadas,
// para que persistan aunque se cierre la app.
public class AlmacenPreferencias implements ControlIntentos.Almacen {

    private final SharedPreferences preferencias;

    public AlmacenPreferencias(Context contexto, String archivo) {
        preferencias = contexto.getApplicationContext()
                .getSharedPreferences(archivo, Context.MODE_PRIVATE);
    }

    @Override
    public int leerEntero(String clave, int valorPorDefecto) {
        return preferencias.getInt(clave, valorPorDefecto);
    }

    @Override
    public long leerLargo(String clave, long valorPorDefecto) {
        return preferencias.getLong(clave, valorPorDefecto);
    }

    // commit() escribe de forma síncrona: un fallo registrado no se pierde si la app se cierra enseguida
    @Override
    public void guardarEntero(String clave, int valor) {
        preferencias.edit().putInt(clave, valor).commit();
    }

    @Override
    public void guardarLargo(String clave, long valor) {
        preferencias.edit().putLong(clave, valor).commit();
    }
}