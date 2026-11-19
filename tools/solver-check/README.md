# Verificación independiente del solver (fase 3)

Comprueba que `Solver` (BFS en `core`) da el mínimo correcto de jugadas.
Un segundo solver, escrito sin ver el código de `core`, calcula los mismos casos. Los resultados deben ser idénticos.

## Ficheros
- `gen_cases.py`: genera 600 pares `inicio;reto` aleatorios con semilla fija. Respeta los máximos de `GUIA.md` apartado 2.
- `brute_solver.py`: solver independiente en Python. Recorre todos los tableros posibles y repite la relajación de distancias (Bellman-Ford) hasta que no cambia nada. No usa cola ni BFS. Incluye 12 autocomprobaciones de movimientos. Si falla alguna, termina con código 1 y no escribe resultados.

Los dos scripts leen y escriben en `tmp/verify/` (ignorado por git). Solo usan la biblioteca estándar de Python.

## Cómo repetir la verificación
Desde la raíz del repositorio:

1. `python3 -I tools/solver-check/gen_cases.py` crea `tmp/verify/cases.txt`.
2. `python3 -I tools/solver-check/brute_solver.py` crea `tmp/verify/brute.txt` (unos 20 s).
3. Crear un test temporal en `core/src/test/kotlin/app/zor/ama/core/` que:
   - lea `../tmp/verify/cases.txt`,
   - llame a `Solver.solve` para cada línea y compruebe la solución con `Board.move`,
   - escriba `../tmp/verify/bfs.txt` con el formato `<índice> <mínimo|none>`.
4. Ejecutar ese test: `./gradlew :core:test --tests '*NombreDelTest*'`. Después, borrarlo.
5. `diff tmp/verify/brute.txt tmp/verify/bfs.txt` no debe mostrar nada.

## Resultado (15-11-2026)
600 casos idénticos. 329 sin solución, 7 de 0 jugadas, máximo 11 jugadas.

## Qué cubre cada comprobación
- Esta verificación (manual, fase 3) comprueba las **distancias** del BFS contra un segundo solver.
- Los **movimientos** de cada pieza los comprueba `ExhaustiveMovesTest` en `./gradlew test`: todas las piezas, casillas y bloqueos posibles contra la geometría del ajedrez.
