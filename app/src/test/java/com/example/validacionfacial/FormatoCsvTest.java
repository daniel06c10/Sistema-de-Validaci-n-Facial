package com.example.validacionfacial;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class FormatoCsvTest {

    private static FilaPrueba filaDeEjemplo() {
        FilaPrueba fila = new FilaPrueba();
        fila.fechaHora = "2026-11-20 20:30:00";
        fila.tipoPersona = "PROPIA";
        fila.idPersona = "";
        fila.iluminacion = "Buena";
        fila.simFrontal = 0.7204f;
        fila.simIzquierda = 0.885f;
        fila.simDerecha = 0.73f;
        fila.umbral = 0.5f;
        fila.aprobada = true;
        fila.msCargaModelo = 120.04f;
        fila.msDeteccionProm = 35.26f;
        fila.msEmbeddingProm = 28.5f;
        fila.msCapturaTotal = 9120f;
        fila.msComparacion = 0.0123f;
        fila.memCapturaPssKb = 250000;
        fila.memCapturaHeapKb = 12000;
        fila.memPanelPssKb = 180000;
        fila.nota = "";
        // columnas de la prueba de vida, fijadas aquí para no depender de los valores por defecto
        fila.tipoAtaque = "NINGUNO";
        fila.desafio = "PARPADEO";
        fila.resultadoVida = "SUPERADA";
        fila.msDesafio = 1234f;
        fila.reiniciosSesion = 0;
        return fila;
    }

    @Test
    public void laLineaTieneExactamenteLasColumnasDelEncabezado() {
        FormatoCsv formato = new FormatoCsv(';', '.');

        int columnasEncabezado = formato.encabezado().split(";", -1).length;
        int columnasLinea = formato.linea(filaDeEjemplo()).split(";", -1).length;

        assertEquals(columnasEncabezado, columnasLinea);
    }

    @Test
    public void laLineaSigueElOrdenYElFormatoEsperados() {
        FormatoCsv formato = new FormatoCsv(';', '.');

        assertEquals("2026-11-20 20:30:00;PROPIA;;Buena;0.720;0.885;0.730;0.50;ACEPTADA;"
                        + "120.0;35.3;28.5;9120.0;0.012;250000;12000;180000;"
                        + ";NINGUNO;PARPADEO;SUPERADA;1234;0",
                formato.linea(filaDeEjemplo()));
    }

    @Test
    public void conDecimalEnComaLosNumerosUsanComa() {
        FormatoCsv formato = new FormatoCsv(';', ',');

        String linea = formato.linea(filaDeEjemplo());

        assertTrue(linea.contains("0,720;0,885;0,730;0,50"));
        assertFalse(linea.contains("0.720"));
    }

    @Test
    public void unaDecisionRechazadaSeEscribeComoRechazada() {
        FilaPrueba fila = filaDeEjemplo();
        fila.aprobada = false;

        assertTrue(new FormatoCsv(';', '.').linea(fila).contains(";RECHAZADA;"));
    }

    @Test
    public void unCampoConElSeparadorSeEncierraEntreComillas() {
        FilaPrueba fila = filaDeEjemplo();
        fila.nota = "luz baja; fondo oscuro";

        assertTrue(new FormatoCsv(';', '.').linea(fila)
                .contains(";\"luz baja; fondo oscuro\";NINGUNO;"));
    }

    @Test
    public void lasComillasDentroDeUnCampoSeDuplican() {
        FilaPrueba fila = filaDeEjemplo();
        fila.nota = "dijo \"hola\"";

        assertTrue(new FormatoCsv(';', '.').linea(fila)
                .contains(";\"dijo \"\"hola\"\"\";NINGUNO;"));
    }

    @Test
    public void losSaltosDeLineaEnUnaNotaSeSustituyenPorEspacios() {
        FilaPrueba fila = filaDeEjemplo();
        fila.nota = "primera\nsegunda";

        String linea = new FormatoCsv(';', '.').linea(fila);

        assertFalse(linea.contains("\n"));
        assertTrue(linea.contains(";primera segunda;NINGUNO;"));
    }

    @Test(expected = IllegalArgumentException.class)
    public void elSeparadorYElDecimalNoPuedenSerIguales() {
        new FormatoCsv(',', ',');
    }

    @Test
    public void losCamposNulosSeEscribenVacios() {
        FilaPrueba fila = filaDeEjemplo();
        fila.nota = null;
        fila.fechaHora = null;

        String linea = new FormatoCsv(';', '.').linea(fila);

        assertFalse(linea.contains("null"));
        assertTrue(linea.startsWith(";PROPIA"));
    }
}