package com.example.validacionfacial;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class DetectorParpadeoTest {

    private final DetectorParpadeo detector = new DetectorParpadeo();

    @Test
    public void unParpadeoCompletoSeDetectaAlAbrirLosOjos() {
        assertFalse(detector.actualizar(0.9f, 0.9f, 0L));
        assertFalse(detector.actualizar(0.1f, 0.1f, 100L));
        assertFalse(detector.actualizar(0.1f, 0.1f, 200L));
        assertTrue(detector.actualizar(0.9f, 0.9f, 300L));
    }

    @Test
    public void conLosOjosSiempreAbiertosNoHayParpadeo() {
        for (long t = 0; t < 3000; t += 100) {
            assertFalse(detector.actualizar(0.95f, 0.9f, t));
        }
    }

    @Test
    public void conLosOjosSiempreCerradosNoHayParpadeo() {
        for (long t = 0; t < 3000; t += 100) {
            assertFalse(detector.actualizar(0.05f, 0.05f, t));
        }
    }

    @Test
    public void unParpadeoMuyLargoNoCuenta() {
        detector.actualizar(0.9f, 0.9f, 0L);
        detector.actualizar(0.1f, 0.1f, 100L);

        assertFalse(detector.actualizar(0.9f, 0.9f, 2000L));
    }

    @Test
    public void unGuinoNoEsUnParpadeo() {
        detector.actualizar(0.9f, 0.9f, 0L);
        assertFalse(detector.actualizar(0.1f, 0.9f, 100L));
        assertFalse(detector.actualizar(0.9f, 0.9f, 200L));
    }

    @Test
    public void haceFaltaVerLosOjosAbiertosAntesDeCerrarlos() {
        assertFalse(detector.actualizar(0.1f, 0.1f, 0L));
        assertFalse(detector.actualizar(0.1f, 0.1f, 100L));
        assertFalse(detector.actualizar(0.9f, 0.9f, 200L));
    }

    @Test
    public void dosParpadeosSeguidosSeDetectanPorSeparado() {
        detector.actualizar(0.9f, 0.9f, 0L);
        detector.actualizar(0.1f, 0.1f, 100L);
        assertTrue(detector.actualizar(0.9f, 0.9f, 200L));

        detector.actualizar(0.1f, 0.1f, 300L);
        assertTrue(detector.actualizar(0.9f, 0.9f, 400L));
    }

    @Test
    public void losValoresIntermediosNoCambianLaFase() {
        detector.actualizar(0.9f, 0.9f, 0L);
        assertFalse(detector.actualizar(0.45f, 0.45f, 100L));
        assertFalse(detector.actualizar(0.9f, 0.9f, 200L));
    }

    @Test(expected = IllegalArgumentException.class)
    public void losUmbralesIncoherentesSeRechazan() {
        new DetectorParpadeo(0.3f, 0.6f, 1500L);
    }

    // ---- Ajustes de la etapa 12B ----

    @Test
    public void unCierreRapidoSiCuenta() {
        detector.actualizar(0.9f, 0.9f, 0L);
        assertFalse(detector.actualizar(0.4f, 0.4f, 33L));
        assertFalse(detector.actualizar(0.1f, 0.1f, 66L));
        assertFalse(detector.actualizar(0.1f, 0.1f, 100L));
        assertTrue(detector.actualizar(0.9f, 0.9f, 133L));
    }

    @Test
    public void unCierreGradualNoCuenta() {
        detector.actualizar(0.9f, 0.9f, 0L);
        detector.actualizar(0.5f, 0.5f, 200L);
        detector.actualizar(0.4f, 0.4f, 400L);
        // Llega a cerrado 700 ms después del último fotograma con los ojos abiertos
        assertFalse(detector.actualizar(0.15f, 0.15f, 700L));
        assertFalse(detector.actualizar(0.9f, 0.9f, 800L));
    }

    @Test
    public void despuesDeUnCierreGradualUnParpadeoRapidoSiCuenta() {
        detector.actualizar(0.9f, 0.9f, 0L);
        detector.actualizar(0.4f, 0.4f, 300L);
        detector.actualizar(0.1f, 0.1f, 700L);
        detector.actualizar(0.9f, 0.9f, 800L);

        detector.actualizar(0.1f, 0.1f, 850L);
        assertTrue(detector.actualizar(0.9f, 0.9f, 900L));
    }

    @Test
    public void unOjoMedioCerradoNoLlegaAlUmbralDeCerrado() {
        detector.actualizar(0.9f, 0.9f, 0L);
        detector.actualizar(0.25f, 0.25f, 100L);
        detector.actualizar(0.25f, 0.25f, 200L);
        assertFalse(detector.actualizar(0.9f, 0.9f, 300L));
    }

    @Test
    public void conLosOjosCerradosMasDeUnSegundoNoCuenta() {
        detector.actualizar(0.9f, 0.9f, 0L);
        detector.actualizar(0.1f, 0.1f, 50L);
        assertFalse(detector.actualizar(0.9f, 0.9f, 1100L));
    }

    @Test
    public void conLosOjosCerradosJustoUnSegundoSiCuenta() {
        detector.actualizar(0.9f, 0.9f, 0L);
        detector.actualizar(0.1f, 0.1f, 50L);
        assertTrue(detector.actualizar(0.9f, 0.9f, 1050L));
    }
}
