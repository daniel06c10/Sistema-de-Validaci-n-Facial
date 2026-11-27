package com.example.validacionfacial;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

public class RegistroPruebasTest {

    @Rule
    public TemporaryFolder carpeta = new TemporaryFolder();

    private final FormatoCsv formato = new FormatoCsv(';', ',');

    private FilaPrueba fila() {
        FilaPrueba f = new FilaPrueba();
        f.fechaHora = "2026-11-26 12:00:00";
        f.tipoPersona = "PROPIA";
        f.idPersona = "P1";
        f.iluminacion = "Buena";
        f.tipoAtaque = "NINGUNO";
        f.desafio = "PARPADEO";
        f.resultadoVida = "SUPERADA";
        return f;
    }

    @Test
    public void unArchivoNuevoSeCreaConElEncabezadoActual() throws IOException {
        File archivo = new File(carpeta.getRoot(), "pruebas.csv");
        RegistroPruebas registro = new RegistroPruebas(archivo, formato);

        assertEquals(1, registro.agregar(fila()));
        assertEquals(2, registro.agregar(fila()));

        List<String> lineas = Files.readAllLines(archivo.toPath(), StandardCharsets.UTF_8);
        assertEquals(formato.encabezado(), lineas.get(0));
        assertEquals(3, lineas.size());
    }

    @Test
    public void unArchivoAnteriorALa12BSeMigraSinPerderFilas() throws IOException {
        File archivo = new File(carpeta.getRoot(), "pruebas.csv");
        String actual = formato.encabezado();
        String viejo = actual.substring(0, actual.indexOf(";tipo_ataque"));
        int columnasViejas = viejo.split(";", -1).length;
        String filaVieja = "2026-11-22 10:00:00;PROPIA;P1;Buena;0,812;0,700;0,650;0,50;ACEPTADA;"
                + "12,0;20,0;30,0;4000,0;0,010;100;200;150;nota vieja";
        Files.write(archivo.toPath(), List.of(viejo, filaVieja, filaVieja), StandardCharsets.UTF_8);

        RegistroPruebas registro = new RegistroPruebas(archivo, formato);
        assertEquals(3, registro.agregar(fila()));

        List<String> lineas = Files.readAllLines(archivo.toPath(), StandardCharsets.UTF_8);
        assertEquals(actual, lineas.get(0));
        assertEquals(4, lineas.size());
        assertTrue(lineas.get(1).startsWith(filaVieja));
        for (int i = 1; i < lineas.size(); i++) {
            assertEquals(23, lineas.get(i).split(";", -1).length);
        }
        assertEquals(18, columnasViejas);
    }

    @Test
    public void unArchivoYaActualNoSeToca() throws IOException {
        File archivo = new File(carpeta.getRoot(), "pruebas.csv");
        RegistroPruebas registro = new RegistroPruebas(archivo, formato);
        registro.agregar(fila());
        byte[] antes = Files.readAllBytes(archivo.toPath());

        registro.agregar(fila());
        List<String> lineas = Files.readAllLines(archivo.toPath(), StandardCharsets.UTF_8);
        assertEquals(3, lineas.size());
        assertEquals(formato.encabezado(), lineas.get(0));
        assertTrue(Files.readAllBytes(archivo.toPath()).length > antes.length);
    }

    @Test
    public void laExportacionLlevaLaMarcaBomYElArchivoMigrado() throws IOException {
        File archivo = new File(carpeta.getRoot(), "pruebas.csv");
        String actual = formato.encabezado();
        String viejo = actual.substring(0, actual.indexOf(";tipo_ataque"));
        Files.write(archivo.toPath(), List.of(viejo, "a;b"), StandardCharsets.UTF_8);

        RegistroPruebas registro = new RegistroPruebas(archivo, formato);
        ByteArrayOutputStream salida = new ByteArrayOutputStream();
        registro.exportar(salida);

        byte[] bytes = salida.toByteArray();
        assertEquals((byte) 0xEF, bytes[0]);
        assertEquals((byte) 0xBB, bytes[1]);
        assertEquals((byte) 0xBF, bytes[2]);
        String texto = new String(bytes, 3, bytes.length - 3, StandardCharsets.UTF_8);
        assertTrue(texto.startsWith(actual));
    }

    @Test
    public void contarYBorrarFuncionan() throws IOException {
        File archivo = new File(carpeta.getRoot(), "pruebas.csv");
        RegistroPruebas registro = new RegistroPruebas(archivo, formato);
        assertEquals(0, registro.contar());
        registro.agregar(fila());
        assertEquals(1, registro.contar());
        registro.borrar();
        assertEquals(0, registro.contar());
    }
}