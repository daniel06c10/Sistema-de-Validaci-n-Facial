#!/usr/bin/env python3
"""Resultados de ValidacionFacial a partir del CSV unificado.
Uso: python3 analisis_resultados.py pruebas_unificado_v2.csv [umbral=0.55]
Solo usa la libreria estandar de Python."""
import csv, io, sys, statistics
from math import comb
from collections import defaultdict

ruta = sys.argv[1] if len(sys.argv) > 1 else 'pruebas_unificado_v2.csv'
T = float(sys.argv[2]) if len(sys.argv) > 2 else 0.55

def num(x):
    try: return float(x.replace(',', '.'))
    except Exception: return None

def cp(k, n, a=0.05):
    """Intervalo de Clopper-Pearson al 95 %."""
    if n == 0: return (0.0, 1.0)
    cdf = lambda k, p: sum(comb(n, i) * p**i * (1-p)**(n-i) for i in range(k+1))
    lo, hi = 0.0, 1.0
    if k > 0:
        a_, b_ = 0.0, 1.0
        for _ in range(60):
            m = (a_+b_)/2
            if 1 - cdf(k-1, m) > a/2: b_ = m
            else: a_ = m
        lo = (a_+b_)/2
    if k < n:
        a_, b_ = 0.0, 1.0
        for _ in range(60):
            m = (a_+b_)/2
            if cdf(k, m) > a/2: a_ = m
            else: b_ = m
        hi = (a_+b_)/2
    return lo, hi

def tasa(k, n):
    if n == 0: return 'n/d'
    lo, hi = cp(k, n)
    return f'{k}/{n} = {100*k/n:.1f} % (IC95 {100*lo:.0f}-{100*hi:.0f} %)'

def pct(v, q):
    v = sorted(v)
    return v[min(len(v)-1, int(round(q*(len(v)-1))))] if v else None

def resumen(v, dec=1):
    if not v: return 'n/d'
    return f'mediana {statistics.median(v):.{dec}f} | p90 {pct(v,.9):.{dec}f} | min {min(v):.{dec}f} | max {max(v):.{dec}f} (n={len(v)})'

R = list(csv.DictReader(io.StringIO(open(ruta, encoding='utf-8-sig').read()), delimiter=';'))
for d in R:
    s = [num(d[k]) for k in ('sim_frontal', 'sim_izquierda', 'sim_derecha')]
    d['m3'] = min(s) if None not in s else None
    d['ataque'] = d['tipo_ataque'] not in ('', 'NINGUNO')
    d['nota_l'] = d['nota'].strip().lower()
    for k in ('ms_desafio', 'ms_deteccion_prom', 'ms_embedding_prom', 'ms_comparacion', 'ms_carga_modelo',
              'mem_captura_pss_kb', 'mem_captura_heap_kb', 'mem_panel_pss_kb', 'ms_captura_total'):
        d[k] = num(d[k])

print(f'# Resultados (umbral = {T:.2f}, regla: las 3 poses >= umbral)\n')
print(f'Filas totales: {len(R)} | sin ataque: {sum(not d["ataque"] for d in R)} | con ataque: {sum(d["ataque"] for d in R)}\n')

# ---------- 1. Reconocimiento ----------
base = [d for d in R if not d['ataque'] and d['m3'] is not None]
prop = [d for d in base if d['tipo_persona'] == 'PROPIA']
otr = [d for d in base if d['tipo_persona'] == 'OTRA']
print('## 1. Reconocimiento facial (sin ataques)\n')
print('| Conjunto | Propias | FRR | Impostores | FAR |\n|---|---|---|---|---|')
def fila(nombre, P, O):
    fr = sum(d['m3'] < T for d in P); fa = sum(d['m3'] >= T for d in O)
    print(f'| {nombre} | {len(P)} | {tasa(fr, len(P))} | {len(O)} | {tasa(fa, len(O)) if O else "n/d (sin impostores)"} |')
fila('R1+R2 (registros antiguos)', [d for d in prop if d['registro'] != 'R3'], [d for d in otr if d['registro'] != 'R3'])
fila('R3 (registro final)', [d for d in prop if d['registro'] == 'R3'], [d for d in otr if d['registro'] == 'R3'])
fila('Todo junto', prop, otr)
print('\nFAR por persona impostora (intentos aceptados / intentos):')
pers = defaultdict(list)
for d in otr: pers[d['id_persona']].append(d)
for p in sorted(pers):
    print(f'- {p}: {sum(d["m3"] >= T for d in pers[p])}/{len(pers[p])}, maximo de las 3 poses minimas = {max(d["m3"] for d in pers[p]):.3f}')

print('\nBarrido de umbral (todo junto):\n\n| Umbral | FRR | FAR |\n|---|---|---|')
for t in (0.45, 0.50, 0.55, 0.60, 0.65):
    fr = sum(d['m3'] < t for d in prop); fa = sum(d['m3'] >= t for d in otr)
    print(f'| {t:.2f} | {tasa(fr, len(prop))} | {tasa(fa, len(otr))} |')

