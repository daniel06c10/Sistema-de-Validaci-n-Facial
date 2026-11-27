package com.example.validacionfacial;

import java.util.function.LongSupplier;

// Cuenta intentos fallidos consecutivos y aplica un bloqueo temporal al llegar al máximo.
// Es Java puro: el almacenamiento y el reloj se inyectan, para poder probarlo con pruebas unitarias.
public class ControlIntentos {

    public static final int MAX_INTENTOS_POR_DEFECTO = 3;
    public static final long DURACION_BLOQUEO_POR_DEFECTO_MS = 60_000L;

    // Dónde se guardan los contadores (en la app: SharedPreferences; en las pruebas: un mapa en memoria)
    public interface Almacen {
        int leerEntero(String clave, int valorPorDefecto);

        long leerLargo(String clave, long valorPorDefecto);

        void guardarEntero(String clave, int valor);

        void guardarLargo(String clave, long valor);
    }

    private final Almacen almacen;
    private final LongSupplier reloj;
    private final int maxIntentos;
    private final long duracionBloqueoMs;
    private final String claveFallos;
    private final String claveBloqueoHasta;

    // "nombre" separa los contadores: por ejemplo "login" y "facial" son independientes
    public ControlIntentos(Almacen almacen, LongSupplier reloj, String nombre,
                           int maxIntentos, long duracionBloqueoMs) {
        if (maxIntentos < 1 || duracionBloqueoMs < 0) {
            throw new IllegalArgumentException("Configuración de intentos no válida");
        }
        this.almacen = almacen;
        this.reloj = reloj;
        this.maxIntentos = maxIntentos;
        this.duracionBloqueoMs = duracionBloqueoMs;
        this.claveFallos = nombre + "_fallos";
        this.claveBloqueoHasta = nombre + "_bloqueo_hasta";
    }

    public synchronized boolean estaBloqueado() {
        return reloj.getAsLong() < almacen.leerLargo(claveBloqueoHasta, 0L);
    }

    public synchronized long milisegundosRestantes() {
        long restante = almacen.leerLargo(claveBloqueoHasta, 0L) - reloj.getAsLong();
        return Math.max(0L, restante);
    }

    public synchronized int intentosRestantes() {
        if (estaBloqueado()) {
            return 0;
        }
        return Math.max(0, maxIntentos - almacen.leerEntero(claveFallos, 0));
    }

    // Un acierto reinicia el contador y levanta cualquier bloqueo pendiente
    public synchronized void registrarExito() {
        almacen.guardarEntero(claveFallos, 0);
        almacen.guardarLargo(claveBloqueoHasta, 0L);
    }

    // Devuelve true si, tras este fallo, el control queda bloqueado
    public synchronized boolean registrarFallo() {
        if (estaBloqueado()) {
            return true; // los intentos durante el bloqueo no cuentan ni lo alargan
        }
        int fallos = almacen.leerEntero(claveFallos, 0) + 1;
        if (fallos >= maxIntentos) {
            // Primero el bloqueo y después el reinicio del contador
            almacen.guardarLargo(claveBloqueoHasta, reloj.getAsLong() + duracionBloqueoMs);
            almacen.guardarEntero(claveFallos, 0);
            return true;
        }
        almacen.guardarEntero(claveFallos, fallos);
        return false;
    }
}