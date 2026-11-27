package com.example.validacionfacial;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Before;
import org.junit.Test;

public class EstabilizadorPoseTest {

    private EstabilizadorPose estabilizador;

    @Before
    public void preparar() {
        estabilizador = new EstabilizadorPose(1000L);
    }

    @Test
    public void alInicioElProgresoEsCero() {
        assertEquals(0f, estabilizador.progreso(0L), 0.0001f);
    }

    @Test
    public void unaPoseValidaSostenidaCompletaLaEstabilidad() {
        assertFalse(estabilizador.actualizar(true, 0L));
        assertFalse(estabilizador.actualizar(true, 999L));
        assertTrue(estabilizador.actualizar(true, 1000L));
    }

    @Test
    public void unFotogramaNoValidoReiniciaLaCuenta() {
        estabilizador.actualizar(true, 0L);
        estabilizador.actualizar(true, 500L);
        estabilizador.actualizar(false, 600L);
        estabilizador.actualizar(true, 700L); // la cuenta vuelve a empezar aquí

        assertFalse(estabilizador.actualizar(true, 1500L));
        assertTrue(estabilizador.actualizar(true, 1700L));
    }

    @Test
    public void elProgresoCreceConElTiempo() {
        estabilizador.actualizar(true, 0L);

        assertEquals(0.5f, estabilizador.progreso(500L), 0.0001f);
    }

    @Test
    public void elProgresoNoSuperaUno() {
        estabilizador.actualizar(true, 0L);

        assertEquals(1f, estabilizador.progreso(5000L), 0.0001f);
    }

    @Test
    public void sinPoseValidaElProgresoEsCero() {
        estabilizador.actualizar(true, 0L);
        estabilizador.actualizar(false, 300L);

        assertEquals(0f, estabilizador.progreso(400L), 0.0001f);
    }

    @Test
    public void reiniciarVuelveAEmpezar() {
        estabilizador.actualizar(true, 0L);
        estabilizador.reiniciar();

        assertEquals(0f, estabilizador.progreso(900L), 0.0001f);
        assertFalse(estabilizador.actualizar(true, 1000L));
    }
}