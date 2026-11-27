package com.example.validacionfacial;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

import org.junit.Before;
import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.util.Arrays;

import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;

public class CifradorAesGcmTest {

    private SecretKey clave;
    private CifradorAesGcm cifrador;

    private static SecretKey nuevaClave() throws Exception {
        KeyGenerator generador = KeyGenerator.getInstance("AES");
        generador.init(256);
        return generador.generateKey();
    }

    @Before
    public void preparar() throws Exception {
        clave = nuevaClave();
        cifrador = new CifradorAesGcm(() -> clave);
    }

    @Test
    public void descifrarDevuelveLosDatosOriginales() throws Exception {
        byte[] original = "datos muy privados".getBytes(StandardCharsets.UTF_8);

        byte[] recuperado = cifrador.descifrar(cifrador.cifrar(original));

        assertArrayEquals(original, recuperado);
    }

    @Test
    public void cifrarDosVecesLosMismosDatosDaResultadosDistintos() throws Exception {
        byte[] original = "datos muy privados".getBytes(StandardCharsets.UTF_8);

        byte[] primero = cifrador.cifrar(original);
        byte[] segundo = cifrador.cifrar(original);

        assertFalse(Arrays.equals(primero, segundo));
    }

    @Test
    public void elResultadoNoContieneElTextoOriginal() throws Exception {
        String texto = "datos muy privados";

        byte[] cifrado = cifrador.cifrar(texto.getBytes(StandardCharsets.UTF_8));

        assertFalse(new String(cifrado, StandardCharsets.ISO_8859_1).contains(texto));
    }

    @Test
    public void elResultadoIncluyeIvYEtiquetaDeAutenticacion() throws Exception {
        byte[] original = new byte[100];

        byte[] cifrado = cifrador.cifrar(original);

        // 12 bytes de IV + 100 de datos + 16 de etiqueta
        assertEquals(12 + 100 + 16, cifrado.length);
    }

    @Test(expected = GeneralSecurityException.class)
    public void unDatoAlteradoSeDetectaAlDescifrar() throws Exception {
        byte[] cifrado = cifrador.cifrar("datos muy privados".getBytes(StandardCharsets.UTF_8));
        cifrado[cifrado.length - 1] ^= 0x01; // se cambia un solo bit

        cifrador.descifrar(cifrado);
    }

    @Test(expected = GeneralSecurityException.class)
    public void unaClaveDistintaNoPuedeDescifrar() throws Exception {
        byte[] cifrado = cifrador.cifrar("datos muy privados".getBytes(StandardCharsets.UTF_8));
        SecretKey otraClave = nuevaClave();

        new CifradorAesGcm(() -> otraClave).descifrar(cifrado);
    }

    @Test(expected = GeneralSecurityException.class)
    public void losDatosDemasiadoCortosSeRechazan() throws Exception {
        cifrador.descifrar(new byte[5]);
    }
}