print('\nFRR por iluminacion (todas las propias sin ataque):\n\n| Iluminacion | FRR |\n|---|---|')
for il in ('Buena', 'Media', 'Baja'):
    s = [d for d in prop if d['iluminacion'] == il]
    print(f'| {il} | {tasa(sum(d["m3"] < T for d in s), len(s))} |')
s = [d for d in prop if d['registro'] == 'R3']
print('\nFRR por iluminacion solo con R3:\n\n| Iluminacion | FRR |\n|---|---|')
for il in ('Buena', 'Media', 'Baja'):
    q = [d for d in s if d['iluminacion'] == il]
    print(f'| {il} | {tasa(sum(d["m3"] < T for d in q), len(q))} |')

# ---------- 2. Liveness ----------
print('\n## 2. Prueba de vida\n')
liv = [d for d in R if d['resultado_vida']]
def bpcer(nombre, S):
    k = sum(d['resultado_vida'] != 'SUPERADA' for d in S)
    print(f'- {nombre}: BPCER {tasa(k, len(S))}')
hon = [d for d in liv if not d['ataque'] and d['tipo_persona'] == 'PROPIA']
print('Usuario legitimo (sesiones con reto):')
bpcer('todas las versiones', hon)
bpcer('version final (fuente csv3)', [d for d in hon if d['fuente'] == 'csv3'])
fin = [d for d in hon if d['fuente'] == 'csv3']
print('- Reto superado en sesiones finales (ms):', resumen([d['ms_desafio'] for d in fin if d['resultado_vida'] == 'SUPERADA'], 0))
print('- Reto superado en todas las sesiones honestas (ms):', resumen([d['ms_desafio'] for d in hon if d['resultado_vida'] == 'SUPERADA'], 0))
print('- Sesiones finales con >=1 reinicio de continuidad:', f"{sum((num(d['reinicios_sesion']) or 0) > 0 for d in fin)}/{len(fin)}")
print('- Todas las sesiones honestas con >=1 reinicio:', f"{sum((num(d['reinicios_sesion']) or 0) > 0 for d in hon)}/{len(hon)}")
print('\nAtaques (APCER = ataque aceptado). "Reto" = superó la prueba de vida; "Sistema" = vida superada Y similitud >= umbral.\n')
print('| Ataque | Variante | n | Reto superado | Sistema acepta | Resultados de vida |\n|---|---|---|---|---|---|')
grp = defaultdict(list)
for d in R:
    if d['ataque'] and d['resultado_vida']:
        v = 'pasivo' if 'pasiv' in d['nota_l'] else ('activo' if 'activ' in d['nota_l'] else 'sin variante')
        grp[(d['tipo_ataque'], v)].append(d)
for (ta, v), S in sorted(grp.items()):
    reto = sum(d['resultado_vida'] == 'SUPERADA' for d in S)
    sis = sum(d['resultado_vida'] == 'SUPERADA' and d['m3'] is not None and d['m3'] >= T for d in S)
    cuenta = defaultdict(int)
    for d in S: cuenta[d['resultado_vida']] += 1
    print(f'| {ta} | {v} | {len(S)} | {tasa(reto, len(S))} | {tasa(sis, len(S))} | {dict(cuenta)} |')
ap = [d for d in R if d['ataque'] and d['resultado_vida']]
print(f'\nTodos los ataques: reto superado {tasa(sum(d["resultado_vida"]=="SUPERADA" for d in ap), len(ap))}; '
      f'aceptados por el sistema {tasa(sum(d["resultado_vida"]=="SUPERADA" and d["m3"] is not None and d["m3"]>=T for d in ap), len(ap))}')
vact = [d for d in ap if d['tipo_ataque'] == 'VIDEO' and 'activ' in d['nota_l'] and d['m3'] is not None]
if vact:
    print('\nVideo activo: similitud minima de las 3 poses (el reto no lo detuvo; lo detuvo el umbral):', sorted(round(d['m3'], 3) for d in vact))
    for t in (0.50, T):
        print(f'  a umbral {t:.2f} habria aceptado {sum(d["resultado_vida"]=="SUPERADA" and d["m3"]>=t for d in vact)}/{len(vact)}')

# ---------- 3. Tiempos y recursos ----------
print('\n## 3. Tiempos y recursos\n')
print('Solo filas con el modelo/detector compartido y tracking (fuentes csv2 y csv3); las anteriores a la correccion de memoria no son validas.\n')
post = [d for d in R if d['fuente'] in ('csv2', 'csv3')]
g = lambda k: [d[k] for d in post if d[k] is not None]
print('- Deteccion por fotograma (ms):', resumen(g('ms_deteccion_prom')))
print('- Embedding (ms):', resumen(g('ms_embedding_prom')))
print('- Comparacion (ms):', resumen(g('ms_comparacion'), 3))
print('- Carga del modelo en frio (ms):', resumen(g('ms_carga_modelo'), 0))
print('- PSS durante la captura (MB):', resumen([x/1024 for x in g('mem_captura_pss_kb')]))
print('- Heap nativo (MB):', resumen([x/1024 for x in g('mem_captura_heap_kb')]))
print('\nTamano del modelo: consultalo en app/src/main/assets (ls -l) y anotalo en el informe.')
