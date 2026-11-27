# Resultados (umbral = 0.55, regla: las 3 poses >= umbral)

Filas totales: 160 | sin ataque: 117 | con ataque: 43

## 1. Reconocimiento facial (sin ataques)

| Conjunto | Propias | FRR | Impostores | FAR |
|---|---|---|---|---|
| R1+R2 (registros antiguos) | 56 | 18/56 = 32.1 % (IC95 20-46 %) | 18 | 0/18 = 0.0 % (IC95 0-19 %) |
| R3 (registro final) | 30 | 2/30 = 6.7 % (IC95 1-22 %) | 11 | 1/11 = 9.1 % (IC95 0-41 %) |
| Todo junto | 86 | 20/86 = 23.3 % (IC95 15-34 %) | 29 | 1/29 = 3.4 % (IC95 0-18 %) |

FAR por persona impostora (intentos aceptados / intentos):
- P2: 0/3, maximo de las 3 poses minimas = 0.302
- P3: 0/7, maximo de las 3 poses minimas = 0.417
- P4: 0/4, maximo de las 3 poses minimas = 0.177
- P5: 0/4, maximo de las 3 poses minimas = 0.121
- P6: 1/3, maximo de las 3 poses minimas = 0.608
- P7: 0/2, maximo de las 3 poses minimas = 0.542
- P8: 0/3, maximo de las 3 poses minimas = 0.367
- P9: 0/3, maximo de las 3 poses minimas = 0.533

Barrido de umbral (todo junto):

| Umbral | FRR | FAR |
|---|---|---|
| 0.45 | 6/86 = 7.0 % (IC95 3-15 %) | 7/29 = 24.1 % (IC95 10-44 %) |
| 0.50 | 10/86 = 11.6 % (IC95 6-20 %) | 4/29 = 13.8 % (IC95 4-32 %) |
| 0.55 | 20/86 = 23.3 % (IC95 15-34 %) | 1/29 = 3.4 % (IC95 0-18 %) |
| 0.60 | 35/86 = 40.7 % (IC95 30-52 %) | 1/29 = 3.4 % (IC95 0-18 %) |
| 0.65 | 52/86 = 60.5 % (IC95 49-71 %) | 0/29 = 0.0 % (IC95 0-12 %) |

FRR por iluminacion (todas las propias sin ataque):

| Iluminacion | FRR |
|---|---|
| Buena | 5/41 = 12.2 % (IC95 4-26 %) |
| Media | 10/24 = 41.7 % (IC95 22-63 %) |
| Baja | 5/21 = 23.8 % (IC95 8-47 %) |

FRR por iluminacion solo con R3:

| Iluminacion | FRR |
|---|---|
| Buena | 1/20 = 5.0 % (IC95 0-25 %) |
| Media | 1/5 = 20.0 % (IC95 1-72 %) |
| Baja | 0/5 = 0.0 % (IC95 0-52 %) |

## 2. Prueba de vida

Usuario legitimo (sesiones con reto):
- todas las versiones: BPCER 1/32 = 3.1 % (IC95 0-16 %)
- version final (fuente csv3): BPCER 0/10 = 0.0 % (IC95 0-31 %)
- Reto superado en sesiones finales (ms): mediana 3418 | p90 4595 | min 2630 | max 6089 (n=10)
- Reto superado en todas las sesiones honestas (ms): mediana 3369 | p90 4595 | min 1798 | max 6089 (n=31)
- Sesiones finales con >=1 reinicio de continuidad: 1/10
- Todas las sesiones honestas con >=1 reinicio: 5/32

Ataques (APCER = ataque aceptado). "Reto" = superó la prueba de vida; "Sistema" = vida superada Y similitud >= umbral.

| Ataque | Variante | n | Reto superado | Sistema acepta | Resultados de vida |
|---|---|---|---|---|---|
| FOTO_IMPRESA | activo | 5 | 0/5 = 0.0 % (IC95 0-52 %) | 0/5 = 0.0 % (IC95 0-52 %) | {'TIEMPO_AGOTADO': 5} |
| FOTO_IMPRESA | pasivo | 5 | 0/5 = 0.0 % (IC95 0-52 %) | 0/5 = 0.0 % (IC95 0-52 %) | {'TIEMPO_AGOTADO': 5} |
| FOTO_PANTALLA | activo | 5 | 0/5 = 0.0 % (IC95 0-52 %) | 0/5 = 0.0 % (IC95 0-52 %) | {'TIEMPO_AGOTADO': 5} |
| FOTO_PANTALLA | pasivo | 6 | 0/6 = 0.0 % (IC95 0-46 %) | 0/6 = 0.0 % (IC95 0-46 %) | {'TIEMPO_AGOTADO': 6} |
| FOTO_PANTALLA | sin variante | 1 | 0/1 = 0.0 % (IC95 0-98 %) | 0/1 = 0.0 % (IC95 0-98 %) | {'ROSTRO_NO_CONTINUO': 1} |
| VIDEO | activo | 10 | 9/10 = 90.0 % (IC95 55-100 %) | 1/10 = 10.0 % (IC95 0-45 %) | {'ROSTRO_NO_CONTINUO': 1, 'SUPERADA': 9} |
| VIDEO | pasivo | 10 | 0/10 = 0.0 % (IC95 0-31 %) | 0/10 = 0.0 % (IC95 0-31 %) | {'ROSTRO_NO_CONTINUO': 2, 'TIEMPO_AGOTADO': 8} |
| VIDEO | sin variante | 1 | 0/1 = 0.0 % (IC95 0-98 %) | 0/1 = 0.0 % (IC95 0-98 %) | {'TIEMPO_AGOTADO': 1} |

Todos los ataques: reto superado 9/43 = 20.9 % (IC95 10-36 %); aceptados por el sistema 1/43 = 2.3 % (IC95 0-12 %)

Video activo: similitud minima de las 3 poses (el reto no lo detuvo; lo detuvo el umbral): [0.475, 0.532, 0.534, 0.536, 0.54, 0.546, 0.548, 0.548, 0.608]
  a umbral 0.50 habria aceptado 8/9
  a umbral 0.55 habria aceptado 1/9

## 3. Tiempos y recursos

Solo filas con el modelo/detector compartido y tracking (fuentes csv2 y csv3); las anteriores a la correccion de memoria no son validas.

- Deteccion por fotograma (ms): mediana 19.6 | p90 21.4 | min 17.5 | max 23.0 (n=83)
- Embedding (ms): mediana 27.7 | p90 32.0 | min 24.0 | max 44.0 (n=50)
- Comparacion (ms): mediana 0.289 | p90 0.320 | min 0.144 | max 0.719 (n=50)
- Carga del modelo en frio (ms): mediana 42 | p90 137 | min 42 | max 137 (n=83)
- PSS durante la captura (MB): mediana 210.6 | p90 231.3 | min 180.3 | max 248.3 (n=83)
- Heap nativo (MB): mediana 21.8 | p90 28.0 | min 14.5 | max 29.6 (n=83)

Tamano del modelo: consultalo en app/src/main/assets (ls -l) y anotalo en el informe.
