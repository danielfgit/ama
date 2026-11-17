# Plan previa a la fase 6

Fecha: 17-11-2026. Estado: **propuesta**. Aún no se ha cambiado ningún código.
Los hallazgos están en `REVISION-PREVIA-FASE-6.md`.

## Objetivo
Dejar una base sólida antes de construir la interfaz de la fase 6. Se hacen ahora los cambios que cuestan poco hoy y mucho después de publicar la v1.

## Decisiones del autor
- Se hacen los cuatro grupos de cambios: sesión de partida, protección de semillas, formato de guardado y documentación.
- Deshacer y pista entran en la v1. Se corrige GUIA §10.
- El guardado contiene la versión del generador, el primer Juego y los 7 Retos como texto. Se cambia primero GUIA §8.
- Cuando llegue el peón, las partidas antiguas se deben poder cargar.

## Reglas de trabajo
- Se cambia primero el documento y después el código (regla de `AGENTS.md`).
- Los tests de `core` se escriben antes del código.
- Un commit por bloque. No se hace push.
- No se cambian reglas de juego, versiones fijadas ni estructura de módulos sin preguntar.
- No se toca `notas/`.

## Orden de trabajo

### Bloque 1. Documentación
- `GUIA.md` §6, §8 y §10: deshacer y pista en la v1. El guardado lleva versión del generador, primer Juego y retos.
- `ARQUITECTURA.md`: estado actual, paquete `core` completo, tiempos reales, regla de versiones del formato y nota sobre el color configurable.
- `TECNOLOGIA.md`: una sola tabla de versiones, SDK y plataforma 37, decisiones ya tomadas.
- `SEGUIMIENTO.md`: cerrar la fase 5b y corregir el número de tests.
- `AGENTS.md`: `jvmMain` en lugar de `desktopMain` y `kotlinx-serialization` en el Stack.
- `APRENDER_KOTLIN.md`: sustituir los fragmentos del `Board` antiguo.
- `PLAN.md`: reflejar las tareas nuevas antes de la fase 6.

### Bloque 2. Proteger las semillas
- Los tipos de pieza permitidos pasan a `GeneratorConfig`, con los 5 tipos actuales por defecto.
- `pieceSets` usa esa lista y se calcula una sola vez.
- Se elimina el sorteo duplicado y el parámetro `forcedPieces`.
- Test dorado de la semilla 1 sin cambios.
- El color se sigue sorteando en el mismo punto. Un color configurable lo sustituye en la interfaz.

### Bloque 3. Formato de guardado
- El lector acepta campos desconocidos. Los campos opcionales nuevos mantienen la versión 1.
- El guardado incluye versión del generador, primer Juego y los 7 Retos como texto.
- El deshacer pasa a ser un evento propio del historial.
- `restore` convierte todos los errores en `SaveException`, incluidos rangos absurdos.
- Test que cita el objetivo del autor: un guardado v1 carga con un tipo de pieza más en la configuración.

### Bloque 4. Sesión de partida en `core`
- Nueva clase pura `GameSession`: jugar, deshacer, pedir pista, detectar "resuelto", avanzar de reto y convertir a `SavedGame`.
- Tests primero. La fase 6 usa esta clase y no escribe lógica de juego en Compose.

### Bloque 5. Build (requiere confirmación del autor)
- `jvmTarget = 17` en `desktopApp` y en `jvm()` de `shared`.
- Limpieza de los restos de la plantilla de `shared`.
- Comprobar con un spike si `shared` puede depender de `core` desde `commonMain`. Si falla, el autor decide entre convertir `core` en multiplataforma o declarar la dependencia por destino.
- Comprobar qué tests ejecuta `./gradlew test` y corregir `AGENTS.md`.

### Bloque 6. Tests y limpiezas
- Tests para color aleatorio, sorteo uniforme del mínimo, GUIA §7 y primer tablero aleatorio.
- Limpiezas menores del buscador de simplificación.

## Preguntas abiertas para el autor
- Estructura de módulos: ¿`core` pasa a multiplataforma si el spike falla?
- Rutas de la máquina en `AGENTS.md` y `TECNOLOGIA.md`: ¿se mantienen?
- Reglas del peón: simétrico o con dirección, color, reversibilidad, máximo e intercambiabilidad.
- Pista: ¿sus jugadas cuentan? ¿El "mínimo conseguido" cuenta los movimientos tras deshacer?
- Caballo en `b2` en el primer Juego: queda inmóvil y puede inmovilizar un alfil de esquina (13,7 % de las partidas simuladas). ¿Se vuelve a sortear el tablero o se acepta en GUIA §5? Cambiarlo altera la partida de cada semilla, así que hay que decidirlo antes del bloque 2.
- Rangos para un número de retos distinto de 7.
- Fin por tiempo: cómo puntúa.

## Verificación
- `JAVA_HOME=/opt/java/adoptium/jdk-25.0.4.1+1 ./gradlew :core:test --rerun`: 0 fallos, con los tests actuales y los nuevos.
- El test dorado de la semilla 1 pasa sin cambios.
- Guardar y cargar devuelve la misma partida, también con campos desconocidos.
- Un fichero con rangos absurdos produce `SaveException` y no bloquea.
- Después del bloque 5: los destinos de escritorio generan bytecode 61 (Java 17).
