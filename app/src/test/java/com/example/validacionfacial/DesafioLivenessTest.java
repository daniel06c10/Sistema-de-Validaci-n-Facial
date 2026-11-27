package com.example.validacionfacial;

import static org.junit.Assert.assertEquals;

import org.junit.Before;
import org.junit.Test;

public class DesafioLivenessTest {

    private DesafioLiveness desafio;

    @Before
    public void preparar() {
        desafio = new DesafioLiveness();
    }

    private static ObservacionRostro rostro(int id, float giroIzquierda, float ojoIzq, float ojoDer) {
        return new ObservacionRostro(1, id, giroIzquierda, ojoIzq, ojoDer);
    }

    private static ObservacionRostro frontal(int id) {
        return rostro(id, 0f, 0.9f, 0.9f);
    }

    private static ObservacionRostro girado(int id, float giro) {
        return rostro(id, giro, 0.9f, 0.9f);
    }

    private static ObservacionRostro conOjos(int id, float probabilidad) {
        return rostro(id, 0f, probabilidad, probabilidad);
    }

    @Test
    public void elGiroALaIzquierdaSeSuperaConDosFotogramasSeguidos() {
        desafio.iniciar(TipoDesafio.GIRO_IZQUIERDA, 0L);

        assertEquals(DesafioLiveness.Estado.EN_CURSO, desafio.actualizar(frontal(1), 0L));
        assertEquals(DesafioLiveness.Estado.EN_CURSO, desafio.actualizar(girado(1, 30f), 100L));
        assertEquals(DesafioLiveness.Estado.SUPERADO, desafio.actualizar(girado(1, 30f), 200L));
    }

    @Test
    public void elGiroALaDerechaExigeGiroNegativo() {
        desafio.iniciar(TipoDesafio.GIRO_DERECHA, 0L);
        desafio.actualizar(frontal(1), 0L);
        desafio.actualizar(girado(1, -30f), 100L);

        assertEquals(DesafioLiveness.Estado.SUPERADO, desafio.actualizar(girado(1, -30f), 200L));
    }

    @Test
    public void girarHaciaElLadoEquivocadoNoSupera() {
        desafio.iniciar(TipoDesafio.GIRO_IZQUIERDA, 0L);
        desafio.actualizar(frontal(1), 0L);
        desafio.actualizar(girado(1, -30f), 100L);

        assertEquals(DesafioLiveness.Estado.EN_CURSO, desafio.actualizar(girado(1, -30f), 200L));
    }

    @Test
    public void unGiroInsuficienteNoSupera() {
        desafio.iniciar(TipoDesafio.GIRO_IZQUIERDA, 0L);
        desafio.actualizar(frontal(1), 0L);
        desafio.actualizar(girado(1, 20f), 100L);
        desafio.actualizar(girado(1, 20f), 200L);

        assertEquals(DesafioLiveness.Estado.EN_CURSO, desafio.actualizar(girado(1, 20f), 300L));
    }

    @Test
    public void unGiroQueYaEstabaHechoAlEmpezarNoCuentaSinLineaBase() {
        desafio.iniciar(TipoDesafio.GIRO_IZQUIERDA, 0L);

        assertEquals(DesafioLiveness.Estado.EN_CURSO, desafio.actualizar(girado(1, 30f), 0L));
        assertEquals(DesafioLiveness.Estado.EN_CURSO, desafio.actualizar(girado(1, 30f), 100L));
        assertEquals(DesafioLiveness.Estado.EN_CURSO, desafio.actualizar(girado(1, 30f), 200L));

        // Al volver de frente y girar de nuevo sí cuenta
        desafio.actualizar(frontal(1), 300L);
        desafio.actualizar(girado(1, 30f), 400L);
        assertEquals(DesafioLiveness.Estado.SUPERADO, desafio.actualizar(girado(1, 30f), 500L));
    }

    @Test
    public void unSoloFotogramaDeGiroNoBasta() {
        desafio.iniciar(TipoDesafio.GIRO_IZQUIERDA, 0L);
        desafio.actualizar(frontal(1), 0L);
        desafio.actualizar(girado(1, 30f), 100L);
        desafio.actualizar(frontal(1), 200L);

        assertEquals(DesafioLiveness.Estado.EN_CURSO, desafio.actualizar(girado(1, 30f), 300L));
    }

    @Test
    public void elParpadeoSeSupera() {
        desafio.iniciar(TipoDesafio.PARPADEO, 0L);

        assertEquals(DesafioLiveness.Estado.EN_CURSO, desafio.actualizar(conOjos(1, 0.9f), 0L));
        assertEquals(DesafioLiveness.Estado.EN_CURSO, desafio.actualizar(conOjos(1, 0.1f), 100L));
        assertEquals(DesafioLiveness.Estado.SUPERADO, desafio.actualizar(conOjos(1, 0.9f), 200L));
    }

    @Test
    public void elParpadeoConLaCabezaMuyGiradaNoCuenta() {
        desafio.iniciar(TipoDesafio.PARPADEO, 0L);
        desafio.actualizar(conOjos(1, 0.9f), 0L);
        desafio.actualizar(rostro(1, 40f, 0.1f, 0.1f), 100L);

        assertEquals(DesafioLiveness.Estado.EN_CURSO,
                desafio.actualizar(rostro(1, 40f, 0.9f, 0.9f), 200L));
    }

