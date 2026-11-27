package com.example.validacionfacial;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Before;
import org.junit.Test;

import java.util.HashMap;
import java.util.Map;

public class ControlIntentosTest {

    // Almacén en memoria para las pruebas (en la app se usan SharedPreferences)
    private static class AlmacenEnMemoria implements ControlIntentos.Almacen {
        private final Map<String, Object> datos = new HashMap<>();

        @Override
        public int leerEntero(String clave, int valorPorDefecto) {
            Object valor = datos.get(clave);
            return valor == null ? valorPorDefecto : (Integer) valor;
        }

        @Override
        public long leerLargo(String clave, long valorPorDefecto) {
            Object valor = datos.get(clave);
            return valor == null ? valorPorDefecto : (Long) valor;
        }

        @Override
        public void guardarEntero(String clave, int valor) {
            datos.put(clave, valor);
        }

        @Override
        public void guardarLargo(String clave, long valor) {
            datos.put(clave, valor);
        }
    }

    private AlmacenEnMemoria almacen;
    private long ahora; // reloj simulado, en milisegundos
    private ControlIntentos control;

    @Before
    public void preparar() {
        almacen = new AlmacenEnMemoria();
        ahora = 1_000_000L;
        control = crearControl("login");
    }

    private ControlIntentos crearControl(String nombre) {
        return new ControlIntentos(almacen, () -> ahora, nombre, 3, 60_000L);
    }

    @Test
    public void alInicioNoEstaBloqueadoYTieneTresIntentos() {
        assertFalse(control.estaBloqueado());
        assertEquals(3, control.intentosRestantes());
    }

    @Test
    public void dosFallosNoBloquean() {
        assertFalse(control.registrarFallo());
        assertFalse(control.registrarFallo());

        assertFalse(control.estaBloqueado());
        assertEquals(1, control.intentosRestantes());
    }

    @Test
    public void tresFallosConsecutivosBloquean() {
        control.registrarFallo();
        control.registrarFallo();

        assertTrue(control.registrarFallo());
        assertTrue(control.estaBloqueado());
        assertEquals(60_000L, control.milisegundosRestantes());
        assertEquals(0, control.intentosRestantes());
    }

    @Test
    public void unExitoReiniciaElContador() {
        control.registrarFallo();
        control.registrarFallo();
        control.registrarExito();

        // Dos fallos más no bastan para bloquear: los fallos deben ser consecutivos
        control.registrarFallo();
        control.registrarFallo();
        assertFalse(control.estaBloqueado());
        assertEquals(1, control.intentosRestantes());
    }

    @Test
    public void elBloqueoTerminaTrasLaDuracionYRestauraLosIntentos() {
        control.registrarFallo();
        control.registrarFallo();
        control.registrarFallo();

        ahora += 59_999L;
        assertTrue(control.estaBloqueado());

        ahora += 1L;
        assertFalse(control.estaBloqueado());
        assertEquals(3, control.intentosRestantes());
    }

    @Test
    public void losIntentosDuranteElBloqueoNoLoAlargan() {
        control.registrarFallo();
        control.registrarFallo();
        control.registrarFallo();

        ahora += 30_000L;
        assertTrue(control.registrarFallo());

        assertEquals(30_000L, control.milisegundosRestantes());
    }

    @Test
    public void elEstadoPersisteEnUnaNuevaInstancia() {
        control.registrarFallo();
        control.registrarFallo();

        // Simula cerrar y reabrir la app: nueva instancia con el mismo almacenamiento
        ControlIntentos reabierto = crearControl("login");
        assertEquals(1, reabierto.intentosRestantes());
        assertTrue(reabierto.registrarFallo());

        ControlIntentos reabiertoOtraVez = crearControl("login");
        assertTrue(reabiertoOtraVez.estaBloqueado());
    }

    @Test
    public void loscontadoresConDistintoNombreSonIndependientes() {
        ControlIntentos facial = crearControl("facial");

        control.registrarFallo();
        control.registrarFallo();
        control.registrarFallo();

        assertTrue(control.estaBloqueado());
        assertFalse(facial.estaBloqueado());
        assertEquals(3, facial.intentosRestantes());
    }
}