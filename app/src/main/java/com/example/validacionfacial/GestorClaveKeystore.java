package com.example.validacionfacial;

import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;

import java.io.IOException;
import java.security.GeneralSecurityException;
import java.security.Key;
import java.security.KeyStore;

import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;

// Crea y recupera la clave AES guardada en Android Keystore.
// La clave no sale del sistema: la app solo puede pedirle que cifre o descifre.
public final class GestorClaveKeystore {

    public static final String ALIAS_PERFIL = "clave_perfil";

    private static final String PROVEEDOR = "AndroidKeyStore";

    private GestorClaveKeystore() {
    }

    // Devuelve la clave con ese nombre; si no existe todavía, la crea
    public static SecretKey obtenerOCrearClave(String alias) {
        try {
            KeyStore almacen = KeyStore.getInstance(PROVEEDOR);
            almacen.load(null);

            Key existente = almacen.getKey(alias, null);
            if (existente instanceof SecretKey) {
                return (SecretKey) existente;
            }

            KeyGenerator generador = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, PROVEEDOR);
            generador.init(new KeyGenParameterSpec.Builder(
                    alias, KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setKeySize(256)
                    .build());
            return generador.generateKey();
        } catch (GeneralSecurityException | IOException e) {
            throw new IllegalStateException("No se pudo obtener la clave del Keystore", e);
        }
    }

    // Borrar la clave deja ilegibles los datos cifrados con ella
    public static void eliminarClave(String alias) {
        try {
            KeyStore almacen = KeyStore.getInstance(PROVEEDOR);
            almacen.load(null);
            if (almacen.containsAlias(alias)) {
                almacen.deleteEntry(alias);
            }
        } catch (GeneralSecurityException | IOException e) {
            throw new IllegalStateException("No se pudo eliminar la clave del Keystore", e);
        }
    }
}