    @Test
    public void elPlazoSeAgotaALosVeinteSegundos() {
        desafio.iniciar(TipoDesafio.GIRO_IZQUIERDA, 0L);

        assertEquals(DesafioLiveness.Estado.EN_CURSO, desafio.actualizar(frontal(1), 19_999L));
        assertEquals(DesafioLiveness.Estado.TIEMPO_AGOTADO, desafio.actualizar(frontal(1), 20_000L));
    }

    @Test
    public void unDesafioSuperadoNoCambiaAunqueSePaseElPlazo() {
        desafio.iniciar(TipoDesafio.GIRO_IZQUIERDA, 0L);
        desafio.actualizar(frontal(1), 0L);
        desafio.actualizar(girado(1, 30f), 100L);
        desafio.actualizar(girado(1, 30f), 200L);

        assertEquals(DesafioLiveness.Estado.SUPERADO, desafio.actualizar(frontal(1), 60_000L));
    }

    @Test
    public void unCambioDeRostroReiniciaElDesafio() {
        desafio.iniciar(TipoDesafio.GIRO_IZQUIERDA, 0L);
        desafio.actualizar(frontal(1), 0L);
        desafio.actualizar(girado(1, 30f), 100L);

        // Aparece otro rostro: la acción empieza de nuevo y hace falta una nueva línea base
        assertEquals(DesafioLiveness.Estado.EN_CURSO, desafio.actualizar(girado(2, 30f), 200L));
        assertEquals(DesafioLiveness.Estado.EN_CURSO, desafio.actualizar(girado(2, 30f), 300L));
        assertEquals(DesafioLiveness.Estado.EN_CURSO, desafio.actualizar(girado(2, 30f), 400L));
        assertEquals(1, desafio.reinicios());

        desafio.actualizar(frontal(2), 500L);
        desafio.actualizar(girado(2, 30f), 600L);
        assertEquals(DesafioLiveness.Estado.SUPERADO, desafio.actualizar(girado(2, 30f), 700L));
    }

    @Test
    public void sinRostroMasDeLaToleranciaReiniciaLaAccionUnaSolaVez() {
        desafio.iniciar(TipoDesafio.GIRO_IZQUIERDA, 0L);
        desafio.actualizar(frontal(1), 0L);

        desafio.actualizar(ObservacionRostro.sinRostro(), 1000L);
        assertEquals(0, desafio.reinicios());

        desafio.actualizar(ObservacionRostro.sinRostro(), 2000L);
        assertEquals(1, desafio.reinicios());

        desafio.actualizar(ObservacionRostro.sinRostro(), 3000L);
        assertEquals(1, desafio.reinicios());

        // Al volver hace falta la línea base otra vez
        desafio.actualizar(girado(1, 30f), 3100L);
        assertEquals(DesafioLiveness.Estado.EN_CURSO, desafio.actualizar(girado(1, 30f), 3200L));
    }

    @Test
    public void variosRostrosNoCuentanComoRostroValido() {
        desafio.iniciar(TipoDesafio.GIRO_IZQUIERDA, 0L);
        desafio.actualizar(frontal(1), 0L);

        ObservacionRostro dosRostros = new ObservacionRostro(2, 1, 30f, 0.9f, 0.9f);
        desafio.actualizar(dosRostros, 100L);

        assertEquals(DesafioLiveness.Estado.EN_CURSO, desafio.actualizar(dosRostros, 200L));
    }

    @Test
    public void sinIdentificadorDeSeguimientoElDesafioFunciona() {
        desafio.iniciar(TipoDesafio.GIRO_IZQUIERDA, 0L);
        desafio.actualizar(new ObservacionRostro(1, null, 0f, 0.9f, 0.9f), 0L);
        desafio.actualizar(new ObservacionRostro(1, null, 30f, 0.9f, 0.9f), 100L);

        assertEquals(DesafioLiveness.Estado.SUPERADO,
                desafio.actualizar(new ObservacionRostro(1, null, 30f, 0.9f, 0.9f), 200L));
    }

    @Test
    public void elMensajePideMirarDeFrenteHastaTenerLaLineaBase() {
        desafio.iniciar(TipoDesafio.GIRO_IZQUIERDA, 0L);
        assertEquals("Mira de frente a la cámara", desafio.mensaje());

        desafio.actualizar(frontal(1), 0L);
        assertEquals(TipoDesafio.GIRO_IZQUIERDA.instruccion(), desafio.mensaje());
    }

    @Test
    public void losSegundosRestantesBajanConElTiempo() {
        desafio.iniciar(TipoDesafio.GIRO_IZQUIERDA, 0L);

        assertEquals(20, desafio.segundosRestantes(0L));
        assertEquals(15, desafio.segundosRestantes(5000L));
        assertEquals(1, desafio.segundosRestantes(19_001L));
        assertEquals(0, desafio.segundosRestantes(25_000L));
    }
}