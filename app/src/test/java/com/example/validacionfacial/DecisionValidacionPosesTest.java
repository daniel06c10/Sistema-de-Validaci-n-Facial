package com.example.validacionfacial;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class DecisionValidacionPosesTest {

    @Test
    public void siLasTresPosesAlcanzanElUmbralSeAprueba() {
        DecisionValidacion.ResultadoPoses resultado =
                DecisionValidacion.evaluarPoses(new float[]{0.82f, 0.58f, 0.71f});

        assertTrue(resultado.aprobada);
    }

    @Test
    public void unaSolaPoseBajoElUmbralRechaza() {
        DecisionValidacion.ResultadoPoses resultado =
                DecisionValidacion.evaluarPoses(new float[]{0.45f, 0.80f, 0.75f});

        assertFalse(resultado.aprobada);
        assertFalse(resultado.poseAprobada(Pose.FRONTAL));
        assertTrue(resultado.poseAprobada(Pose.IZQUIERDA));
        assertTrue(resultado.poseAprobada(Pose.DERECHA));
    }

    @Test
    public void siTodasLasPosesFallanSeRechaza() {
        assertFalse(DecisionValidacion.evaluarPoses(new float[]{0.05f, 0.12f, 0.30f}).aprobada);
    }

    @Test
    public void unaSimilitudIgualAlUmbralCuentaComoAprobada() {
        float umbral = DecisionValidacion.UMBRAL_SIMILITUD;

        assertTrue(DecisionValidacion.evaluarPoses(new float[]{umbral, umbral, umbral}).aprobada);
    }

    @Test
    public void elMotivoNombraLasPosesQueFallan() {
        DecisionValidacion.ResultadoPoses resultado =
                DecisionValidacion.evaluarPoses(new float[]{0.45f, 0.80f, 0.30f});

        assertTrue(resultado.motivo.contains("Frontal"));
        assertTrue(resultado.motivo.contains("Derecha"));
        assertFalse(resultado.motivo.contains("Izquierda"));
    }

    @Test
    public void unaSimilitudNoValidaNuncaAprueba() {
        assertFalse(DecisionValidacion.evaluarPoses(new float[]{Float.NaN, 0.80f, 0.80f}).aprobada);
    }

    @Test(expected = IllegalArgumentException.class)
    public void unaCantidadIncorrectaDeSimilitudesEsUnError() {
        DecisionValidacion.evaluarPoses(new float[]{0.8f, 0.8f});
    }

    @Test
    public void elResultadoConservaLaSimilitudDeCadaPose() {
        DecisionValidacion.ResultadoPoses resultado =
                DecisionValidacion.evaluarPoses(new float[]{0.70f, 0.58f, 0.60f});

        assertEquals(0.70f, resultado.similitud(Pose.FRONTAL), 0.0001f);
        assertEquals(0.58f, resultado.similitud(Pose.IZQUIERDA), 0.0001f);
        assertEquals(0.60f, resultado.similitud(Pose.DERECHA), 0.0001f);
    }
}

