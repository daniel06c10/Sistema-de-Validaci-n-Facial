package com.example.validacionfacial;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class ValidadorPoseTest {

    private final ValidadorPose validador = new ValidadorPose();

    // Un rostro, sin inclinación ni rotación y de buen tamaño; solo varía el giro
    private ValidadorPose.Evaluacion conGiro(Pose pose, float giroIzquierda) {
        return validador.evaluar(pose, 1, giroIzquierda, 0f, 0f, 0.5f);
    }

    @Test
    public void laPoseFrontalCorrectaEsValida() {
        ValidadorPose.Evaluacion evaluacion = validador.evaluar(Pose.FRONTAL, 1, 3f, 2f, 1f, 0.5f);

        assertTrue(evaluacion.valida);
        assertEquals(ValidadorPose.Motivo.CORRECTA, evaluacion.motivo);
    }

    @Test
    public void sinRostroNoEsValida() {
        assertEquals(ValidadorPose.Motivo.SIN_ROSTRO,
                validador.evaluar(Pose.FRONTAL, 0, 0f, 0f, 0f, 0.5f).motivo);
    }

    @Test
    public void conVariosRostrosNoEsValida() {
        assertEquals(ValidadorPose.Motivo.VARIOS_ROSTROS,
                validador.evaluar(Pose.FRONTAL, 2, 0f, 0f, 0f, 0.5f).motivo);
    }

    @Test
    public void unRostroDemasiadoPequenoSeRechaza() {
        assertEquals(ValidadorPose.Motivo.ROSTRO_PEQUENO,
                validador.evaluar(Pose.FRONTAL, 1, 0f, 0f, 0f, 0.10f).motivo);
    }

    @Test
    public void unRostroDemasiadoGrandeSeRechaza() {
        assertEquals(ValidadorPose.Motivo.ROSTRO_GRANDE,
                validador.evaluar(Pose.FRONTAL, 1, 0f, 0f, 0f, 0.95f).motivo);
    }

    @Test
    public void laFrontalConMuchoGiroSeRechazaHaciaCualquierLado() {
        assertEquals(ValidadorPose.Motivo.MIRAR_DE_FRENTE, conGiro(Pose.FRONTAL, 25f).motivo);
        assertEquals(ValidadorPose.Motivo.MIRAR_DE_FRENTE, conGiro(Pose.FRONTAL, -25f).motivo);
    }

    @Test
    public void laFrontalAceptaElGiroEnElLimiteYNoMas() {
        assertTrue(conGiro(Pose.FRONTAL, 10f).valida);
        assertTrue(conGiro(Pose.FRONTAL, -10f).valida);
        assertFalse(conGiro(Pose.FRONTAL, 10.1f).valida);
    }

    @Test
    public void laPoseIzquierdaAceptaTodoElRangoLateral() {
        assertTrue(conGiro(Pose.IZQUIERDA, 30f).valida);
        assertTrue(conGiro(Pose.IZQUIERDA, 38f).valida);
        assertTrue(conGiro(Pose.IZQUIERDA, 45f).valida);
        assertEquals(ValidadorPose.Motivo.GIRAR_MAS, conGiro(Pose.IZQUIERDA, 29f).motivo);
    }

    @Test
    public void laPoseIzquierdaConPocoGiroPideGirarMas() {
        assertEquals(ValidadorPose.Motivo.GIRAR_MAS, conGiro(Pose.IZQUIERDA, 15f).motivo);
        assertEquals(ValidadorPose.Motivo.GIRAR_MAS, conGiro(Pose.IZQUIERDA, 0f).motivo);
    }

    @Test
    public void laPoseIzquierdaConDemasiadoGiroPideGirarMenos() {
        assertEquals(ValidadorPose.Motivo.GIRAR_MENOS, conGiro(Pose.IZQUIERDA, 50f).motivo);
    }

    @Test
    public void laPoseIzquierdaConGiroHaciaLaDerechaPideElSentidoContrario() {
        assertEquals(ValidadorPose.Motivo.SENTIDO_CONTRARIO, conGiro(Pose.IZQUIERDA, -30f).motivo);
    }

    @Test
    public void laPoseDerechaEsLaSimetricaDeLaIzquierda() {
        assertTrue(conGiro(Pose.DERECHA, -30f).valida);
        assertEquals(ValidadorPose.Motivo.SENTIDO_CONTRARIO, conGiro(Pose.DERECHA, 30f).motivo);
        assertEquals(ValidadorPose.Motivo.GIRAR_MAS, conGiro(Pose.DERECHA, -15f).motivo);
        assertEquals(ValidadorPose.Motivo.GIRAR_MENOS, conGiro(Pose.DERECHA, -50f).motivo);
    }

    @Test
    public void lasInclinacionesExcesivasSeRechazan() {
        assertEquals(ValidadorPose.Motivo.INCLINACION_EXCESIVA,
                validador.evaluar(Pose.FRONTAL, 1, 0f, 30f, 0f, 0.5f).motivo);
        assertEquals(ValidadorPose.Motivo.INCLINACION_EXCESIVA,
                validador.evaluar(Pose.FRONTAL, 1, 0f, -30f, 0f, 0.5f).motivo);
        assertEquals(ValidadorPose.Motivo.ROTACION_EXCESIVA,
                validador.evaluar(Pose.FRONTAL, 1, 0f, 0f, 30f, 0.5f).motivo);
        assertEquals(ValidadorPose.Motivo.ROTACION_EXCESIVA,
                validador.evaluar(Pose.FRONTAL, 1, 0f, 0f, -30f, 0.5f).motivo);
    }

    @Test
    public void elTamanoEnLosLimitesEsValidoYFueraDeEllosNo() {
        assertTrue(validador.evaluar(Pose.FRONTAL, 1, 0f, 0f, 0f, 0.25f).valida);
        assertTrue(validador.evaluar(Pose.FRONTAL, 1, 0f, 0f, 0f, 0.65f).valida);
        assertEquals(ValidadorPose.Motivo.ROSTRO_PEQUENO,
                validador.evaluar(Pose.FRONTAL, 1, 0f, 0f, 0f, 0.24f).motivo);
        assertEquals(ValidadorPose.Motivo.ROSTRO_GRANDE,
                validador.evaluar(Pose.FRONTAL, 1, 0f, 0f, 0f, 0.66f).motivo);
    }
}