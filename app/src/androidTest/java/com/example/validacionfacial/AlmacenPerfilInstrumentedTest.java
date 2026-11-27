package com.example.validacionfacial;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

import android.content.Context;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

@RunWith(AndroidJUnit4.class)
public class AlmacenPerfilInstrumentedTest {

    // Alias y archivo propios de la prueba, para no tocar los datos reales de la app
    private static final String ALIAS_PRUEBA = "clave_perfil_prueba";
    private static final String NOMBRE = "Ana María Prueba";

    private File archivo;
    private AlmacenPerfil almacen;

    private static float[][] tresEmbeddings() {
        float[][] embeddings = new float[3][192];
        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 192; j++) {
                embeddings[i][j] = (i + 1) * 0.002f * j - 0.1f;
            }
        }
        return embeddings;
    }

    @Before
    public void preparar() {
        Context contexto = InstrumentationRegistry.getInstrumentation().getTargetContext();
        archivo = new File(contexto.getFilesDir(), "perfil_prueba.bin");
        almacen = new AlmacenPerfil(archivo, new CifradorAesGcm(
                () -> GestorClaveKeystore.obtenerOCrearClave(ALIAS_PRUEBA)));
    }

    @After
    public void limpiar() throws Exception {
        almacen.eliminar();
        GestorClaveKeystore.eliminarClave(ALIAS_PRUEBA);
    }

    @Test
    public void guardarYCargarConLaClaveDelKeystore() throws Exception {
        float[][] embeddings = tresEmbeddings();
        almacen.guardar(new PerfilUsuario(NOMBRE, 1, 1_700_000_000_000L, embeddings));

        PerfilUsuario leido = almacen.cargar();

        assertEquals(NOMBRE, leido.nombreCompleto());
        assertEquals(3, leido.cantidadEmbeddings());
        for (int i = 0; i < 3; i++) {
            assertArrayEquals(embeddings[i], leido.embeddings()[i], 0f);
        }
    }

    @Test
    public void elArchivoGuardadoNoContieneElNombreEnTextoClaro() throws Exception {
        almacen.guardar(new PerfilUsuario(NOMBRE, 1, 5L, tresEmbeddings()));

        String contenido = new String(Files.readAllBytes(archivo.toPath()), StandardCharsets.ISO_8859_1);

        assertFalse(contenido.contains("Prueba"));
    }

    @Test
    public void laClaveSePersisteEntreInstanciasDelCifrador() throws Exception {
        almacen.guardar(new PerfilUsuario(NOMBRE, 1, 5L, tresEmbeddings()));

        // Un almacén nuevo, con un cifrador nuevo, debe obtener la misma clave del Keystore
        AlmacenPerfil otroAlmacen = new AlmacenPerfil(archivo, new CifradorAesGcm(
                () -> GestorClaveKeystore.obtenerOCrearClave(ALIAS_PRUEBA)));

        assertEquals(NOMBRE, otroAlmacen.cargar().nombreCompleto());
    }

    @Test(expected = IOException.class)
    public void trasEliminarLaClaveYaNoSePuedeLeerElPerfil() throws Exception {
        almacen.guardar(new PerfilUsuario(NOMBRE, 1, 5L, tresEmbeddings()));

        GestorClaveKeystore.eliminarClave(ALIAS_PRUEBA);

        // Al pedir la clave de nuevo se crea una nueva, que no puede descifrar lo anterior
        almacen.cargar();
    }
}