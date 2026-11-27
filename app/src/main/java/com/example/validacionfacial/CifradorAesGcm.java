package com.example.validacionfacial;

import java.nio.ByteBuffer;
import java.security.GeneralSecurityException;
import java.util.function.Supplier;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

// Cifra con AES-GCM. El resultado es: IV (12 bytes) + datos cifrados + etiqueta de autenticación (16 bytes).
// La clave se pide a un proveedor: en la app viene del Keystore; en las pruebas, de una clave normal.
public class CifradorAesGcm implements Cifrador {

    private static final String TRANSFORMACION = "AES/GCM/NoPadding";
    private static final int LONGITUD_IV = 12;
    private static final int LONGITUD_ETIQUETA_BITS = 128;

    private final Supplier<SecretKey> proveedorClave;

    public CifradorAesGcm(Supplier<SecretKey> proveedorClave) {
        this.proveedorClave = proveedorClave;
    }

    @Override
    public byte[] cifrar(byte[] datos) throws GeneralSecurityException {
        Cipher cifrador = Cipher.getInstance(TRANSFORMACION);
        // El IV lo genera el propio cifrador, distinto en cada operación
        cifrador.init(Cipher.ENCRYPT_MODE, proveedorClave.get());
        byte[] iv = cifrador.getIV();
        if (iv.length != LONGITUD_IV) {
            throw new GeneralSecurityException("Longitud de IV inesperada: " + iv.length);
        }
        byte[] cifrado = cifrador.doFinal(datos);

        return ByteBuffer.allocate(iv.length + cifrado.length)
                .put(iv)
                .put(cifrado)
                .array();
    }

    @Override
    public byte[] descifrar(byte[] datosCifrados) throws GeneralSecurityException {
        if (datosCifrados.length < LONGITUD_IV + LONGITUD_ETIQUETA_BITS / 8) {
            throw new GeneralSecurityException("Los datos cifrados son demasiado cortos");
        }
        Cipher cifrador = Cipher.getInstance(TRANSFORMACION);
        GCMParameterSpec parametros = new GCMParameterSpec(LONGITUD_ETIQUETA_BITS, datosCifrados, 0, LONGITUD_IV);
        cifrador.init(Cipher.DECRYPT_MODE, proveedorClave.get(), parametros);
        // Si los datos fueron alterados, doFinal lanza una excepción en lugar de devolver basura
        return cifrador.doFinal(datosCifrados, LONGITUD_IV, datosCifrados.length - LONGITUD_IV);
    }
}