package com.example.validacionfacial;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class DecisionValidacionLivenessTest {

    private static final float[] BUENAS = {0.8f, 0.7f, 0.9f};

    @Test
    public void conVidaSuperadaYTresPosesBuenasSeAprueba() {
        DecisionValidacion.ResultadoPoses r = DecisionValidacion.evaluarConVida(BUENAS, true);
        assertTrue(r.aprobada);
        assertTrue(r.vidaSuperada);
    }

    @Test
    public void sinVidaSuperadaSeRechazaAunqueLasSimilitudesSeanAltas() {
        DecisionValidacion.ResultadoPoses r = DecisionValidacion.evaluarConVida(BUENAS, false);
        assertFalse(r.aprobada);
        assertFalse(r.vidaSuperada);
        assertEquals(DecisionValidacion.MENSAJE_VIDA_NO_VALIDADA, r.motivo);
    }

    @Test
    public void elRechazoPorVidaConservaLasSimilitudesCalculadas() {
        DecisionValidacion.ResultadoPoses r = DecisionValidacion.evaluarConVida(BUENAS, false);
        assertEquals(0.8f, r.similitud(Pose.FRONTAL), 1e-6f);
        assertTrue(r.poseAprobada(Pose.DERECHA));
    }

    @Test
    public void conVidaSuperadaPeroUnaPoseBajaSeRechazaPorSimilitud() {
        DecisionValidacion.ResultadoPoses r =
                DecisionValidacion.evaluarConVida(new float[]{0.8f, 0.3f, 0.9f}, true);
        assertFalse(r.aprobada);
        assertTrue(r.vidaSuperada);
        assertTrue(r.motivo.contains("Izquierda"));
    }

    @Test
    public void elRechazoSinImagenesNoTieneSimilitudesNiPosesAprobadas() {
        DecisionValidacion.ResultadoPoses r = DecisionValidacion.rechazadaPorVida();
        assertFalse(r.aprobada);
        assertFalse(r.vidaSuperada);
        for (Pose pose : Pose.values()) {
            assertTrue(Float.isNaN(r.similitud(pose)));
            assertFalse(r.poseAprobada(pose));
        }
    }

    @Test
    public void evaluarPosesSinVidaNoLaCuentaComoFallida() {
        assertTrue(DecisionValidacion.evaluarPoses(BUENAS).vidaSuperada);
    }
}