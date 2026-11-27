package com.example.validacionfacial;

import java.security.SecureRandom;
import java.util.Random;

// Elige al azar el desafío de cada validación.
// Por defecto usa SecureRandom (impredecible); en las pruebas se le puede pasar otro Random.
public class GeneradorDesafio {

    private final Random azar;

    public GeneradorDesafio() {
        this(new SecureRandom());
    }

    public GeneradorDesafio(Random azar) {
        this.azar = azar;
    }

    public TipoDesafio siguiente() {
        TipoDesafio[] tipos = TipoDesafio.values();
        return tipos[azar.nextInt(tipos.length)];
    }
}
