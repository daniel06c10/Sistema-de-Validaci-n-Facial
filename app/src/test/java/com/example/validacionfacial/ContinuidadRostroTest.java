package com.example.validacionfacial;

import static org.junit.Assert.assertEquals;

import com.example.validacionfacial.ContinuidadRostro.Veredicto;
import org.junit.Test;

public class ContinuidadRostroTest {

    // Envía fotogramas cada 100 ms con ese id desde t hasta t+duracion y devuelve el primer veredicto
    // distinto de CONTINUA (o CONTINUA si no hubo ninguno)
    private static Veredicto ver(ContinuidadRostro c, int id, long t, long duracion) {
        Veredicto resultado = Veredicto.CONTINUA;
        for (long x = 0; x <= duracion; x += 100) {
            Veredicto v = c.observar(id, t + x);
            if (resultado == Veredicto.CONTINUA) {
                resultado = v;
            }
        }
        return resultado;
    }

    // Fija la referencia con el id dado (lo ve durante 500 ms)
    private static long fijar(ContinuidadRostro c, int id, long t) {
        ver(c, id, t, 500);
        return t + 500;
    }

    @Test
    public void sinIdentificadorContinua() {
        ContinuidadRostro c = new ContinuidadRostro(2);
        assertEquals(Veredicto.CONTINUA, c.observar(null, 0));
        assertEquals(0, c.reinicios());
    }

    @Test
    public void mismoRostroSiempreContinua() {
        ContinuidadRostro c = new ContinuidadRostro(2);
        for (long t = 0; t < 5000; t += 100) {
            assertEquals(Veredicto.CONTINUA, c.observar(7, t));
        }
        assertEquals(0, c.reinicios());
    }

    @Test
    public void cambioBreveNoCuenta() {
        ContinuidadRostro c = new ContinuidadRostro(2);
        long t = fijar(c, 1, 0);
        assertEquals(Veredicto.CONTINUA, c.observar(2, t + 100));
        assertEquals(Veredicto.CONTINUA, c.observar(2, t + 200)); // 100 ms de cambio: no basta
        assertEquals(Veredicto.CONTINUA, c.observar(1, t + 300)); // vuelve el original
        assertEquals(0, c.reinicios());
    }

    @Test
    public void cambioIntermitenteNoCuenta() {
        ContinuidadRostro c = new ContinuidadRostro(2);
        long t = fijar(c, 1, 0);
        // alterna 2,1,2,1... cada 100 ms: el candidato se borra cada vez que vuelve el 1
        for (int i = 1; i <= 20; i++) {
            c.observar(i % 2 == 1 ? 2 : 1, t + i * 100L);
        }
        assertEquals(0, c.reinicios());
    }

    @Test
    public void cambioPersistenteReinicia() {
        ContinuidadRostro c = new ContinuidadRostro(2);
        long t = fijar(c, 1, 0);
        assertEquals(Veredicto.CONTINUA, ver(c, 2, t + 100, 200));
        assertEquals(Veredicto.REINICIO, ver(c, 2, t + 300, 300));
        assertEquals(1, c.reinicios());
    }

    @Test
    public void huecoLargoReiniciaElTemporizadorDelCandidato() {
        ContinuidadRostro c = new ContinuidadRostro(2);
        long t = fijar(c, 1, 0);
        c.observar(2, t + 100);
        // hueco de 1 s sin ver el 2 (se ve null): el candidato empieza de nuevo
        assertEquals(Veredicto.CONTINUA, c.observar(2, t + 1100));
        assertEquals(Veredicto.CONTINUA, c.observar(2, t + 1300));
        assertEquals(0, c.reinicios());
    }

    @Test
    public void cambiosAntesDeFijarReferenciaSonLibres() {
        ContinuidadRostro c = new ContinuidadRostro(0);
        assertEquals(Veredicto.CONTINUA, c.observar(1, 0));
        assertEquals(Veredicto.CONTINUA, c.observar(2, 100)); // la referencia aún no estaba fijada
        assertEquals(Veredicto.CONTINUA, c.observar(3, 200));
        assertEquals(0, c.reinicios());
    }

    @Test
    public void despuesDeReinicioSeFijaLaNuevaReferencia() {
        ContinuidadRostro c = new ContinuidadRostro(2);
        long t = fijar(c, 1, 0);
        assertEquals(Veredicto.REINICIO, ver(c, 2, t + 100, 500));
        // el 2 se convierte en la nueva referencia tras persistir
        long t2 = t + 700;
        ver(c, 2, t2, 500);
        assertEquals(Veredicto.CONTINUA, c.observar(2, t2 + 600));
        assertEquals(1, c.reinicios());
    }

    @Test
    public void superarElMaximoDeReiniciosDevuelveExcedido() {
        ContinuidadRostro c = new ContinuidadRostro(1);
        long t = fijar(c, 1, 0);
        assertEquals(Veredicto.REINICIO, ver(c, 2, t + 100, 500));
        long t2 = fijar(c, 2, t + 700);
        assertEquals(Veredicto.EXCEDIDO, ver(c, 3, t2 + 100, 500));
        assertEquals(1, c.reinicios());
    }

    @Test
    public void conMaximoCeroElPrimerCambioReal() {
        ContinuidadRostro c = new ContinuidadRostro(0);
        long t = fijar(c, 1, 0);
        assertEquals(Veredicto.EXCEDIDO, ver(c, 2, t + 100, 500));
    }

    @Test(expected = IllegalArgumentException.class)
    public void maximoNegativoEsInvalido() {
        new ContinuidadRostro(-1);
    }
}