package com.example.validacionfacial;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.GeneralSecurityException;
import java.util.Arrays;

// Guarda y lee el perfil del usuario en un archivo cifrado.
// Es Java puro (el archivo y el cifrador se inyectan), para poder probarlo en el computador.
public class AlmacenPerfil {

    private static final int FORMATO = 1;
    private static final int MAX_EMBEDDINGS = 10;
    private static final int MAX_DIMENSION = 4096;

    private final File archivo;
    private final Cifrador cifrador;

    public AlmacenPerfil(File archivo, Cifrador cifrador) {
        this.archivo = archivo;
        this.cifrador = cifrador;
    }

    public synchronized boolean existe() {
        return archivo.exists();
    }

    public synchronized void guardar(PerfilUsuario perfil) throws IOException {
        byte[] claro = serializar(perfil);
        byte[] cifrado;
        try {
            cifrado = cifrador.cifrar(claro);
        } catch (GeneralSecurityException e) {
            throw new IOException("No se pudo cifrar el perfil", e);
        } finally {
            Arrays.fill(claro, (byte) 0);
        }

        // Se escribe a un temporal y luego se reemplaza el original, para no dejarlo a medias
        Path destino = archivo.toPath();
        Path temporal = destino.resolveSibling(archivo.getName() + ".tmp");
        Files.write(temporal, cifrado);
        try {
            Files.move(temporal, destino, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(temporal, destino, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    // Devuelve null si todavía no hay perfil guardado
    public synchronized PerfilUsuario cargar() throws IOException {
        if (!archivo.exists()) {
            return null;
        }
        byte[] cifrado = Files.readAllBytes(archivo.toPath());
        byte[] claro;
        try {
            claro = cifrador.descifrar(cifrado);
        } catch (GeneralSecurityException e) {
            throw new IOException("No se pudo descifrar el perfil (clave incorrecta o datos alterados)", e);
        }
        try {
            return deserializar(claro);
        } finally {
            Arrays.fill(claro, (byte) 0);
        }
    }

    public synchronized void eliminar() throws IOException {
        Files.deleteIfExists(archivo.toPath());
        Files.deleteIfExists(archivo.toPath().resolveSibling(archivo.getName() + ".tmp"));
    }

    private static byte[] serializar(PerfilUsuario perfil) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (DataOutputStream salida = new DataOutputStream(bytes)) {
            salida.writeInt(FORMATO);
            salida.writeUTF(perfil.nombreCompleto());
            salida.writeInt(perfil.versionConsentimiento());
            salida.writeLong(perfil.fechaConsentimientoMs());

            float[][] embeddings = perfil.embeddings();
            salida.writeInt(embeddings.length);
            for (float[] vector : embeddings) {
                salida.writeInt(vector.length);
                for (float valor : vector) {
                    salida.writeFloat(valor);
                }
            }
        }
        return bytes.toByteArray();
    }

    private static PerfilUsuario deserializar(byte[] datos) throws IOException {
        try (DataInputStream entrada = new DataInputStream(new ByteArrayInputStream(datos))) {
            int formato = entrada.readInt();
            if (formato != FORMATO) {
                throw new IOException("Formato de perfil no reconocido: " + formato);
            }
            String nombre = entrada.readUTF();
            int versionConsentimiento = entrada.readInt();
            long fechaConsentimiento = entrada.readLong();

            int cantidad = entrada.readInt();
            if (cantidad < 0 || cantidad > MAX_EMBEDDINGS) {
                throw new IOException("Cantidad de embeddings no válida: " + cantidad);
            }
            float[][] embeddings = new float[cantidad][];
            for (int i = 0; i < cantidad; i++) {
                int dimension = entrada.readInt();
                if (dimension < 1 || dimension > MAX_DIMENSION) {
                    throw new IOException("Dimensión de embedding no válida: " + dimension);
                }
                float[] vector = new float[dimension];
                for (int j = 0; j < dimension; j++) {
                    vector[j] = entrada.readFloat();
                }
                embeddings[i] = vector;
            }
            return new PerfilUsuario(nombre, versionConsentimiento, fechaConsentimiento, embeddings);
        } catch (IllegalArgumentException e) {
            throw new IOException("Perfil con datos no válidos", e);
        }
    }
}