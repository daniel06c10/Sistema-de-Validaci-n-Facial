package com.example.validacionfacial;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class FormatoCsvVidaTest {

    private final FormatoCsv formato = new FormatoCsv(';', ',');

    private FilaPrueba fila() {
        FilaPrueba f = new FilaPrueba();
        f.fechaHora = "2026-11-26 12:00:00";
        f.tipoPersona = "PROPIA";
        f.idPersona = "P1";
        f.iluminacion = "Buena";
        f.simFrontal = 0.8f;
        f.simIzquierda = 0.7f;
        f.simDerecha = 0.9f;
        f.umbral = 0.5f;
        f.aprobada = true;
        f.nota = "ok";
        f.tipoAtaque = "NINGUNO";
        f.desafio = "PARPADEO";
        f.resultadoVida = "SUPERADA";
        f.msDesafio = 1234f;
        f.reiniciosSesion = 1;
        return f;
    }

    @Test
    public void laLineaTieneTantasColumnasComoElEncabezado() {
        int columnas = formato.encabezado().split(";", -1).length;
        assertEquals(23, columnas);
        assertEquals(columnas, formato.linea(fila()).split(";", -1).length);
    }

    @Test
    public void lasColumnasDeVidaVanAlFinal() {
        String linea = formato.linea(fila());
        assertTrue(linea.endsWith(";ok;NINGUNO;PARPADEO;SUPERADA;1234;1"));
        assertTrue(formato.encabezado().endsWith(";nota;tipo_ataque;desafio;resultado_vida;ms_desafio;reinicios_sesion"));
    }

    @Test
    public void unValorNoMedidoQuedaVacio() {
        FilaPrueba f = fila();
        f.simFrontal = Float.NaN;
        f.simIzquierda = Float.NaN;
        f.simDerecha = Float.NaN;
        f.msComparacion = Float.NaN;
        String[] campos = formato.linea(f).split(";", -1);
        assertEquals("", campos[4]);
        assertEquals("", campos[5]);
        assertEquals("", campos[6]);
        assertEquals("", campos[13]);
    }

    @Test
    public void unEncabezadoAnteriorSeReconoceYSusFilasSeCompletan() {
        String actual = formato.encabezado();
        String viejo = actual.substring(0, actual.indexOf(";tipo_ataque"));
        assertTrue(formato.esEncabezadoAnterior(viejo));
        assertFalse(formato.esEncabezadoAnterior(actual));
        assertFalse(formato.esEncabezadoAnterior("otra;cosa"));

        String completa = formato.completarLinea("a;b;c", viejo);
        assertEquals(23 - 18, completa.split(";", -1).length - 3);
        assertTrue(completa.startsWith("a;b;c"));
    }
}