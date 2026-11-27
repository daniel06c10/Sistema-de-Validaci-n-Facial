package com.example.validacionfacial;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Random;
import java.util.Set;

public class GeneradorDesafioTest {

    @Test
    public void conUnRandomQueRecorreLosValoresAparecenLosTresDesafios() {
        Random recorrido = new Random() {
            private int i = 0;

            @Override
            public int nextInt(int limite) {
                return i++ % limite;
            }
        };
        GeneradorDesafio generador = new GeneradorDesafio(recorrido);

        Set<TipoDesafio> vistos = EnumSet.noneOf(TipoDesafio.class);
        for (int i = 0; i < 3; i++) {
            vistos.add(generador.siguiente());
        }

        assertEquals(3, vistos.size());
    }

    @Test
    public void laDistribucionEsAproximadamenteUniforme() {
        GeneradorDesafio generador = new GeneradorDesafio(new Random(42));
        Map<TipoDesafio, Integer> conteo = new EnumMap<>(TipoDesafio.class);
        for (TipoDesafio tipo : TipoDesafio.values()) {
            conteo.put(tipo, 0);
        }

        for (int i = 0; i < 3000; i++) {
            TipoDesafio tipo = generador.siguiente();
            conteo.put(tipo, conteo.get(tipo) + 1);
        }

        for (TipoDesafio tipo : TipoDesafio.values()) {
            int veces = conteo.get(tipo);
            assertTrue(tipo + " salió " + veces + " veces", veces > 800 && veces < 1200);
        }
    }

    @Test
    public void elGeneradorPorDefectoSiempreDevuelveUnDesafioValido() {
        GeneradorDesafio generador = new GeneradorDesafio();

        for (int i = 0; i < 100; i++) {
            assertNotNull(generador.siguiente());
        }
    }
}