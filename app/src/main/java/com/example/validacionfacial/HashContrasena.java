package com.example.validacionfacial;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.spec.InvalidKeySpecException;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

// Genera y verifica hashes de contraseñas con PBKDF2-HMAC-SHA256 y sal aleatoria.
public final class HashContrasena {

    // Valor recomendado por OWASP para PBKDF2-HMAC-SHA256.
    // Se mide en la tablet y se ajusta si el inicio de sesión tarda demasiado.
    public static final int ITERACIONES_POR_DEFECTO = 600_000;

    private static final String ALGORITMO = "PBKDF2WithHmacSHA256";
    private static final int LONGITUD_SAL_BYTES = 16;
    private static final int LONGITUD_HASH_BITS = 256;

    private HashContrasena() {
    }

    public static byte[] generarSal() {
        byte[] sal = new byte[LONGITUD_SAL_BYTES];
        new SecureRandom().nextBytes(sal);
        return sal;
    }

    public static byte[] calcular(char[] contrasena, byte[] sal, int iteraciones) {
        PBEKeySpec especificacion = new PBEKeySpec(contrasena, sal, iteraciones, LONGITUD_HASH_BITS);
        try {
            return SecretKeyFactory.getInstance(ALGORITMO)
                    .generateSecret(especificacion)
                    .getEncoded();
        } catch (NoSuchAlgorithmException | InvalidKeySpecException e) {
            throw new IllegalStateException("No se pudo calcular el hash de la contraseña", e);
        } finally {
            especificacion.clearPassword();
        }
    }

    // La comparación se hace en tiempo constante, para no filtrar información por el tiempo de respuesta
    public static boolean verificar(char[] contrasena, byte[] sal, int iteraciones, byte[] hashEsperado) {
        byte[] calculado = calcular(contrasena, sal, iteraciones);
        return MessageDigest.isEqual(calculado, hashEsperado);
    }
}