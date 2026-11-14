# AMA — Plan de construcción

Reglas en `GUIA.md`, tecnología en `TECNOLOGIA.md`.
Cada fase termina con algo que se puede probar.

## Fase 1 — Proyecto base
- Proyecto Gradle KMP con el módulo `shared`. El módulo `core` se crea en la fase 2.
- Hola mundo funcionando en Linux y en el móvil Android.
- **Listo cuando:** `./gradlew :desktopApp:run` abre una ventana y el APK se instala en el móvil.

## Fase 2 — Reglas en `core`
- Modelo: Tablero, Pieza, Casilla.
- Movimientos legales de cada pieza (con bloqueo de las deslizantes y sin capturas).
- **Listo cuando:** los tests de cada pieza en tableros de ejemplo pasan.

## Fase 3 — Solver
- BFS desde una posición hasta el reto: mínimo de jugadas y solución paso a paso.
- Tratar como intercambiables las piezas iguales.
- **Listo cuando:** el ejemplo de `notas/AMA.txt` se resuelve y el mínimo cuadra con una comprobación a mano.

## Fase 4 — Generador de partidas
- Elegir las 5 piezas (respetando los máximos) y el color a partir de una semilla.
- Generar los 7 retos encadenados con dificultad creciente.
- **Listo cuando:** la misma semilla da siempre la misma partida, y todos los retos tienen solución y mínimo dentro de su rango.

## Fase 5 — Guardado y notación
- Serialización JSON de la partida.
- Notación larga de coordenadas (y la algebraica para mostrar).
- **Listo cuando:** guardar y cargar devuelve exactamente la misma partida.

## Fase 6 — Pantalla de juego
- Dos tableros con símbolos Unicode.
- Tocar y tocar, arrastrar, casillas legales resaltadas, contador de movimientos.
- Mensaje de felicitación al resolver.
- **Listo cuando:** se puede jugar un reto completo con el ratón en escritorio y con el dedo en el móvil.

## Fase 7 — Partida completa
- Encadenado de los 7 retos, resumen final y total.
- Guardar, cargar y salir con aviso.
- Enviar la partida (Compartir en Android, fichero en escritorio).
- Deshacer y resolver paso a paso.
- **Listo cuando:** se juega una partida entera, se guarda, se envía y se carga en otro dispositivo.

## Fase 8 — Empaquetado y prueba con los padres
- APK firmado y MSI en el PC Windows.
- Ajustar tamaños, contraste y textos con los padres.
- **Listo cuando:** ambos pueden instalar y jugar sin ayuda.

## Fase 9 — Instrucciones para el usuario
- Escribirlas a partir de `GUIA.md`, con capturas, en un lenguaje sencillo y letra grande.

## Después
Mejoras del apartado 10 de `GUIA.md`, por orden de prioridad.
