package com.example.validacionfacial;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;

public class AlmacenPerfilTest {

    private static final String NOMBRE = "María José Peña Núñez";

    @Rule
    public TemporaryFolder carpeta = new TemporaryFolder();

    private SecretKey clave;
    private File archivo;
    private AlmacenPerfil almacen;

    private static SecretKey nuevaClave() throws Exception {
        KeyGenerator generador = KeyGenerator.getInstance("AES");
        generador.init(256);
        return generador.generateKey();
    }

    private static float[][] tresEmbeddings() {
        float[][] embeddings = new float[3][192];
        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 192; j++) {
                embeddings[i][j] = (i + 1) * 0.001f * j - 0.05f;
            }
        }
        return embeddings;
    }

    private static boolean contiene(byte[] pajar, byte[] aguja) {
        for (int i = 0; i <= pajar.length - aguja.length; i++) {
            boolean coincide = true;
            for (int j = 0; j < aguja.length; j++) {
                if (pajar[i + j] != aguja[j]) {
                    coincide = false;
                    break;
                }
            }
            if (coincide) {
                return true;
            }
        }
        return false;
    }

    @Before
    public void preparar() throws Exception {
        clave = nuevaClave();
        archivo = new File(carpeta.getRoot(), "perfil.bin");
        almacen = new AlmacenPerfil(archivo, new CifradorAesGcm(() -> clave));
    }

    @Test
    public void sinArchivoCargarDevuelveNull() throws Exception {
        assertFalse(almacen.existe());
        assertNull(almacen.cargar());
    }

    @Test
    public void guardarYCargarConservaTodosLosDatos() throws Exception {
        float[][] embeddings = tresEmbeddings();
        almacen.guardar(new PerfilUsuario(NOMBRE, 1, 1_700_000_000_000L, embeddings));

        PerfilUsuario leido = almacen.cargar();

        assertEquals(NOMBRE, leido.nombreCompleto());
        assertEquals(1, leido.versionConsentimiento());
        assertEquals(1_700_000_000_000L, leido.fechaConsentimientoMs());
        assertEquals(3, leido.cantidadEmbeddings());
        for (int i = 0; i < 3; i++) {
            assertArrayEquals(embeddings[i], leido.embeddings()[i], 0f);
        }
    }

    @Test
    public void unPerfilSinEmbeddingsSeGuardaYSeCarga() throws Exception {
        almacen.guardar(new PerfilUsuario(NOMBRE, 1, 5L, null));

        PerfilUsuario leido = almacen.cargar();

        assertEquals(NOMBRE, leido.nombreCompleto());
        assertEquals(0, leido.cantidadEmbeddings());
    }

    @Test
    public void elArchivoNoContieneElNombreEnTextoClaro() throws Exception {
        almacen.guardar(new PerfilUsuario(NOMBRE, 1, 5L, tresEmbeddings()));

        byte[] contenido = Files.readAllBytes(archivo.toPath());

        assertFalse(contiene(contenido, NOMBRE.getBytes(StandardCharsets.UTF_8)));
        assertFalse(contiene(contenido, "José".getBytes(StandardCharsets.UTF_8)));
    }

    @Test
    public void guardarDeNuevoReemplazaElPerfilAnterior() throws Exception {
        almacen.guardar(new PerfilUsuario(NOMBRE, 1, 5L, null));
        almacen.guardar(new PerfilUsuario("Otro Nombre", 2, 9L, tresEmbeddings()));

        PerfilUsuario leido = almacen.cargar();

        assertEquals("Otro Nombre", leido.nombreCompleto());
        assertEquals(2, leido.versionConsentimiento());
        assertEquals(3, leido.cantidadEmbeddings());
    }

    @Test
    public void eliminarBorraElArchivo() throws Exception {
        almacen.guardar(new PerfilUsuario(NOMBRE, 1, 5L, null));
        assertTrue(almacen.existe());

        almacen.eliminar();

        assertFalse(almacen.existe());
        assertNull(almacen.cargar());
    }

    @Test(expected = IOException.class)
    public void unArchivoAlteradoSeDetectaAlCargar() throws Exception {
        almacen.guardar(new PerfilUsuario(NOMBRE, 1, 5L, tresEmbeddings()));
        byte[] contenido = Files.readAllBytes(archivo.toPath());
        contenido[contenido.length / 2] ^= 0x01;
        Files.write(archivo.toPath(), contenido);

        almacen.cargar();
    }

    @Test(expected = IOException.class)
    public void unaClaveDistintaNoPuedeLeerElPerfil() throws Exception {
        almacen.guardar(new PerfilUsuario(NOMBRE, 1, 5L, tresEmbeddings()));
        SecretKey otraClave = nuevaClave();

        new AlmacenPerfil(archivo, new CifradorAesGcm(() -> otraClave)).cargar();
    }

    @Test
    public void elPerfilNoSeAlteraSiSeModificanLosArreglosOriginales() {
        float[][] embeddings = tresEmbeddings();
        PerfilUsuario perfil = new PerfilUsuario(NOMBRE, 1, 5L, embeddings);

        embeddings[0][0] = 999f;
        perfil.embeddings()[1][1] = 999f;

        assertEquals(tresEmbeddings()[0][0], perfil.embeddings()[0][0], 0f);
        assertEquals(tresEmbeddings()[1][1], perfil.embeddings()[1][1], 0f);
    }
}