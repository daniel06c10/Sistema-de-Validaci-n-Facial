package com.example.validacionfacial;

import android.content.Context;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

// Guarda las filas del modo de pruebas en un archivo privado de la app.
// Solo contiene números y etiquetas: ninguna plantilla ni imagen.
public class RegistroPruebas {

    private static final String ARCHIVO = "pruebas.csv";

    private final File archivo;
    private final FormatoCsv formato;

    public RegistroPruebas(Context contexto, FormatoCsv formato) {
        this(new File(contexto.getApplicationContext().getFilesDir(), ARCHIVO), formato);
    }

    // Constructor con archivo propio: permite probar la clase sin Android
    public RegistroPruebas(File archivo, FormatoCsv formato) {
        this.archivo = archivo;
        this.formato = formato;
    }

    // Añade una fila y devuelve cuántas filas hay ya registradas
    public synchronized int agregar(FilaPrueba fila) throws IOException {
        migrarSiHaceFalta();
        boolean nuevo = !archivo.exists() || archivo.length() == 0;
        try (Writer escritor = new OutputStreamWriter(
                new FileOutputStream(archivo, true), StandardCharsets.UTF_8)) {
            if (nuevo) {
                escritor.write(formato.encabezado() + "\n");
            }
            escritor.write(formato.linea(fila) + "\n");
        }
        return contar();
    }

    public synchronized int contar() throws IOException {
        if (!archivo.exists()) {
            return 0;
        }
        int lineas = 0;
        try (BufferedReader lector = new BufferedReader(new InputStreamReader(
                new FileInputStream(archivo), StandardCharsets.UTF_8))) {
            while (lector.readLine() != null) {
                lineas++;
            }
        }
        return Math.max(0, lineas - 1); // sin contar el encabezado
    }

    // Escribe el archivo completo en el destino elegido, con la marca que hace que Excel lea bien las tildes
    public synchronized void exportar(OutputStream salida) throws IOException {
        migrarSiHaceFalta();
        salida.write(new byte[]{(byte) 0xEF, (byte) 0xBB, (byte) 0xBF});
        if (archivo.exists()) {
            Files.copy(archivo.toPath(), salida);
        }
        salida.flush();
    }

    public synchronized void borrar() throws IOException {
        Files.deleteIfExists(archivo.toPath());
    }

    // Si el archivo se creó con menos columnas (antes de la etapa 12B), se reescribe con el encabezado
    // actual y las filas antiguas se completan con celdas vacías: no se pierde ningún dato
    private void migrarSiHaceFalta() throws IOException {
        if (!archivo.exists() || archivo.length() == 0) {
            return;
        }
        List<String> lineas = Files.readAllLines(archivo.toPath(), StandardCharsets.UTF_8);
        if (lineas.isEmpty() || !formato.esEncabezadoAnterior(lineas.get(0))) {
            return;
        }
        String encabezadoViejo = lineas.get(0);
        List<String> nuevas = new ArrayList<>();
        nuevas.add(formato.encabezado());
        for (int i = 1; i < lineas.size(); i++) {
            if (!lineas.get(i).isEmpty()) {
                nuevas.add(formato.completarLinea(lineas.get(i), encabezadoViejo));
            }
        }
        File temporal = new File(archivo.getPath() + ".tmp");
        Files.write(temporal.toPath(), nuevas, StandardCharsets.UTF_8);
        Files.move(temporal.toPath(), archivo.toPath(), StandardCopyOption.REPLACE_EXISTING);
    }
}