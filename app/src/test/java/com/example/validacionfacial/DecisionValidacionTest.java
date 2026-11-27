package com.example.validacionfacial;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class DecisionValidacionTest {

    @Test
    public void unaSimilitudPorEncimaDelUmbralAprueba() {
        assertTrue(DecisionValidacion.evaluar(0.80f).aprobada);
    }

    @Test
    public void unaSimilitudPorDebajoDelUmbralRechaza() {
        assertFalse(DecisionValidacion.evaluar(0.30f).aprobada);
    }

    @Test
    public void unaSimilitudIgualAlUmbralAprueba() {
        assertTrue(DecisionValidacion.evaluar(DecisionValidacion.UMBRAL_SIMILITUD).aprobada);
    }

    @Test
    public void losValoresObservadosEnLasPruebasRealesSeClasificanBien() {
        // Misma persona (mínimo observado): debe aprobar
        assertTrue(DecisionValidacion.evaluar(0.751f).aprobada);
        // Persona distinta (máximo observado y un valor negativo): deben rechazar
        assertFalse(DecisionValidacion.evaluar(0.124f).aprobada);
        assertFalse(DecisionValidacion.evaluar(-0.058f).aprobada);
    }

    @Test
    public void elResultadoConservaLaSimilitudYTieneUnMotivo() {
        DecisionValidacion.Resultado resultado = DecisionValidacion.evaluar(0.62f);

        assertEquals(0.62f, resultado.similitud, 0.0001f);
        assertFalse(resultado.motivo.isEmpty());
    }
}