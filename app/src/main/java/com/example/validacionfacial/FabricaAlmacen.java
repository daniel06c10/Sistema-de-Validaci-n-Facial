package com.example.validacionfacial;

import android.content.Context;

import java.io.File;

// Construye el almacén real del perfil: archivo privado de la app y clave del Android Keystore.
public final class FabricaAlmacen {

    private static final String ARCHIVO_PERFIL = "perfil.bin";

    private FabricaAlmacen() {
    }

    public static AlmacenPerfil crearAlmacenPerfil(Context contexto) {
        File archivo = new File(contexto.getApplicationContext().getFilesDir(), ARCHIVO_PERFIL);
        return new AlmacenPerfil(archivo, new CifradorAesGcm(
                () -> GestorClaveKeystore.obtenerOCrearClave(GestorClaveKeystore.ALIAS_PERFIL)));
    }
}

